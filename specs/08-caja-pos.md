# SPEC-08: Cajas, Turnos y Punto de Venta (POS) — Contaria

## 1. Objetivo
Operar múltiples cajas simultáneas por sucursal con control estricto de apertura/cierre de turno, cobros rápidos con pagos mixtos, descuento automático de inventario en Kardex y anulación compensatoria de ventas.

## 2. Reglas de Negocio
1. **Turno único abierto por caja:** Una caja física solo puede tener un turno `ABIERTO` a la vez (`409 Conflict` si ya existe uno).
2. **Venta requiere turno abierto:** Toda venta debe referenciar un `turnoCajaId` en estado `ABIERTO`.
3. **Cálculo fiscal (Guatemala):** Precios finales con IVA incluido. En `GENERAL_12` (`12%`): `subtotal_gravado = total / 1.12` e `impuesto = total - subtotal_gravado`. En `PEQUENO_CONTRIBUYENTE`: `impuesto = 0.00`.
4. **Pagos mixtos y vuelto:** `suma(pagos) >= total`. Solo se permite excedente (vuelto) si existe pago en `EFECTIVO`.
5. **Descuento atómico en Kardex:** Cada línea descuenta `cantidadBase = cantidadPresentacion * factorConversion` mediante `InventarioService` (`VENTA`). Si falta stock, toda la venta hace rollback (`409 Conflict`).
6. **Anulación de venta:** Solo `ADMIN` o `SUPERVISOR` pueden anular una venta `COMPLETADA`, devolviendo el stock con `ANULACION_VENTA`.
7. **Arqueo de cierre:** `montoCierreEsperado = montoApertura + ventasEfectivoNeto + ingresosCaja - egresosCaja`; `diferencia = montoCierreDeclarado - montoCierreEsperado`.

## 3. Permisos RBAC
- **Cajas:** Lectura todos; creación solo `ADMIN` y `SUPERVISOR`.
- **Turnos, movimientos de caja y ventas:** `ADMIN`, `SUPERVISOR`, `CAJERO`.
- **Anulación de ventas:** Solo `ADMIN` y `SUPERVISOR`.

## 4. Endpoints REST
- **Cajas y Turnos (`/api/v1/cash`):** `GET/POST /cajas`, `GET /turnos/activo`, `POST /turnos/abrir`, `POST /turnos/{id}/movimientos`, `POST /turnos/{id}/cerrar`.
- **POS (`/api/v1/pos`):** `POST /ventas`, `GET /ventas?sucursalId=`, `GET /ventas/{id}`, `POST /ventas/{id}/anular`.

## 5. Datos Semilla (`V5__seed_cash.sql`)
- 1 caja inicial en `Casa Matriz` (`sucursal_id = 1`): `Caja Principal`.

## 6. Criterios de Aceptación
- Abrir un turno en `Caja Principal` con Q500.00 permite cobrar; un segundo turno simultáneo devuelve `409 Conflict`.
- Cobrar 3 unidades a Q5.00 pagando con Q20.00 en efectivo genera `total = 15.00`, `impuesto = 1.61`, `vuelto = 5.00` y descuenta 3 en Kardex.
- Cerrar declarando Q515.00 devuelve `montoCierreEsperado = 515.00` y `diferencia = 0.00`.
