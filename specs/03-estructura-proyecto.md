cat << 'EOF' > specs/03-estructura-proyecto.md
# SPEC-03: Estructura del Proyecto y Entorno Local — Contaria

## 1. Organización del Backend (`backend/src/main/java/com/contaria/`)
Arquitectura modular por dominio, con capas internas (`controller`, `service`, `repository`, `entity`, `dto`):
- `shared/` — Manejo global de excepciones (`GlobalExceptionHandler`), respuestas estándar de error, auditoría y utilidades.
- `config/` — Configuración de la empresa, sucursales, módulos activos, CORS y OpenAPI/Swagger.
- `security/` — Usuarios, roles, JWT, filtros y configuración de Spring Security.
- `catalog/` — Categorías, unidades de medida, atributos dinámicos, productos, presentaciones y listas de precios.
- `inventory/` — Saldos de inventario (con bloqueo transaccional) y Kardex (`inventario_movimientos`).
- `parties/` — Proveedores y clientes.
- `purchases/` — Compras y recepción de mercadería.
- `cash/` — Cajas, turnos (apertura/cierre) y movimientos manuales de caja.
- `sales/` — Punto de venta (POS), cálculo de impuestos, pagos mixtos y tickets.
- `reports/` — Consultas y reportes del núcleo.
- `fel/` — Interfaz `FelProvider` y adaptadores (Etapa 8).

## 2. Organización del Frontend (`frontend/src/`)
- `api/` — Cliente HTTP (Axios/Fetch) con interceptores JWT.
- `components/` — Componentes reutilizables de UI.
- `features/` — Módulos funcionales (`auth`, `pos`, `catalog`, `inventory`, `purchases`, `cash`, `reports`, `settings`).
- `layouts/` — Estructura principal (sidebar, header, selector de sucursal).
- `store/` — Estado global (sesión, sucursal activa, configuración del negocio).

## 3. Base de Datos Local
- PostgreSQL 16 corriendo en Docker (`docker/docker-compose.yml`).
- Migraciones versionadas en `backend/src/main/resources/db/migration/` con Flyway (`V1__...`, `V2__...`).
EOF