cat << 'EOF' > specs/02-modelo-datos.md
# SPEC-02: Modelo de Base de Datos (PostgreSQL) — Contaria

## 1. Convenciones Técnicas
- **Motor:** PostgreSQL 16+.
- **Llaves primarias:** `BIGSERIAL` (`id`).
- **Fechas:** `TIMESTAMPTZ` con valor por defecto `NOW()`.
- **Dinero y cantidades:** `NUMERIC(12,2)` para precios/totales; `NUMERIC(14,4)` para cantidades, costos unitarios y factores de conversión.
- **Borrado lógico:** Columna `activo BOOLEAN NOT NULL DEFAULT TRUE` en catálogos (nunca borrar físicamente productos o clientes con historial).

---

## 2. Dominios y Tablas del Núcleo

### A. Configuración y Organización
1. **`configuracion_negocio`** (1 sola fila por instalación)
   - `id`, `nombre_comercial`, `razon_social`, `nit`, `direccion`, `telefono`, `logo_url`
   - `moneda_codigo` (default `'GTQ'`), `moneda_simbolo` (default `'Q'`)
   - `regimen_tributario` (`'GENERAL_12'`, `'PEQUENO_5'`, `'EXENTO'`)
   - `porcentaje_iva` (`NUMERIC(5,2)`, ej. `12.00` o `5.00` o `0.00`)
   - `formato_ticket` (`'TERMICA_80MM'`, `'TERMICA_58MM'`, `'PDF_CARTA'`)
   - `pie_ticket` (`TEXT`)

2. **`modulos_activos`**
   - `codigo` (`VARCHAR(50)` PK: `'LOTES'`, `'COTIZACIONES'`, `'CREDITO'`, `'PROMOCIONES'`, `'FEL'`)
   - `habilitado` (`BOOLEAN NOT NULL DEFAULT FALSE`)
   - `configuracion` (`JSONB` para parámetros propios del módulo)

3. **`sucursales`** (tiendas o bodegas)
   - `id`, `codigo` (UNIQUE), `nombre`, `direccion`, `telefono`, `es_bodega` (`BOOLEAN`), `activo`

---

### B. Seguridad (RBAC + JWT)
4. **`roles`**
   - `id`, `nombre` (`'ADMIN'`, `'CAJERO'`, `'BODEGUERO'`, `'SUPERVISOR'`), `permisos` (`JSONB`)

5. **`usuarios`**
   - `id`, `nombre_completo`, `username` (UNIQUE), `email` (UNIQUE), `password_hash`, `rol_id` (FK -> `roles`), `activo`, `creado_en`

6. **`usuario_sucursales`** (a qué sucursales tiene acceso cada usuario)
   - `usuario_id` (FK), `sucursal_id` (FK) — PK compuesta

---

### C. Catálogo Adaptable, Unidades y Precios
7. **`categorias`**
   - `id`, `nombre`, `categoria_padre_id` (FK -> `categorias`, nullable), `activo`

8. **`unidades_medida`**
   - `id`, `nombre` (ej. `'Unidad'`, `'Metro'`, `'Libra'`, `'Caja'`), `abreviatura` (`'und'`, `'m'`, `'lb'`, `'cja'`), `permite_decimales` (`BOOLEAN`), `activo`

9. **`definicion_atributos`** (adaptabilidad por tipo de negocio)
   - `id`, `codigo` (UNIQUE, ej. `'marca'`, `'calibre'`, `'principio_activo'`), `etiqueta`, `tipo_dato` (`'TEXTO'`, `'NUMERO'`, `'LISTA'`, `'BOOLEANO'`), `opciones` (`JSONB`), `requerido` (`BOOLEAN`), `activo`

10. **`productos`**
    - `id`, `sku` (UNIQUE), `nombre`, `descripcion`, `categoria_id` (FK)
    - `unidad_base_id` (FK -> `unidades_medida`, unidad mínima del Kardex)
    - `stock_minimo` (`NUMERIC(14,4)`), `costo_promedio` (`NUMERIC(14,4)`)
    - `atributos` (`JSONB NOT NULL DEFAULT '{}'`) — *índice GIN*
    - `activo`, `creado_en`, `actualizado_en`

11. **`producto_presentaciones`** (cómo se compra o vende el producto)
    - `id`, `producto_id` (FK), `unidad_medida_id` (FK)
    - `nombre` (ej. `'Unidad'`, `'Caja x 24'`, `'Rollo 100m'`)
    - `codigo_barras` (`VARCHAR(64)` UNIQUE, nullable — usado por lector POS)
    - `factor_conversion` (`NUMERIC(14,4) NOT NULL`, ej. `1` o `24` o `100`)
    - `es_default_venta` (`BOOLEAN`), `activo`

12. **`listas_precios`**
    - `id`, `nombre` (`'Público'`, `'Mayorista'`, `'Contratista'`), `es_default` (`BOOLEAN`), `activo`

13. **`presentacion_precios`**
    - `id`, `presentacion_id` (FK), `lista_precio_id` (FK)
    - `precio_final` (`NUMERIC(12,2) NOT NULL` — incluye impuesto)
    - UNIQUE `(presentacion_id, lista_precio_id)`

---

### D. Inventario (Kardex Estricto)
14. **`inventario_saldos`** (tabla operativa bloqueable en transacciones)
    - `sucursal_id` (FK), `producto_id` (FK) — PK compuesta
    - `stock_actual` (`NUMERIC(14,4) NOT NULL DEFAULT 0 CHECK (stock_actual >= 0)`)
    - `actualizado_en`
    - *Regla:* Solo se actualiza dentro de la misma transacción que inserta en `inventario_movimientos`.

