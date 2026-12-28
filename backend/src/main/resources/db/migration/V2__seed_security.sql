-- ============================================================================
-- V2: Datos semilla de configuración, sucursal inicial y roles (SPEC-04)
-- ============================================================================

INSERT INTO configuracion_negocio (
    nombre_comercial, razon_social, nit, direccion,
    moneda_codigo, moneda_simbolo, regimen_tributario, porcentaje_iva, formato_ticket, pie_ticket
) VALUES (
    'Contaria Demo', 'Contaria S.A.', 'CF', 'Guatemala',
    'GTQ', 'Q', 'GENERAL_12', 12.00, 'TERMICA_80MM', '¡Gracias por su compra!'
);

INSERT INTO sucursales (codigo, nombre, direccion, es_bodega, activo)
VALUES ('SUC-01', 'Casa Matriz', 'Guatemala', FALSE, TRUE);

INSERT INTO roles (nombre, permisos) VALUES
    ('ADMIN',      '["*"]'::jsonb),
    ('SUPERVISOR', '["CATALOG_WRITE","INVENTORY_WRITE","PURCHASES_WRITE","CASH_MANAGE","SALES_VOID","REPORTS_READ"]'::jsonb),
    ('CAJERO',     '["CASH_SHIFT","POS_SALE","CATALOG_READ","CLIENTS_READ"]'::jsonb),
    ('BODEGUERO',  '["PURCHASES_WRITE","INVENTORY_WRITE","KARDEX_READ","CATALOG_READ"]'::jsonb);
