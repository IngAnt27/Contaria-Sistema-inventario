package com.contaria.reports;

import com.contaria.reports.ReportesDtos.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;

@RestController
@RequestMapping("/api/v1/reportes")
public class ReportesController {

    private static final ZoneId ZONA_GT = ZoneId.of("America/Guatemala");
    private final JdbcTemplate jdbc;

    public ReportesController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping("/resumen")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERVISOR')")
    public DashboardResumenResponse obtenerResumen(
        @RequestParam Long sucursalId,
        @RequestParam(required = false) String desde,
        @RequestParam(required = false) String hasta
    ) {
        LocalDate fechaDesde = (desde != null && !desde.isBlank())
            ? LocalDate.parse(desde)
            : LocalDate.now(ZONA_GT);
        LocalDate fechaHasta = (hasta != null && !hasta.isBlank())
            ? LocalDate.parse(hasta)
            : fechaDesde;

        OffsetDateTime inicio = fechaDesde.atStartOfDay(ZONA_GT).toOffsetDateTime();
        OffsetDateTime finExclusivo = fechaHasta.plusDays(1).atStartOfDay(ZONA_GT).toOffsetDateTime();

        // 1. Totales de ventas completadas
        Object[] totales = jdbc.queryForObject(
            """
            SELECT COUNT(*), COALESCE(SUM(total), 0)
            FROM ventas
            WHERE sucursal_id = ?
              AND estado = 'COMPLETADA'
              AND creado_en >= ?
              AND creado_en < ?
            """,
            (rs, rowNum) -> new Object[] { rs.getLong(1), rs.getBigDecimal(2) },
            sucursalId, inicio, finExclusivo
        );

        long cantidadVentas = totales != null ? (Long) totales[0] : 0L;
        BigDecimal totalVentas = totales != null ? (BigDecimal) totales[1] : BigDecimal.ZERO;
        BigDecimal ticketPromedio = cantidadVentas > 0
            ? totalVentas.divide(BigDecimal.valueOf(cantidadVentas), 2, RoundingMode.HALF_UP)
            : BigDecimal.ZERO;

        // 2. Costo real registrado en Kardex para esas ventas completadas
        BigDecimal costoEstimado = jdbc.queryForObject(
            """
            SELECT COALESCE(SUM(ABS(im.cantidad_base) * im.costo_unitario), 0)
            FROM inventario_movimientos im
            INNER JOIN ventas v ON v.id = im.referencia_id
            WHERE im.tipo = 'VENTA'
              AND v.sucursal_id = ?
              AND v.estado = 'COMPLETADA'
              AND v.creado_en >= ?
              AND v.creado_en < ?
            """,
            BigDecimal.class,
            sucursalId, inicio, finExclusivo
        );
        if (costoEstimado == null) costoEstimado = BigDecimal.ZERO;
        costoEstimado = costoEstimado.setScale(2, RoundingMode.HALF_UP);

        BigDecimal utilidadEstimada = totalVentas.subtract(costoEstimado).setScale(2, RoundingMode.HALF_UP);
        BigDecimal margenPorcentaje = totalVentas.compareTo(BigDecimal.ZERO) > 0
            ? utilidadEstimada.multiply(BigDecimal.valueOf(100))
                .divide(totalVentas, 2, RoundingMode.HALF_UP)
            : BigDecimal.ZERO;

        // 3. Desglose por método de pago
        List<MetodoPagoResumen> porMetodoPago = jdbc.query(
            """
            SELECT vp.metodo, COUNT(vp.id) AS cantidad, COALESCE(SUM(vp.monto), 0) AS total
            FROM venta_pagos vp
            INNER JOIN ventas v ON v.id = vp.venta_id
            WHERE v.sucursal_id = ?
              AND v.estado = 'COMPLETADA'
              AND v.creado_en >= ?
              AND v.creado_en < ?
            GROUP BY vp.metodo
            ORDER BY total DESC
            """,
            (rs, rowNum) -> new MetodoPagoResumen(
                rs.getString("metodo"),
                rs.getLong("cantidad"),
                rs.getBigDecimal("total")
            ),
            sucursalId, inicio, finExclusivo
        );

        // 4. Top 5 productos más vendidos
        List<TopProductoResumen> topProductos = jdbc.query(
            """
            SELECT p.nombre AS producto_nombre,
                   pp.nombre AS presentacion_nombre,
                   COALESCE(SUM(vd.cantidad_presentacion), 0) AS unidades_vendidas,
                   COALESCE(SUM(vd.subtotal_final), 0) AS total_vendido
            FROM venta_detalles vd
            INNER JOIN ventas v ON v.id = vd.venta_id
            INNER JOIN productos p ON p.id = vd.producto_id
            INNER JOIN producto_presentaciones pp ON pp.id = vd.presentacion_id
            WHERE v.sucursal_id = ?
              AND v.estado = 'COMPLETADA'
              AND v.creado_en >= ?
              AND v.creado_en < ?
            GROUP BY p.nombre, pp.nombre
            ORDER BY total_vendido DESC
            LIMIT 5
            """,
            (rs, rowNum) -> new TopProductoResumen(
                rs.getString("producto_nombre"),
                rs.getString("presentacion_nombre"),
                rs.getBigDecimal("unidades_vendidas"),
                rs.getBigDecimal("total_vendido")
            ),
            sucursalId, inicio, finExclusivo
        );

        return new DashboardResumenResponse(
            fechaDesde.toString(),
            fechaHasta.toString(),
            cantidadVentas,
            totalVentas,
            ticketPromedio,
            costoEstimado,
            utilidadEstimada,
            margenPorcentaje,
            porMetodoPago,
            topProductos
        );
    }
}
