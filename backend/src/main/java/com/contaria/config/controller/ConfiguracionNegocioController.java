package com.contaria.config.controller;

import com.contaria.config.entity.ConfiguracionNegocio;
import com.contaria.config.repository.ConfiguracionNegocioRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.Set;

@RestController
@RequestMapping("/api/v1/configuracion/negocio")
public class ConfiguracionNegocioController {

    private static final Set<String> REGIMENES_VALIDOS = Set.of("GENERAL_12", "PEQUENO_5", "EXENTO");
    private static final Set<String> FORMATOS_VALIDOS = Set.of("TERMICA_80MM", "TERMICA_58MM", "PDF_CARTA");

    private final ConfiguracionNegocioRepository repo;

    public ConfiguracionNegocioController(ConfiguracionNegocioRepository repo) {
        this.repo = repo;
    }

    public record ConfiguracionRequest(
        @NotBlank String nombreComercial,
        String razonSocial,
        @NotBlank String nit,
        String direccion,
        String telefono,
        @NotBlank String regimenTributario,
        @NotBlank String formatoTicket,
        String pieTicket
    ) {}

    @GetMapping
    public ConfiguracionNegocio obtener() {
        return repo.findAll().stream().findFirst()
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Configuración de negocio no encontrada"));
    }

    @PutMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ConfiguracionNegocio actualizar(@Valid @RequestBody ConfiguracionRequest req) {
        if (!REGIMENES_VALIDOS.contains(req.regimenTributario())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Régimen tributario inválido");
        }
        if (!FORMATOS_VALIDOS.contains(req.formatoTicket())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Formato de ticket inválido");
        }

        ConfiguracionNegocio config = repo.findAll().stream().findFirst()
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Configuración de negocio no encontrada"));

        config.setNombreComercial(req.nombreComercial().trim());
        config.setRazonSocial(req.razonSocial() != null ? req.razonSocial().trim() : null);
        config.setNit(req.nit().trim().toUpperCase());
        config.setDireccion(req.direccion() != null ? req.direccion().trim() : null);
        config.setTelefono(req.telefono() != null ? req.telefono().trim() : null);
        config.setRegimenTributario(req.regimenTributario());
        config.setFormatoTicket(req.formatoTicket());
        config.setPieTicket(req.pieTicket() != null ? req.pieTicket().trim() : null);

        BigDecimal iva = switch (req.regimenTributario()) {
            case "GENERAL_12" -> new BigDecimal("12.00");
            case "PEQUENO_5" -> new BigDecimal("5.00");
            default -> BigDecimal.ZERO;
        };
        config.setPorcentajeIva(iva);

        return repo.save(config);
    }
}
