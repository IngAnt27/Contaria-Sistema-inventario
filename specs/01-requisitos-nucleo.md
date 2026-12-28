cat << 'EOF' > specs/01-requisitos-nucleo.md
# SPEC-01: Requisitos del Núcleo — Sistema POS e Inventario (Guatemala)

## 1. Visión y Stack
- **Objetivo:** Sistema comercial adaptable para tiendas, ferreterías y farmacias en Guatemala, sin lógica específica de un cliente escrita fija en el código.
- **Backend:** Java 25, Spring Boot 4.2, Spring Data JPA, Spring Security (JWT), Maven.
- **Base de datos:** PostgreSQL con migraciones Flyway.
- **Frontend:** React + TypeScript + Vite.
- **Despliegue:** Docker (nube o servidor local en red interna).

## 2. Arquitectura y Adaptabilidad
- **Aislamiento:** Single-tenant (una instancia + una base de datos PostgreSQL por negocio).
- **Multi-sucursal:** Soporte nativo desde el núcleo para múltiples sucursales/bodegas por negocio.
- **Configuración dinámica:** Nombre comercial, NIT, logo, moneda (GTQ por defecto), régimen tributario, formato de ticket y módulos activos configurables en BD.
- **Atributos personalizables:** Los productos admiten atributos dinámicos por negocio (ej. marca, medida, calibre, principio activo) almacenados de forma flexible (JSONB + definiciones).

## 3. Reglas de Negocio Inmutables (Núcleo)
1. **Inventario por Kardex:** El stock nunca se edita directamente; se calcula a partir de movimientos inmutables (compras, ventas, traslados, ajustes).
2. **Unidad mínima:** Todo el inventario se guarda en la unidad base indivisible (unidad, metro, libra). Las presentaciones (caja, rollo, quintal) actúan como factores de conversión.
3. **Bloqueo en cero:** No se permite vender si el stock disponible en la sucursal es insuficiente (controlado con bloqueo transaccional en BD para evitar concurrencia).
4. **Precios e impuestos:** Los precios de venta se guardan con impuesto incluido (precio final al público). En cada línea de venta se calcula y persiste el desglose interno (base imponible e impuesto) según el régimen (12% General, 5% Pequeño Contribuyente o Exento).
5. **Listas de precios:** Un producto/presentación soporta múltiples precios diferenciados (ej. Público, Mayorista, Contratista).
6. **Caja y POS:**
   - Múltiples cajas/turnos abiertos simultáneamente en una misma sucursal, con apertura, movimientos y arqueo individual.
   - Soporte de pagos mixtos en una misma venta (efectivo, tarjeta, transferencia, etc.).
   - Comprobante por defecto: ticket interno no fiscal (térmica 58mm/80mm o PDF).
7. **FEL desacoplada:** La facturación electrónica vivirá detrás de una interfaz (`FelProvider`) para cambiar de certificador sin tocar el núcleo (implementación en Etapa 8).

## 4. Alcance por Fases
- **Núcleo (Etapas 2–7):** Configuración, Sucursales/Bodegas, Usuarios y Roles (JWT), Productos (categorías, atributos, unidades, listas de precios), Proveedores, Clientes, Compras, Inventario (Kardex), Caja y POS (código de barras, pagos mixtos, tickets), Reportes básicos.
- **Opcionales (Etapa 8):** Lotes y vencimientos, Cotizaciones, Ventas al crédito, Promociones, FEL.
EOF