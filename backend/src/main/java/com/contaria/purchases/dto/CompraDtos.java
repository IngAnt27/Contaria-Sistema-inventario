package com.contaria.purchases.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public final class CompraDtos {

    private CompraDtos() {}

    public record CompraDetalleRequest(
        @NotNull Long presentacionId,
        @NotNull @DecimalMin(value = "0.0001") BigDecimal cantidadPresentacion,
        @NotNull @DecimalMin(value = "0.0000") BigDecimal costoUnitarioPresentacion
    ) {}

    public record CompraCreateRequest(
        @NotNull Long sucursalId,
        @NotNull Long proveedorId,
        String numeroDocumento,
        String observacion,
        @NotEmpty @Valid List<CompraDetalleRequest> detalles
    ) {}

    public record CompraDetalleResponse(
        Long id,
        Long productoId,
        String sku,
        String productoNombre,
        Long presentacionId,
        String presentacionNombre,
        BigDecimal cantidadPresentacion,
        BigDecimal cantidadBase,
        BigDecimal costoUnitarioPresentacion,
        BigDecimal subtotal
    ) {}

    public record CompraResponse(
        Long id,
        Long sucursalId,
        Long proveedorId,
        String proveedorNombre,
        String usuario,
        String numeroDocumento,
        OffsetDateTime fechaCompra,
        BigDecimal total,
        String estado,
        String observacion,
        List<CompraDetalleResponse> detalles
    ) {}
}
