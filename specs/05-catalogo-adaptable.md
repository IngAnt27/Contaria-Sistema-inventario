# SPEC-05: Catálogo Adaptable, Presentaciones y Listas de Precios — Contaria

## 1. Objetivo
Permitir gestionar el catálogo de cualquier tipo de negocio (tienda, ferretería, farmacia) sin modificar código, soportando atributos dinámicos (`JSONB`), múltiples presentaciones por producto con factor de conversión hacia la unidad base, y múltiples listas de precios finales.

---

## 2. Reglas de Negocio
1. **Unidad base obligatoria:** Todo producto tiene una `unidad_base_id` (la unidad mínima en la que se lleva el Kardex, ej. `Unidad`, `Metro`, `Libra`).
2. **Presentaciones y factor de conversión:** Un producto puede venderse en múltiples presentaciones (`factor_conversion > 0`). Ejemplo: `Caja x 24` tiene `factor_conversion = 24`. Al menos una presentación debe estar activa y marcada como `es_default_venta = true`.
3. **Código de barras único:** Si se asigna `codigo_barras` a una presentación, debe ser único en todo el sistema.
4. **Precios finales:** `presentacion_precios.precio_final` siempre incluye impuesto (IVA) y debe ser `>= 0`.
5. **Atributos dinámicos:** El campo `productos.atributos` (`JSONB`) se valida contra `definicion_atributos` activos: todo atributo con `requerido = true` debe estar presente y no vacío.
6. **Borrado lógico:** Eliminar una categoría, atributo o producto solo cambia `activo = false` para preservar el historial de compras y ventas.

---

## 3. Permisos RBAC
- **Lectura (`GET`):** Todos los roles autenticados (`ADMIN`, `SUPERVISOR`, `CAJERO`, `BODEGUERO`).
- **Escritura (`POST`, `PUT`, `DELETE`):** Solo `ADMIN` y `SUPERVISOR`.

---

## 4. Endpoints REST (`/api/v1/catalog`)

### A. Catálogos Auxiliares
- `GET /api/v1/catalog/categorias` — Lista categorías activas.
- `POST /api/v1/catalog/categorias` — Crea categoría (soporta `categoriaPadreId` opcional).
- `GET /api/v1/catalog/unidades` — Lista unidades de medida activas.
- `POST /api/v1/catalog/unidades` — Crea unidad de medida (`nombre`, `abreviatura`, `permiteDecimales`).
- `GET /api/v1/catalog/atributos` — Lista definiciones de atributos activos.
- `POST /api/v1/catalog/atributos` — Crea definición de atributo (`codigo`, `etiqueta`, `tipoDato`, `opciones`, `requerido`).
- `GET /api/v1/catalog/listas-precios` — Lista las listas de precios activas.
- `POST /api/v1/catalog/listas-precios` — Crea nueva lista de precios.

### B. Productos, Presentaciones y Precios
- `GET /api/v1/catalog/productos?q=&categoriaId=` — Lista productos activos con sus presentaciones y precios (filtrable por texto en nombre/SKU o por categoría).
- `GET /api/v1/catalog/productos/{id}` — Detalle completo del producto con presentaciones y precios.
- `POST /api/v1/catalog/productos` — Crea producto junto con sus presentaciones y precios iniciales en una sola transacción.
- `PUT /api/v1/catalog/productos/{id}` — Actualiza datos generales y atributos JSONB del producto.
- `DELETE /api/v1/catalog/productos/{id}` — Desactiva el producto (`activo = false`).
- `POST /api/v1/catalog/productos/{id}/presentaciones` — Agrega una presentación adicional con sus precios.

### C. Búsqueda Rápida para POS
- `GET /api/v1/catalog/pos/buscar?q={texto}&listaPrecioId={opcional}`
  - Si `q` coincide exactamente con un `codigo_barras` activo, devuelve esa presentación de inmediato.
  - Si no, busca coincidencias parciales por `sku` o `nombre` (máximo 20 resultados) devolviendo el precio de la lista solicitada (o la lista `es_default = true`).

---

## 5. Datos Semilla Iniciales (Migración `V3__seed_catalog.sql`)
- **Categoría inicial:** `General`.
- **Unidades de medida base:**
  - `Unidad` (`und`, decimales: `false`)
  - `Libra` (`lb`, decimales: `true`)
  - `Kilogramo` (`kg`, decimales: `true`)
  - `Metro` (`m`, decimales: `true`)
  - `Litro` (`lt`, decimales: `true`)
  - `Caja` (`cja`, decimales: `false`)
  - `Paquete` (`pqt`, decimales: `false`)
- **Listas de precios:**
  - `Público` (`es_default = true`)
  - `Mayorista` (`es_default = false`)

---

## 6. Criterios de Aceptación
- Un `ADMIN` o `SUPERVISOR` puede definir un atributo dinámico (ej. `marca` o `calibre`) y crear un producto con ese atributo en `JSONB`, su presentación con código de barras y su precio en lista `Público`.
- Un `CAJERO` puede consultar `/api/v1/catalog/pos/buscar?q=...` pero recibe `403 Forbidden` si intenta crear o eliminar un producto.
- Si se intenta crear un producto con un `sku` o `codigo_barras` duplicado, la API devuelve `409 Conflict` con mensaje claro en JSON.
