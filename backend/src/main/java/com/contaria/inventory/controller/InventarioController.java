package com.contaria.inventory.controller;

import com.contaria.inventory.dto.InventarioDtos.*;
import com.contaria.inventory.service.InventarioService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/inventory")
public class InventarioController {

    private final InventarioService inventarioService;

    public InventarioController(InventarioService inventarioService) {
        this.inventarioService = inventarioService;
    }

    @GetMapping("/saldos")
    public List<SaldoResponse> listarSaldos(
        @RequestParam Long sucursalId,
        @RequestParam(defaultValue = "false") boolean soloBajoMinimo
    ) {
        return inventarioService.listarSaldos(sucursalId, soloBajoMinimo);
    }

    @GetMapping("/kardex")
    public List<KardexItemResponse> consultarKardex(
        @RequestParam Long sucursalId,
        @RequestParam Long productoId
    ) {
        return inventarioService.consultarKardex(sucursalId, productoId);
    }

    @PostMapping("/ajustes")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERVISOR', 'BODEGUERO')")
    public ResponseEntity<KardexItemResponse> registrarAjuste(
        @Valid @RequestBody AjusteRequest req,
        Authentication auth
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(inventarioService.registrarAjuste(req, auth.getName()));
    }

    @PostMapping("/traslados")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERVISOR', 'BODEGUERO')")
    public ResponseEntity<List<KardexItemResponse>> registrarTraslado(
        @Valid @RequestBody TrasladoRequest req,
        Authentication auth
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(inventarioService.registrarTraslado(req, auth.getName()));
    }
}