15. **`inventario_movimientos`** (Kardex inmutable)
    - `id`, `sucursal_id` (FK), `producto_id` (FK)
    - `tipo` (`'COMPRA'`, `'VENTA'`, `'AJUSTE_ENTRADA'`, `'AJUSTE_SALIDA'`, `'TRASLADO_ENTRADA'`, `'TRASLADO_SALIDA'`, `'ANULACION_VENTA'`)
    - `cantidad_base` (`NUMERIC(14,4)` — positivo entrada, negativo salida)
    - `stock_anterior` (`NUMERIC(14,4)`), `stock_resultante` (`NUMERIC(14,4)`)
    - `costo_unitario` (`NUMERIC(14,4)`)
    - `referencia_tipo` (`'COMPRA'`, `'VENTA'`, `'AJUSTE'`, `'TRASLADO'`), `referencia_id` (`BIGINT`)
    - `observacion`, `usuario_id` (FK), `creado_en`

---

### E. Terceros
16. **`proveedores`**
    - `id`, `nit`, `nombre`, `telefono`, `email`, `direccion`, `activo`

17. **`clientes`**
    - `id`, `nit` (default `'CF'`), `nombre`, `telefono`, `email`, `direccion`, `lista_precio_id` (FK nullable), `activo`

---

### F. Compras
18. **`compras`**
    - `id`, `sucursal_id` (FK), `proveedor_id` (FK), `usuario_id` (FK)
    - `numero_documento`, `fecha_compra`, `total` (`NUMERIC(12,2)`), `estado` (`'COMPLETADA'`, `'ANULADA'`), `observacion`, `creado_en`

19. **`compra_detalles`**
    - `id`, `compra_id` (FK), `producto_id` (FK), `presentacion_id` (FK)
    - `cantidad_presentacion` (`NUMERIC(14,4)`), `cantidad_base` (`NUMERIC(14,4)`)
    - `costo_unitario_presentacion` (`NUMERIC(14,4)`), `subtotal` (`NUMERIC(12,2)`)

---

### G. Caja y Punto de Venta (POS)
20. **`cajas`**
    - `id`, `sucursal_id` (FK), `nombre` (ej. `'Caja 1'`, `'Caja Mostrador'`), `activo`

21. **`turnos_caja`** (múltiples cajas abiertas simultáneamente)
    - `id`, `caja_id` (FK), `usuario_id` (FK)
    - `fecha_apertura`, `monto_apertura` (`NUMERIC(12,2)`)
    - `fecha_cierre` (nullable), `monto_esperado` (`NUMERIC(12,2)`), `monto_contado` (`NUMERIC(12,2)`), `diferencia` (`NUMERIC(12,2)`)
    - `estado` (`'ABIERTA'`, `'CERRADA'`), `observacion_cierre`

22. **`caja_movimientos`** (ingresos/egresos manuales de caja: retiros, pagos menores)
    - `id`, `turno_caja_id` (FK), `tipo` (`'INGRESO'`, `'EGRESO'`), `monto` (`NUMERIC(12,2)`), `concepto`, `usuario_id` (FK), `creado_en`

23. **`ventas`**
    - `id`, `numero_ticket` (UNIQUE), `sucursal_id` (FK), `turno_caja_id` (FK), `cliente_id` (FK), `usuario_id` (FK)
    - `subtotal_sin_impuesto` (`NUMERIC(12,2)`), `impuesto_total` (`NUMERIC(12,2)`), `descuento_total` (`NUMERIC(12,2)`), `total` (`NUMERIC(12,2)`)
    - `estado` (`'COMPLETADA'`, `'ANULADA'`)
    - `fel_uuid` (`VARCHAR(100)` nullable), `fel_serie` (nullable), `fel_numero` (nullable), `fel_estado` (`'NO_APLICA'`, `'PENDIENTE'`, `'CERTIFICADA'`, `'ANULADA'`)
    - `creado_en`

24. **`venta_detalles`**
    - `id`, `venta_id` (FK), `producto_id` (FK), `presentacion_id` (FK)
    - `cantidad_presentacion` (`NUMERIC(14,4)`), `cantidad_base` (`NUMERIC(14,4)`)
    - `precio_unitario_final` (`NUMERIC(12,2)`), `descuento` (`NUMERIC(12,2)`)
    - `base_imponible` (`NUMERIC(12,2)`), `impuesto` (`NUMERIC(12,2)`), `subtotal_final` (`NUMERIC(12,2)`)

25. **`venta_pagos`** (pagos mixtos)
    - `id`, `venta_id` (FK), `metodo` (`'EFECTIVO'`, `'TARJETA'`, `'TRANSFERENCIA'`, `'OTRO'`)
    - `monto` (`NUMERIC(12,2)`), `referencia` (nullable, ej. últimos 4 dígitos o boleta), `recibido` (nullable), `cambio` (nullable)

---

## 3. Criterios de Aceptación de SPEC-02
- Un producto puede venderse en múltiples presentaciones y el descuento en `inventario_saldos` siempre ocurre en `cantidad_base` (`cantidad_presentacion * factor_conversion`).
- La restricción `CHECK (stock_actual >= 0)` en `inventario_saldos` garantiza a nivel de base de datos que el stock nunca sea negativo.
- Una venta puede dividirse en N filas en `venta_pagos` cuya suma sea igual a `ventas.total`.
- Las columnas `fel_*` en `ventas` permiten integrar cualquier certificador en Etapa 8 sin romper el núcleo.
EOF