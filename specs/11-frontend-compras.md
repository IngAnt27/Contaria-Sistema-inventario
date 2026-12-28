# SPEC-11: Frontend de Compras y Proveedores — Contaria

## 1. Objetivo
Permitir al personal de bodega y administración registrar ingresos de mercadería por compras, consultar el historial por sucursal, crear proveedores rápidos y anular compras con reversión automática en Kardex.

## 2. Componentes y Funcionalidades (`frontend/src/`)
- **`components/Layout.tsx`:** Agregar pestaña **Compras** (`purchases`) visible para `ADMIN`, `SUPERVISOR` y `BODEGUERO`.
- **`pages/PurchasesPage.tsx`:**
  - **Historial de compras** (`GET /api/v1/purchases?sucursalId={id}`) con fecha, documento, proveedor, usuario, total y estado (`COMPLETADA` / `ANULADA`).
  - **Modal Nueva Compra** (`POST /api/v1/purchases`):
    - Selector de proveedor (`GET /api/v1/parties/proveedores`) con opción rápida de crear proveedor (`POST /api/v1/parties/proveedores`).
    - Campo de número de documento y observación.
    - Buscador de presentaciones (`GET /api/v1/catalog/pos/buscar`) para agregar líneas con `cantidadPresentacion` y `costoUnitarioPresentacion` editables.
    - Cálculo en vivo de subtotales y total general.
  - **Modal Detalle de Compra:** Muestra las líneas registradas (`cantidadPresentacion`, `cantidadBase`, costo y subtotal) y botón **Anular Compra** (`POST /api/v1/purchases/{id}/anular`) exclusivo para `ADMIN` y `SUPERVISOR`.

## 3. Criterios de Aceptación
- Entrar a la pestaña **Compras** muestra la compra previa `FAC-A-1025` de Q70.00.
- Registrar una nueva compra de 10 unidades desde la interfaz la agrega al historial y suma 10 unidades al saldo en **Inventario & Kardex**.
- Anular una compra desde el detalle cambia su estado a `ANULADA` y descuenta las unidades en el Kardex.
