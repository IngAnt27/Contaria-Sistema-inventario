# SPEC-14: Empaquetado y Despliegue con Docker Compose — Contaria

## 1. Objetivo
Empaquetar el stack completo (PostgreSQL 16, Backend Spring Boot y Frontend React/Vite) en contenedores reproducibles para desplegar el sistema en cualquier servidor o equipo local con un solo comando (`docker compose up -d --build`).

## 2. Artefactos a Crear
- **`backend/Dockerfile`:** Build multi-stage (Maven + Eclipse Temurin 25) ejecutando el JAR con `TZ=America/Guatemala`.
- **`frontend/nginx.conf`:** Servidor de archivos estáticos de la SPA con `try_files` y proxy inverso `/api/` → `http://backend:8080`.
- **`frontend/Dockerfile`:** Build multi-stage (Node 22 Alpine para `npm run build` → Nginx Alpine).
- **`docker-compose.yml`:** Orquestación de `db` (PostgreSQL 16 con volumen `pgdata` y `healthcheck`), `backend` (dependiente de `db` healthy) y `frontend` (expuesto en puerto `80` o configurable por `.env`).
- **`.env.example`:** Plantilla de variables de entorno (`POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD`, `JWT_SECRET`, `APP_PORT`).

## 3. Criterios de Aceptación
- Ejecutar `docker compose up -d --build` levanta los 3 contenedores en estado `healthy` / `running`.
- Flyway ejecuta automáticamente todas las migraciones (`V1` a `V5`) sobre la base de datos del contenedor sin errores.
- Abrir `http://localhost` (o el puerto definido en `APP_PORT`) carga el Login de Contaria POS, permite iniciar sesión con `admin` / `Admin123!` y operar los 5 módulos (`POS`, `Ventas`, `Inventario`, `Compras`, `Catálogo`).
