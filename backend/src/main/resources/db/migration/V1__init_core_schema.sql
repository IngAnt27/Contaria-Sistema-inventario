-- ============================================================================
-- V1: Esquema inicial del núcleo Contaria (basado en SPEC-02)
-- ============================================================================

-- A. Configuración y Organización
CREATE TABLE configuracion_negocio (
    id BIGSERIAL PRIMARY KEY,
    nombre_comercial VARCHAR(150) NOT NULL,
    razon_social VARCHAR(200),
    nit VARCHAR(25) NOT NULL DEFAULT 'CF',
    direccion TEXT,
    telefono VARCHAR(30),
    logo_url TEXT,
    moneda_codigo VARCHAR(10) NOT NULL DEFAULT 'GTQ',
    moneda_simbolo VARCHAR(5) NOT NULL DEFAULT 'Q',
    regimen_tributario VARCHAR(20) NOT NULL DEFAULT 'GENERAL_12'
        CHECK (regimen_tributario IN ('GENERAL_12', 'PEQUENO_5', 'EXENTO')),
    porcentaje_iva NUMERIC(5,2) NOT NULL DEFAULT 12.00,
    formato_ticket VARCHAR(20) NOT NULL DEFAULT 'TERMICA_80MM'
        CHECK (formato_ticket IN ('TERMICA_80MM', 'TERMICA_58MM', 'PDF_CARTA')),
    pie_ticket TEXT
);

CREATE TABLE modulos_activos (
    codigo VARCHAR(50) PRIMARY KEY,
    habilitado BOOLEAN NOT NULL DEFAULT FALSE,
    configuracion JSONB NOT NULL DEFAULT '{}'::jsonb
);

CREATE TABLE sucursales (
    id BIGSERIAL PRIMARY KEY,
    codigo VARCHAR(30) NOT NULL UNIQUE,
    nombre VARCHAR(120) NOT NULL,
    direccion TEXT,
    telefono VARCHAR(30),
    es_bodega BOOLEAN NOT NULL DEFAULT FALSE,
    activo BOOLEAN NOT NULL DEFAULT TRUE
);

-- B. Seguridad (RBAC + JWT)
CREATE TABLE roles (
    id BIGSERIAL PRIMARY KEY,
    nombre VARCHAR(40) NOT NULL UNIQUE,
    permisos JSONB NOT NULL DEFAULT '[]'::jsonb
);

