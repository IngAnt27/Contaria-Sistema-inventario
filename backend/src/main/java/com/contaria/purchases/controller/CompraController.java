package com.contaria.purchases.controller;

import com.contaria.purchases.dto.CompraDtos.*;
import com.contaria.purchases.service.CompraService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/purchases")
public class CompraController {

    private final CompraService compraService;

    public CompraController(CompraService compraService) {
        this.compraService = compraService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERVISOR', 'BODEGUERO')")
    public List<CompraResponse> listarPorSucursal(@RequestParam Long sucursalId) {
        return compraService.listarPorSucursal(sucursalId);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERVISOR', 'BODEGUERO')")
    public CompraResponse obtenerPorId(@PathVariable Long id) {
        return compraService.obtenerPorId(id);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERVISOR', 'BODEGUERO')")
    public ResponseEntity<CompraResponse> registrarCompra(
        @Valid @RequestBody CompraCreateRequest req,
        Authentication auth
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(compraService.registrarCompra(req, auth.getName()));
    }

    @PostMapping("/{id}/anular")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERVISOR')")
    public CompraResponse anularCompra(@PathVariable Long id, Authentication auth) {
        return compraService.anularCompra(id, auth.getName());
    }
}
