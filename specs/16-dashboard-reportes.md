# SPEC-16: Dashboard y Reportes — Contaria

## 1. Objetivo
Proporcionar a administradores y supervisores visibilidad inmediata del rendimiento del negocio por sucursal y rango de fechas, incluyendo KPIs de ventas, utilidad estimada, desglose por método de pago, top productos y exportación a CSV.

## 2. Backend (`backend/src/main/java/com/contaria/reports/`)
- **Endpoint:** `GET /api/v1/reportes/resumen?sucursalId={id}&desde={YYYY-MM-DD}&hasta={YYYY-MM-DD}`
- **Seguridad:** `@PreAuthorize("hasAnyRole('ADMIN', 'SUPERVISOR')")`
- **Reglas de negocio:**
  - Solo contabilizar ventas con estado `COMPLETADA` (excluir `ANULADA`).
  - Usar zona horaria `America/Guatemala` para los límites de fecha (`00:00:00` a `23:59:59`).
  - Devolver en una sola respuesta:
    - `totalVentas` (monto), `cantidadVentas`, `ticketPromedio`.
    - `costoEstimado`, `utilidadEstimada` y `margenPorcentaje`.
    - `porMetodoPago`: lista con `metodo`, `cantidad` y `total`.
    - `topProductos`: top 5 con `productoNombre`, `presentacionNombre`, `unidadesVendidas` y `totalVendido`.

## 3. Frontend (`frontend/src/`)
- **`components/Layout.tsx`:** Agregar pestaña **Dashboard** (`dashboard`, visible para `ADMIN` y `SUPERVISOR`).
- **`pages/DashboardPage.tsx`:**
  - Filtros rápidos (**Hoy**, **7 días**, **Este mes**) y selector de fechas `desde` / `hasta`.
  - Tarjetas KPI (Ventas totales, Ticket promedio, Utilidad estimada, Transacciones).
  - Tabla de desglose por método de pago y tabla de Top 5 productos.
  - Botón **Exportar CSV** con codificación UTF-8 BOM.

## 4. Criterios de Aceptación
- Registrar una venta en el POS y verificar que los KPIs del Dashboard se actualicen al instante para el día de hoy.
- Anular una venta desde el historial y confirmar que deja de sumarse en los KPIs del Dashboard.
- Exportar el reporte a CSV y verificar que abra correctamente en Excel/LibreOffice con los montos y encabezados.
