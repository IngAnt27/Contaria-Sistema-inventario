# SPEC-04: Seguridad, Autenticación JWT y RBAC — Contaria

## 1. Objetivo
Proteger todos los endpoints del backend mediante autenticación *stateless* con JWT y control de acceso basado en roles (RBAC) y sucursales asignadas.

---

## 2. Roles del Núcleo
1. **`ADMIN`**: Acceso total al sistema, configuración del negocio, usuarios, sucursales y reportes.
2. **`SUPERVISOR`**: Gestión de catálogo, inventario, compras, cortes de caja, anulaciones y reportes.
3. **`CAJERO`**: Apertura/cierre de su turno de caja, ventas en POS, consulta de productos/clientes.
4. **`BODEGUERO`**: Gestión de compras, ajustes de inventario, traslados y consulta de Kardex.

---

## 3. Flujo de Autenticación (JWT)
- **Algoritmo:** HMAC-SHA256 (`HS256`) con clave secreta inyectada por variable de entorno (`JWT_SECRET`).
- **Expiración:** 8 horas (configurable por `JWT_EXPIRATION_MS`, ideal para una jornada laboral en POS).
- **Claims del Token:**
  - `sub`: `username`
  - `userId`: ID numérico del usuario
  - `rol`: nombre del rol (`ADMIN`, `CAJERO`, etc.)
  - `sucursales`: lista de IDs de sucursales a las que tiene acceso

---

## 4. Endpoints de Seguridad (`/api/v1/auth`)
- `POST /api/v1/auth/login` *(Público)*
  - **Request:** `{ "username": "admin", "password": "..." }`
  - **Response (200):**
    ```json
    {
      "token": "eyJhbGciOi...",
      "tipo": "Bearer",
      "expiraEnMs": 28800000,
      "usuario": {
        "id": 1,
        "username": "admin",
        "nombreCompleto": "Administrador Contaria",
        "rol": "ADMIN",
        "sucursales": [{ "id": 1, "codigo": "SUC-01", "nombre": "Casa Matriz" }]
      }
    }
    ```
  - **Errores:** `401 Unauthorized` si credenciales inválidas o usuario inactivo (`activo = false`).

- `GET /api/v1/auth/me` *(Protegido — cualquier usuario autenticado)*
  - **Response (200):** Devuelve el perfil del usuario actual, su rol y sus sucursales autorizadas.

---

## 5. Reglas de Seguridad HTTP
- CSRF deshabilitado (API REST *stateless*).
- `SessionCreationPolicy.STATELESS`.
- CORS habilitado para el frontend local (`http://localhost:5173`).
- Rutas públicas: `/api/v1/auth/login`, `/actuator/health` (si se habilita).
- Toda otra ruta bajo `/api/**` requiere token válido.
- Manejo uniforme de errores `401` (no autenticado) y `403` (sin permisos) en formato JSON estándar.

---

## 6. Datos Semilla Iniciales (Migración `V2__seed_security.sql`)
- 1 registro en `configuracion_negocio` (GTQ, Q, `GENERAL_12`, `12.00`).
- 1 sucursal inicial: `SUC-01` (`Casa Matriz`).
- 4 roles: `ADMIN`, `SUPERVISOR`, `CAJERO`, `BODEGUERO`.
- 1 usuario administrador inicial:
  - `username`: `admin`
  - `password` (solo desarrollo): `Admin123!` (almacenado como hash BCrypt)
  - Asignado a `Casa Matriz` en `usuario_sucursales`.

---

## 7. Criterios de Aceptación
- Un `POST /api/v1/auth/login` con credenciales válidas devuelve un JWT firmado.
- Un `GET /api/v1/auth/me` sin token devuelve `401 Unauthorized` en JSON.
- Un `GET /api/v1/auth/me` con `Authorization: Bearer <token>` devuelve los datos del usuario `admin` y su sucursal `Casa Matriz`.
