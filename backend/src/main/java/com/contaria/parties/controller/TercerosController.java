package com.contaria.parties.controller;

import com.contaria.parties.dto.TercerosDtos.*;
import com.contaria.parties.service.TercerosService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/parties")
public class TercerosController {

    private final TercerosService tercerosService;

    public TercerosController(TercerosService tercerosService) {
        this.tercerosService = tercerosService;
    }

    // --- Proveedores ---
    @GetMapping("/proveedores")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERVISOR', 'BODEGUERO')")
    public List<ProveedorResponse> listarProveedores(@RequestParam(required = false) String q) {
        return tercerosService.listarProveedores(q);
    }

    @PostMapping("/proveedores")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERVISOR', 'BODEGUERO')")
    public ResponseEntity<ProveedorResponse> crearProveedor(@Valid @RequestBody ProveedorRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(tercerosService.crearProveedor(req));
    }

    @PutMapping("/proveedores/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERVISOR', 'BODEGUERO')")
    public ProveedorResponse actualizarProveedor(
        @PathVariable Long id,
        @Valid @RequestBody ProveedorRequest req
    ) {
        return tercerosService.actualizarProveedor(id, req);
    }

    @DeleteMapping("/proveedores/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERVISOR', 'BODEGUERO')")
    public ResponseEntity<Void> desactivarProveedor(@PathVariable Long id) {
        tercerosService.desactivarProveedor(id);
        return ResponseEntity.noContent().build();
    }

    // --- Clientes ---
    @GetMapping("/clientes")
    public List<ClienteResponse> listarClientes(@RequestParam(required = false) String q) {
        return tercerosService.listarClientes(q);
    }

    @PostMapping("/clientes")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERVISOR', 'CAJERO')")
    public ResponseEntity<ClienteResponse> crearCliente(@Valid @RequestBody ClienteRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(tercerosService.crearCliente(req));
    }

    @PutMapping("/clientes/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERVISOR', 'CAJERO')")
    public ClienteResponse actualizarCliente(
        @PathVariable Long id,
        @Valid @RequestBody ClienteRequest req
    ) {
        return tercerosService.actualizarCliente(id, req);
    }

    @DeleteMapping("/clientes/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERVISOR', 'CAJERO')")
    public ResponseEntity<Void> desactivarCliente(@PathVariable Long id) {
        tercerosService.desactivarCliente(id);
        return ResponseEntity.noContent().build();
    }
}
