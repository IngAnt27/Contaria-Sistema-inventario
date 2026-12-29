package com.contaria.reports;

import java.math.BigDecimal;
import java.util.List;

public final class ReportesDtos {

    private ReportesDtos() {}

    public record MetodoPagoResumen(
        String metodo,
        long cantidad,
        BigDecimal total
    ) {}

    public record TopProductoResumen(
        String productoNombre,
        String presentacionNombre,
        BigDecimal unidadesVendidas,
        BigDecimal totalVendido
    ) {}

    public record DashboardResumenResponse(
        String desde,
        String hasta,
        long cantidadVentas,
        BigDecimal totalVentas,
        BigDecimal ticketPromedio,
        BigDecimal costoEstimado,
        BigDecimal utilidadEstimada,
        BigDecimal margenPorcentaje,
        List<MetodoPagoResumen> porMetodoPago,
        List<TopProductoResumen> topProductos
    ) {}
}
