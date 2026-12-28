package com.contaria.cash.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public final class CajaDtos {

    private CajaDtos() {}

    public record CajaRequest(
        @NotNull Long sucursalId,
        @NotBlank String nombre
    ) {}

    public record CajaResponse(
        Long id,
        Long sucursalId,
        String nombre
    ) {}

    public record AbrirTurnoRequest(
        @NotNull Long cajaId,
        @NotNull @DecimalMin("0.00") BigDecimal montoApertura
    ) {}

    public record MovimientoCajaRequest(
        @NotBlank @Pattern(regexp = "INGRESO|EGRESO") String tipo,
        @NotNull @DecimalMin("0.01") BigDecimal monto,
        @NotBlank String concepto
    ) {}

    public record MovimientoCajaResponse(
        Long id,
        Long turnoCajaId,
        String tipo,
        BigDecimal monto,
        String concepto,
        String usuario,
        OffsetDateTime creadoEn
    ) {}

    public record CerrarTurnoRequest(
        @NotNull @DecimalMin("0.00") BigDecimal montoCierreDeclarado,
        String observaciones
    ) {}

    public record TurnoResponse(
        Long id,
        Long cajaId,
        String cajaNombre,
        Long sucursalId,
        String usuario,
        OffsetDateTime fechaApertura,
        OffsetDateTime fechaCierre,
        BigDecimal montoApertura,
        BigDecimal montoCierreEsperado,
        BigDecimal montoCierreDeclarado,
        BigDecimal diferencia,
        String estado,
        String observaciones
    ) {}
}
