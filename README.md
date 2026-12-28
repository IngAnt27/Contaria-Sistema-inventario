cat << 'EOF' > README.md
# Sistema de Inventario y POS (Guatemala)

Sistema comercial adaptable (Single-tenant, Multi-sucursal) desarrollado bajo **Spec-Driven Development (SDD)**.

## Stack
- **Backend:** Java 25, Spring Boot 4.2, Spring Data JPA, Spring Security (JWT), Maven
- **Base de datos:** PostgreSQL + Flyway
- **Frontend:** React + TypeScript + Vite
- **Despliegue:** Docker

## Especificaciones
Toda la arquitectura y reglas de negocio viven en la carpeta `/specs`.
EOF