# SPEC-17: Tickets Térmicos (80mm / 58mm / Carta) — Contaria

## 1. Objetivo
Permitir la vista previa, impresión y reimpresión de tickets de venta formateados según la configuración del negocio (`TERMICA_80MM`, `TERMICA_58MM` o `PDF_CARTA`) desde el Punto de Venta y el Historial de Ventas.

## 2. Backend
- Reutilizar los endpoints existentes:
  - `GET /api/v1/configuracion/negocio` (datos del emisor y formato de ticket).
  - `GET /api/v1/ventas/{id}` (detalle completo de la venta, ítems y pagos).

## 3. Frontend (`frontend/src/`)
- **`components/TicketModal.tsx`:**
  - Modal con vista previa del ticket en tipografía monoespaciada.
  - Botón **Imprimir** que dispara `window.print()` aislando únicamente el área del ticket mediante reglas `@media print`.
  - Soporte para ancho `80mm`, `58mm` y `PDF_CARTA`.
  - Sello visible `*** VENTA ANULADA ***` cuando `estado === 'ANULADA'`.
- **`pages/PosPage.tsx`:** Ofrecer acceso directo al `TicketModal` tras completar una venta.
- **`pages/SalesPage.tsx`:** Agregar botón de **Imprimir Ticket** en cada fila del historial.

## 4. Criterios de Aceptación
- Completar una venta en el POS y abrir el ticket con los datos reales configurados en **Configuración del Negocio**.
- Cambiar el formato de ticket a `TERMICA_58MM` en Configuración y verificar que el ancho de impresión se ajuste.
- Reimprimir una venta desde el historial de **Ventas** y confirmar que una venta anulada muestre el sello `*** VENTA ANULADA ***`.
