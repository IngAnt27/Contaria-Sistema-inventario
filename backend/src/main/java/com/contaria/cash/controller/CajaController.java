package com.contaria.cash.controller;

import com.contaria.cash.dto.CajaDtos.*;
import com.contaria.cash.service.CajaService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/cash")
public class CajaController {

    private final CajaService cajaService;

    public CajaController(CajaService cajaService) {
        this.cajaService = cajaService;
    }

    @GetMapping("/cajas")
    public List<CajaResponse> listarCajas(@RequestParam Long sucursalId) {
        return cajaService.listarCajas(sucursalId);
    }

    @PostMapping("/cajas")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERVISOR')")
    public ResponseEntity<CajaResponse> crearCaja(@Valid @RequestBody CajaRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(cajaService.crearCaja(req));
    }

    @GetMapping("/turnos/activo")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERVISOR', 'CAJERO')")
    public TurnoResponse obtenerTurnoActivo(@RequestParam Long cajaId) {
        return cajaService.obtenerTurnoActivo(cajaId);
    }

    @PostMapping("/turnos/abrir")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERVISOR', 'CAJERO')")
    public ResponseEntity<TurnoResponse> abrirTurno(
        @Valid @RequestBody AbrirTurnoRequest req,
        Authentication auth
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(cajaService.abrirTurno(req, auth.getName()));
    }

    @PostMapping("/turnos/{id}/movimientos")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERVISOR', 'CAJERO')")
    public ResponseEntity<MovimientoCajaResponse> registrarMovimiento(
        @PathVariable Long id,
        @Valid @RequestBody MovimientoCajaRequest req,
        Authentication auth
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(cajaService.registrarMovimiento(id, req, auth.getName()));
    }

    @PostMapping("/turnos/{id}/cerrar")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERVISOR', 'CAJERO')")
    public TurnoResponse cerrarTurno(
        @PathVariable Long id,
        @Valid @RequestBody CerrarTurnoRequest req
    ) {
        return cajaService.cerrarTurno(id, req);
    }
}
