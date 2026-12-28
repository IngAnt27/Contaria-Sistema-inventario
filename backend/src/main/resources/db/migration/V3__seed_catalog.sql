-- ============================================================================
-- V3: Datos semilla del catálogo base (SPEC-05)
-- ============================================================================

INSERT INTO categorias (nombre, activo)
VALUES ('General', TRUE);

INSERT INTO unidades_medida (nombre, abreviatura, permite_decimales, activo) VALUES
    ('Unidad',    'und', FALSE, TRUE),
    ('Libra',     'lb',  TRUE,  TRUE),
    ('Kilogramo', 'kg',  TRUE,  TRUE),
    ('Metro',     'm',   TRUE,  TRUE),
    ('Litro',     'lt',  TRUE,  TRUE),
    ('Caja',      'cja', FALSE, TRUE),
    ('Paquete',   'pqt', FALSE, TRUE);

INSERT INTO listas_precios (nombre, es_default, activo) VALUES
    ('Público',   TRUE,  TRUE),
    ('Mayorista', FALSE, TRUE);