CREATE TABLE usuarios (
    id BIGSERIAL PRIMARY KEY,
    nombre_completo VARCHAR(150) NOT NULL,
    username VARCHAR(60) NOT NULL UNIQUE,
    email VARCHAR(150) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    rol_id BIGINT NOT NULL REFERENCES roles(id),
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    creado_en TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE usuario_sucursales (
    usuario_id BIGINT NOT NULL REFERENCES usuarios(id) ON DELETE CASCADE,
    sucursal_id BIGINT NOT NULL REFERENCES sucursales(id) ON DELETE CASCADE,
    PRIMARY KEY (usuario_id, sucursal_id)
);

-- C. Catálogo Adaptable, Unidades y Precios
CREATE TABLE categorias (
    id BIGSERIAL PRIMARY KEY,
    nombre VARCHAR(120) NOT NULL,
    categoria_padre_id BIGINT REFERENCES categorias(id),
    activo BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE unidades_medida (
    id BIGSERIAL PRIMARY KEY,
    nombre VARCHAR(60) NOT NULL UNIQUE,
    abreviatura VARCHAR(15) NOT NULL UNIQUE,
    permite_decimales BOOLEAN NOT NULL DEFAULT FALSE,
    activo BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE definicion_atributos (
    id BIGSERIAL PRIMARY KEY,
    codigo VARCHAR(60) NOT NULL UNIQUE,
    etiqueta VARCHAR(100) NOT NULL,
    tipo_dato VARCHAR(20) NOT NULL
        CHECK (tipo_dato IN ('TEXTO', 'NUMERO', 'LISTA', 'BOOLEANO')),
    opciones JSONB NOT NULL DEFAULT '[]'::jsonb,
    requerido BOOLEAN NOT NULL DEFAULT FALSE,
    activo BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE productos (
    id BIGSERIAL PRIMARY KEY,
    sku VARCHAR(60) NOT NULL UNIQUE,
    nombre VARCHAR(200) NOT NULL,
    descripcion TEXT,
    categoria_id BIGINT REFERENCES categorias(id),
    unidad_base_id BIGINT NOT NULL REFERENCES unidades_medida(id),
    stock_minimo NUMERIC(14,4) NOT NULL DEFAULT 0,
    costo_promedio NUMERIC(14,4) NOT NULL DEFAULT 0,
    atributos JSONB NOT NULL DEFAULT '{}'::jsonb,
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    creado_en TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    actualizado_en TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_productos_atributos_gin ON productos USING GIN (atributos);

CREATE TABLE producto_presentaciones (
    id BIGSERIAL PRIMARY KEY,
    producto_id BIGINT NOT NULL REFERENCES productos(id),
    unidad_medida_id BIGINT NOT NULL REFERENCES unidades_medida(id),
    nombre VARCHAR(100) NOT NULL,
    codigo_barras VARCHAR(64) UNIQUE,
    factor_conversion NUMERIC(14,4) NOT NULL CHECK (factor_conversion > 0),
    es_default_venta BOOLEAN NOT NULL DEFAULT FALSE,
    activo BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE listas_precios (
    id BIGSERIAL PRIMARY KEY,
    nombre VARCHAR(80) NOT NULL UNIQUE,
    es_default BOOLEAN NOT NULL DEFAULT FALSE,
    activo BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE presentacion_precios (
    id BIGSERIAL PRIMARY KEY,
    presentacion_id BIGINT NOT NULL REFERENCES producto_presentaciones(id),
    lista_precio_id BIGINT NOT NULL REFERENCES listas_precios(id),
    precio_final NUMERIC(12,2) NOT NULL CHECK (precio_final >= 0),
    UNIQUE (presentacion_id, lista_precio_id)
);

-- D. Inventario (Kardex Estricto)
CREATE TABLE inventario_saldos (
    sucursal_id BIGINT NOT NULL REFERENCES sucursales(id),
    producto_id BIGINT NOT NULL REFERENCES productos(id),
    stock_actual NUMERIC(14,4) NOT NULL DEFAULT 0 CHECK (stock_actual >= 0),
    actualizado_en TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (sucursal_id, producto_id)
);

CREATE TABLE inventario_movimientos (
    id BIGSERIAL PRIMARY KEY,
    sucursal_id BIGINT NOT NULL REFERENCES sucursales(id),
    producto_id BIGINT NOT NULL REFERENCES productos(id),
    tipo VARCHAR(30) NOT NULL
        CHECK (tipo IN ('COMPRA', 'VENTA', 'AJUSTE_ENTRADA', 'AJUSTE_SALIDA', 'TRASLADO_ENTRADA', 'TRASLADO_SALIDA', 'ANULACION_VENTA')),
    cantidad_base NUMERIC(14,4) NOT NULL,
    stock_anterior NUMERIC(14,4) NOT NULL,
    stock_resultante NUMERIC(14,4) NOT NULL,
    costo_unitario NUMERIC(14,4) NOT NULL DEFAULT 0,
    referencia_tipo VARCHAR(30),
    referencia_id BIGINT,
    observacion TEXT,
    usuario_id BIGINT NOT NULL REFERENCES usuarios(id),
    creado_en TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_kardex_sucursal_producto_fecha
    ON inventario_movimientos (sucursal_id, producto_id, creado_en DESC);

-- E. Terceros
CREATE TABLE proveedores (
    id BIGSERIAL PRIMARY KEY,
    nit VARCHAR(25),
    nombre VARCHAR(150) NOT NULL,
    telefono VARCHAR(30),
    email VARCHAR(150),
    direccion TEXT,
    activo BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE clientes (
    id BIGSERIAL PRIMARY KEY,
    nit VARCHAR(25) NOT NULL DEFAULT 'CF',
    nombre VARCHAR(150) NOT NULL,
    telefono VARCHAR(30),
    email VARCHAR(150),
    direccion TEXT,
    lista_precio_id BIGINT REFERENCES listas_precios(id),
    activo BOOLEAN NOT NULL DEFAULT TRUE
);

-- F. Compras
CREATE TABLE compras (
    id BIGSERIAL PRIMARY KEY,
    sucursal_id BIGINT NOT NULL REFERENCES sucursales(id),
    proveedor_id BIGINT NOT NULL REFERENCES proveedores(id),
    usuario_id BIGINT NOT NULL REFERENCES usuarios(id),
    numero_documento VARCHAR(60),
    fecha_compra TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    total NUMERIC(12,2) NOT NULL DEFAULT 0,
    estado VARCHAR(20) NOT NULL DEFAULT 'COMPLETADA'
        CHECK (estado IN ('COMPLETADA', 'ANULADA')),
    observacion TEXT,
    creado_en TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE compra_detalles (
    id BIGSERIAL PRIMARY KEY,
    compra_id BIGINT NOT NULL REFERENCES compras(id) ON DELETE CASCADE,
    producto_id BIGINT NOT NULL REFERENCES productos(id),
    presentacion_id BIGINT NOT NULL REFERENCES producto_presentaciones(id),
    cantidad_presentacion NUMERIC(14,4) NOT NULL CHECK (cantidad_presentacion > 0),
    cantidad_base NUMERIC(14,4) NOT NULL CHECK (cantidad_base > 0),
    costo_unitario_presentacion NUMERIC(14,4) NOT NULL CHECK (costo_unitario_presentacion >= 0),
    subtotal NUMERIC(12,2) NOT NULL
);

-- G. Caja y Punto de Venta (POS)
CREATE TABLE cajas (
    id BIGSERIAL PRIMARY KEY,
    sucursal_id BIGINT NOT NULL REFERENCES sucursales(id),
    nombre VARCHAR(80) NOT NULL,
    activo BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE turnos_caja (
    id BIGSERIAL PRIMARY KEY,
    caja_id BIGINT NOT NULL REFERENCES cajas(id),
    usuario_id BIGINT NOT NULL REFERENCES usuarios(id),
    fecha_apertura TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    monto_apertura NUMERIC(12,2) NOT NULL DEFAULT 0,
    fecha_cierre TIMESTAMPTZ,
    monto_esperado NUMERIC(12,2),
    monto_contado NUMERIC(12,2),
    diferencia NUMERIC(12,2),
    estado VARCHAR(20) NOT NULL DEFAULT 'ABIERTA'
        CHECK (estado IN ('ABIERTA', 'CERRADA')),
    observacion_cierre TEXT
);

CREATE TABLE caja_movimientos (
    id BIGSERIAL PRIMARY KEY,
    turno_caja_id BIGINT NOT NULL REFERENCES turnos_caja(id),
    tipo VARCHAR(20) NOT NULL CHECK (tipo IN ('INGRESO', 'EGRESO')),
    monto NUMERIC(12,2) NOT NULL CHECK (monto > 0),
    concepto VARCHAR(200) NOT NULL,
    usuario_id BIGINT NOT NULL REFERENCES usuarios(id),
    creado_en TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE ventas (
    id BIGSERIAL PRIMARY KEY,
    numero_ticket VARCHAR(40) NOT NULL UNIQUE,
    sucursal_id BIGINT NOT NULL REFERENCES sucursales(id),
    turno_caja_id BIGINT NOT NULL REFERENCES turnos_caja(id),
    cliente_id BIGINT NOT NULL REFERENCES clientes(id),
    usuario_id BIGINT NOT NULL REFERENCES usuarios(id),
    subtotal_sin_impuesto NUMERIC(12,2) NOT NULL,
    impuesto_total NUMERIC(12,2) NOT NULL,
    descuento_total NUMERIC(12,2) NOT NULL DEFAULT 0,
    total NUMERIC(12,2) NOT NULL,
    estado VARCHAR(20) NOT NULL DEFAULT 'COMPLETADA'
        CHECK (estado IN ('COMPLETADA', 'ANULADA')),
    fel_uuid VARCHAR(100),
    fel_serie VARCHAR(40),
    fel_numero VARCHAR(40),
    fel_estado VARCHAR(20) NOT NULL DEFAULT 'NO_APLICA'
        CHECK (fel_estado IN ('NO_APLICA', 'PENDIENTE', 'CERTIFICADA', 'ANULADA')),
    creado_en TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_ventas_sucursal_fecha ON ventas (sucursal_id, creado_en DESC);

CREATE TABLE venta_detalles (
    id BIGSERIAL PRIMARY KEY,
    venta_id BIGINT NOT NULL REFERENCES ventas(id) ON DELETE CASCADE,
    producto_id BIGINT NOT NULL REFERENCES productos(id),
    presentacion_id BIGINT NOT NULL REFERENCES producto_presentaciones(id),
    cantidad_presentacion NUMERIC(14,4) NOT NULL CHECK (cantidad_presentacion > 0),
    cantidad_base NUMERIC(14,4) NOT NULL CHECK (cantidad_base > 0),
    precio_unitario_final NUMERIC(12,2) NOT NULL,
    descuento NUMERIC(12,2) NOT NULL DEFAULT 0,
    base_imponible NUMERIC(12,2) NOT NULL,
    impuesto NUMERIC(12,2) NOT NULL,
    subtotal_final NUMERIC(12,2) NOT NULL
);

CREATE TABLE venta_pagos (
    id BIGSERIAL PRIMARY KEY,
    venta_id BIGINT NOT NULL REFERENCES ventas(id) ON DELETE CASCADE,
    metodo VARCHAR(25) NOT NULL
        CHECK (metodo IN ('EFECTIVO', 'TARJETA', 'TRANSFERENCIA', 'OTRO')),
    monto NUMERIC(12,2) NOT NULL CHECK (monto > 0),
    referencia VARCHAR(100),
    recibido NUMERIC(12,2),
    cambio NUMERIC(12,2)
);
