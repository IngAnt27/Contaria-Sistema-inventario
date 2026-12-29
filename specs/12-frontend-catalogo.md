# SPEC-12: Frontend de Catálogo Adaptable (Productos, Presentaciones y Precios) — Contaria

## 1. Objetivo
Permitir a administradores y bodegueros administrar el catálogo de productos desde la interfaz web, incluyendo categorías, presentaciones con factor de conversión, códigos de barras y precios de venta.

## 2. Componentes y Funcionalidades (`frontend/src/`)
- **`components/Layout.tsx`:** Agregar pestaña **Catálogo** (`catalog`) visible para `ADMIN`, `SUPERVISOR` y `BODEGUERO`.
- **`pages/CatalogPage.tsx`:**
  - Listado de productos (`GET /api/v1/catalog/productos`) con filtro local por SKU, nombre o categoría.
  - Modal **Nuevo Producto** (`POST /api/v1/catalog/productos`):
    - Campos: `sku`, `nombre`, `categoriaId` (cargado de `GET /api/v1/catalog/categorias`), `unidadBaseId` (cargado de `GET /api/v1/catalog/unidades`), `stockMinimo` y atributos dinámicos clave/valor opcionales.
    - Sección opcional para crear la presentación base y su precio en el mismo flujo.
  - Modal **Presentaciones y Precios** de un producto:
    - Lista las presentaciones existentes (`factorConversion`, `codigoBarras`, precio).
    - Formulario para agregar nueva presentación (`POST /api/v1/catalog/productos/{id}/presentaciones`) y asignar/actualizar precio (`POST /api/v1/catalog/precios`).

## 3. Criterios de Aceptación
- Entrar a la pestaña **Catálogo** muestra `Agua Pura 600ml` (`BEB-001`) con su categoría y unidad base.
- Crear un producto nuevo (ej. `BEB-002` — `Jugo de Naranja 500ml`) con presentación y precio lo hace aparecer inmediatamente en el buscador del **POS** y en **Compras**.
- Agregar una presentación adicional (ej. `Six-Pack` con `factorConversion: 6`) queda disponible para venderse en el POS.
