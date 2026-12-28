# SPEC-06: Inventario por Sucursal y Kardex Estricto — Contaria

## 1. Objetivo
Garantizar trazabilidad total de existencias por sucursal mediante un Kardex inmutable en unidad base, impidiendo stock negativo y previniendo condiciones de carrera en operaciones concurrentes.

---

## 2. Reglas de Negocio
1. **Unidad base única:** Todo saldo (`inventario_saldos`) y movimiento (`inventario_movimientos`) se registra en la `unidad_base` del producto (`NUMERIC(14,4)`).
2. **Inmutabilidad del Kardex:** No existen operaciones `UPDATE` ni `DELETE` sobre `inventario_movimientos`.
3. **Stock no negativo:** Ninguna salida (`VENTA`, `AJUSTE_SALIDA`, `TRASLADO_SALIDA`) puede dejar `stock_actual < 0`. Si no alcanza, la transacción falla con `409 Conflict`.
4. **Concurrencia segura:** Toda actualización de `inventario_saldos` usa bloqueo pesimista (`SELECT ... FOR UPDATE`) dentro de la transacción.
5. **Costo promedio ponderado:** En entradas con costo (`COMPRA` o `AJUSTE_ENTRADA` con `costoUnitario > 0`), se recalcula `productos.costo_promedio`:
   - `nuevo_costo = ((stock_total_anterior * costo_anterior) + (cantidad_entrada * costo_entrada)) / (stock_total_anterior + cantidad_entrada)`
6. **Traslados atómicos:** Un traslado entre sucursales (`sucursalOrigenId -> sucursalDestinoId`) ejecuta `TRASLADO_SALIDA` y `TRASLADO_ENTRADA` en una sola transacción. Ambos deben pertenecer a sucursales distintas y activas.

---

## 3. Permisos RBAC
- **Consulta de saldos, alertas de stock mínimo y Kardex (`GET`):** `ADMIN`, `SUPERVISOR`, `BODEGUERO`, `CAJERO`.
- **Ajustes manuales y traslados (`POST`):** `ADMIN`, `SUPERVISOR`, `BODEGUERO`.

---

## 4. Endpoints REST (`/api/v1/inventory`)

- `GET /api/v1/inventory/saldos?sucursalId={id}&soloBajoMinimo={false}`
  - Devuelve el inventario actual de la sucursal (producto, SKU, unidad base, `stockActual`, `stockMinimo`, `costoPromedio`, indicador `bajoMinimo`).
- `GET /api/v1/inventory/kardex?sucursalId={id}&productoId={id}`
  - Devuelve el historial cronológico descendente de movimientos (`tipo`, `cantidadBase`, `stockAnterior`, `stockResultante`, `costoUnitario`, `referenciaTipo`, `observacion`, `usuario`, `creadoEn`).
- `POST /api/v1/inventory/ajustes`
  - **Request:**
    ```json
    {
      "sucursalId": 1,
      "productoId": 1,
      "tipo": "AJUSTE_ENTRADA",
      "cantidadBase": 50.0000,
      "costoUnitario": 3.25,
      "observacion": "Inventario inicial"
    }
    ```
  - Solo acepta `tipo` en `['AJUSTE_ENTRADA', 'AJUSTE_SALIDA']`.
- `POST /api/v1/inventory/traslados`
  - **Request:**
    ```json
    {
      "sucursalOrigenId": 1,
      "sucursalDestinoId": 2,
      "productoId": 1,
      "cantidadBase": 10.0000,
      "observacion": "Reposición sucursal 2"
    }
    ```

---

## 5. Criterios de Aceptación
- Registrar un `AJUSTE_ENTRADA` de 50 unidades crea el saldo en `inventario_saldos` (`stock_actual = 50`), actualiza `costo_promedio` del producto y deja un registro en `inventario_movimientos` (`stock_anterior = 0`, `stock_resultante = 50`).
- Intentar un `AJUSTE_SALIDA` mayor al stock disponible devuelve `409 Conflict` y no altera `inventario_saldos` ni `inventario_movimientos`.
- Consultar `/api/v1/inventory/kardex` devuelve el historial exacto con el usuario autenticado que realizó cada movimiento.
