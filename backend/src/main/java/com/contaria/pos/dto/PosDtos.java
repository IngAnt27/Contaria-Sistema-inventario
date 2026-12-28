package com.contaria.pos.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public final class PosDtos {

    private PosDtos() {}

    public record VentaDetalleRequest(
        @NotNull Long presentacionId,
        @NotNull @DecimalMin("0.0001") BigDecimal cantidadPresentacion,
        @NotNull @DecimalMin("0.00") BigDecimal precioUnitario,
        @DecimalMin("0.00") BigDecimal descuento
    ) {}

    public record VentaPagoRequest(
        @NotBlank @Pattern(regexp = "EFECTIVO|TARJETA|TRANSFERENCIA|OTRO") String metodo,
        @NotNull @DecimalMin("0.01") BigDecimal monto,
        String referencia
    ) {}

    public record VentaCreateRequest(
        @NotNull Long turnoCajaId,
        @NotNull Long clienteId,
        @DecimalMin("0.00") BigDecimal descuentoTotal,
        @NotEmpty @Valid List<VentaDetalleRequest> detalles,
        @NotEmpty @Valid List<VentaPagoRequest> pagos
    ) {}

    public record VentaDetalleResponse(
        Long id,
        Long productoId,
        String sku,
        String productoNombre,
        Long presentacionId,
        String presentacionNombre,
        BigDecimal cantidadPresentacion,
        BigDecimal cantidadBase,
        BigDecimal precioUnitario,
        BigDecimal descuento,
        BigDecimal subtotal
    ) {}

    public record VentaPagoResponse(
        Long id,
        String metodo,
        BigDecimal monto,
        String referencia
    ) {}

    public record VentaResponse(
        Long id,
        String numeroComprobante,
        Long sucursalId,
        Long turnoCajaId,
        Long clienteId,
        String clienteNit,
        String clienteNombre,
        String usuario,
        OffsetDateTime fechaVenta,
        BigDecimal subtotalGravado,
        BigDecimal impuesto,
        BigDecimal descuentoTotal,
        BigDecimal total,
        BigDecimal vuelto,
        String estado,
        List<VentaDetalleResponse> detalles,
        List<VentaPagoResponse> pagos
    ) {}
}
