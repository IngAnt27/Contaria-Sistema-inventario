# SPEC-10: Frontend de Inventario y Kardex — Contaria

## 1. Objetivo
Brindar al equipo operativo y administrativo una vista en tiempo real de las existencias por sucursal, alertas de stock mínimo, consulta del Kardex inmutable y registro de ajustes manuales de inventario.

## 2. Componentes y Funcionalidades (`frontend/src/`)
- **`components/Layout.tsx`:** Navegación superior entre vistas (`pos` e `inventory`).
- **`pages/InventoryPage.tsx`:**
  - Carga automática de saldos de la sucursal activa (`GET /api/v1/inventory/saldos?sucursalId={id}&soloBajoMinimo={bool}`).
  - Filtro local por nombre o SKU y casilla **"Solo bajo stock mínimo"**.
  - Tarjetas resumen: total de productos listados, productos en alerta de stock mínimo y valor estimado de inventario (`stockActual * costoPromedio`).
  - Modal **Kardex de Producto** (`GET /api/v1/inventory/kardex?sucursalId={id}&productoId={id}`) con badges de color por tipo (`COMPRA`, `VENTA`, `AJUSTE_ENTRADA`, `AJUSTE_SALIDA`, `ANULACION_VENTA`).
  - Modal **Ajuste de Inventario** (`POST /api/v1/inventory/ajustes`) habilitado solo para `ADMIN`, `SUPERVISOR` y `BODEGUERO`.

## 3. Criterios de Aceptación
- Cambiar a la pestaña **Inventario** muestra el saldo actual de `Agua Pura 600ml` reflejando las compras y ventas previas.
- Hacer clic en **Kardex** despliega el historial exacto (ajuste inicial, compra `FAC-A-1025` y ventas `POS-XXXXXX`).
- Registrar un `AJUSTE_ENTRADA` desde la interfaz actualiza la tabla de saldos inmediatamente sin recargar la página.
