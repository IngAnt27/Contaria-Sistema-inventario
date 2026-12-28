# SPEC-09: Frontend React + TypeScript (Login, Layout y POS) — Contaria

## 1. Objetivo
Construir la interfaz operativa en React + TypeScript + Vite conectada al backend Spring Boot, permitiendo iniciar sesión con JWT, abrir/cerrar turnos de caja y cobrar ventas en tiempo real desde una pantalla POS rápida y limpia.

## 2. Arquitectura Frontend (`frontend/src/`)
- `api/client.ts`: Cliente `fetch` tipado con inyección de JWT (`Bearer`), manejo de errores del `GlobalExceptionHandler` y limpieza de sesión ante `401`.
- `context/AuthContext.tsx`: Estado global de autenticación (`token`, `usuario`, `sucursalActiva`, `login`, `logout`).
- `components/Layout.tsx`: Barra lateral de navegación (POS, Inventario, Compras) y cabecera con usuario, rol, sucursal activa y botón de cerrar sesión.
- `pages/LoginPage.tsx`: Formulario de acceso (`username`, `password`) con feedback claro de errores.
- `pages/PosPage.tsx`:
  - Detección automática de turno activo (`GET /api/v1/cash/turnos/activo?cajaId=1`).
  - Modal/panel de **Apertura de Turno** si no hay turno abierto.
  - Buscador rápido por código de barras o nombre (`GET /api/v1/catalog/pos/buscar`).
  - Carrito de venta (agregar, sumar/restar cantidad, eliminar línea).
  - Panel de cobro: cliente (`CF` por defecto), método de pago, monto recibido, cálculo de vuelto y botón **Cobrar** (`POST /api/v1/pos/ventas`).
  - Modal de **Ticket de Venta** (comprobante `POS-XXXXXX`, desglose de IVA y vuelto, listo para imprimir).
  - Modal de **Cierre de Turno** con arqueo (`POST /api/v1/cash/turnos/{id}/cerrar`).

## 3. Criterios de Aceptación
- Iniciar sesión con `admin` / `Admin123!` guarda el JWT y redirige al POS.
- Si la caja no tiene turno abierto, permite abrirlo desde la interfaz sin recargar.
- Buscar `7401001234567` o `Agua` agrega el producto al carrito, permite cobrar con efectivo, muestra el vuelto exacto y genera el resumen del ticket.
- Cerrar el turno desde la interfaz muestra el monto esperado y la diferencia de arqueo.
