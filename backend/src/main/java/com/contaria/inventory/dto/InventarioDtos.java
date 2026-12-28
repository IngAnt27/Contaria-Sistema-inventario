package com.contaria.inventory.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public final class InventarioDtos {

    private InventarioDtos() {}

    public record SaldoResponse(
        Long sucursalId,
        Long productoId,
        String sku,
        String productoNombre,
        String unidadBaseAbreviatura,
        BigDecimal stockActual,
        BigDecimal stockMinimo,
        BigDecimal costoPromedio,
        boolean bajoMinimo
    ) {}

    public record KardexItemResponse(
        Long id,
        String tipo,
        BigDecimal cantidadBase,
        BigDecimal stockAnterior,
        BigDecimal stockResultante,
        BigDecimal costoUnitario,
        String referenciaTipo,
        Long referenciaId,
        String observacion,
        String usuario,
        OffsetDateTime creadoEn
    ) {}

    public record AjusteRequest(
        @NotNull Long sucursalId,
        @NotNull Long productoId,
        @NotBlank @Pattern(regexp = "AJUSTE_ENTRADA|AJUSTE_SALIDA") String tipo,
        @NotNull @DecimalMin(value = "0.0001") BigDecimal cantidadBase,
        @DecimalMin(value = "0.0000") BigDecimal costoUnitario,
        String observacion
    ) {}

    public record TrasladoRequest(
        @NotNull Long sucursalOrigenId,
        @NotNull Long sucursalDestinoId,
        @NotNull Long productoId,
        @NotNull @DecimalMin(value = "0.0001") BigDecimal cantidadBase,
        String observacion
    ) {}
}
