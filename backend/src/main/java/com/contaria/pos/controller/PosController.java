package com.contaria.pos.controller;

import com.contaria.pos.dto.PosDtos.*;
import com.contaria.pos.service.PosService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/pos")
public class PosController {

    private final PosService posService;

    public PosController(PosService posService) {
        this.posService = posService;
    }

    @GetMapping("/ventas")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERVISOR', 'CAJERO')")
    public List<VentaResponse> listarPorSucursal(@RequestParam Long sucursalId) {
        return posService.listarPorSucursal(sucursalId);
    }

    @GetMapping("/ventas/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERVISOR', 'CAJERO')")
    public VentaResponse obtenerPorId(@PathVariable Long id) {
        return posService.obtenerPorId(id);
    }

    @PostMapping("/ventas")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERVISOR', 'CAJERO')")
    public ResponseEntity<VentaResponse> registrarVenta(
        @Valid @RequestBody VentaCreateRequest req,
        Authentication auth
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(posService.registrarVenta(req, auth.getName()));
    }

    @PostMapping("/ventas/{id}/anular")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERVISOR')")
    public VentaResponse anularVenta(@PathVariable Long id, Authentication auth) {
        return posService.anularVenta(id, auth.getName());
    }
}
