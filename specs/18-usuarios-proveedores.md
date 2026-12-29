# SPEC-18: Gestión de Usuarios y Proveedores — Contaria

## 1. Objetivo
Completar la administración operativa del negocio permitiendo gestionar el directorio de proveedores y las cuentas de usuarios con sus roles y sucursales asignadas directamente desde el frontend.

## 2. Backend (`backend/src/main/java/com/contaria/`)
- **Proveedores:** Reutilizar los endpoints existentes en `/api/v1/parties/proveedores` (`GET`, `POST`, `PUT`, `DELETE`).
- **Usuarios (`/api/v1/usuarios`):** Restringido a `@PreAuthorize("hasRole('ADMIN')")`.
  - `GET /api/v1/usuarios`: Listado de usuarios con su rol, estado (`activo`) y sucursales asignadas.
  - `POST /api/v1/usuarios`: Crear usuario (username único, nombre completo, password encriptado con `BCrypt`, rol y lista de sucursales).
  - `PUT /api/v1/usuarios/{id}`: Actualizar nombre completo, rol, estado, sucursales y opcionalmente restablecer contraseña.
  - **Regla de seguridad:** Bloquear que el usuario autenticado se desactive a sí mismo o se quite el rol `ADMIN`.

## 3. Frontend (`frontend/src/`)
- **`components/Layout.tsx`:** Agregar pestañas **Proveedores** (`suppliers`, visible para `ADMIN`, `SUPERVISOR`, `BODEGUERO`) y **Usuarios** (`users`, solo `ADMIN`).
- **`pages/SuppliersPage.tsx`:** Tabla de proveedores con buscador y formulario de creación/edición/desactivación.
- **`pages/UsersPage.tsx`:** Tabla de usuarios con rol, sucursales, estado y formulario para crear/editar o cambiar contraseña.

## 4. Criterios de Aceptación
- Crear un proveedor nuevo en **Proveedores** y verificar que aparezca disponible al registrar una compra en **Compras**.
- Crear un usuario con rol `CAJERO`, cerrar sesión e iniciar sesión con sus credenciales confirmando que solo ve las pestañas permitidas para su rol.
- Intentar desactivar la propia cuenta `admin` queda bloqueado.
