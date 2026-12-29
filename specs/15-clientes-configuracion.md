# SPEC-15: Módulo de Clientes y Configuración del Negocio — Contaria

## 1. Objetivo
Permitir la administración completa de clientes (NIT y datos de contacto) desde el frontend y la configuración centralizada de los datos fiscales y comerciales del negocio para los tickets y el cálculo de IVA.

## 2. Backend (`backend/src/main/java/com/contaria/`)
- **Clientes (`/api/v1/clientes`):**
  - `GET /api/v1/clientes?q={texto}`: Listado y búsqueda por NIT o nombre.
  - `POST /api/v1/clientes`: Crear cliente (validando NIT único).
  - `PUT /api/v1/clientes/{id}`: Editar cliente (bloqueando modificación del NIT `CF`).
- **Configuración del Negocio (`/api/v1/configuracion/negocio`):**
  - `GET /api/v1/configuracion/negocio`: Obtener datos del negocio (accesible para usuarios autenticados para mostrar encabezado en tickets).
  - `PUT /api/v1/configuracion/negocio`: Actualizar nombre comercial, razón social, NIT, dirección, teléfono, pie de ticket y régimen fiscal (`GENERAL_12` / `PEQUENO_CONTRIBUYENTE`), restringido a `ADMIN`.

## 3. Frontend (`frontend/src/`)
- **`components/Layout.tsx`:** Agregar pestañas **Clientes** (`clients`) y **Configuración** (`settings`, solo `ADMIN`).
- **`pages/ClientsPage.tsx`:** Tabla de clientes con buscador, modal de creación/edición y etiqueta protegida para `CF`.
- **`pages/SettingsPage.tsx`:** Formulario de datos del negocio y selector de régimen fiscal con confirmación de guardado.

## 4. Criterios de Aceptación
- Crear un cliente nuevo con NIT y seleccionarlo inmediatamente al cobrar una venta en el **Punto de Venta**.
- Intentar editar el NIT de `CF` queda bloqueado.
- Actualizar el nombre comercial y régimen fiscal desde **Configuración** como `ADMIN` persiste tras recargar la página y se refleja en el sistema.
