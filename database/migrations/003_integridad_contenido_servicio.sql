DELETE duplicado
FROM insumos duplicado
JOIN insumos conservado
    ON duplicado.SERVICIO_id = conservado.SERVICIO_id
    AND LOWER(duplicado.nombre) = LOWER(conservado.nombre)
    AND duplicado.id > conservado.id;

DELETE duplicado
FROM multimedia duplicado
JOIN multimedia conservado
    ON duplicado.SERVICIO_id = conservado.SERVICIO_id
    AND duplicado.url = conservado.url
    AND duplicado.id > conservado.id;

ALTER TABLE insumos
    ADD CONSTRAINT uk_insumos_servicio_nombre UNIQUE (SERVICIO_id, nombre);

ALTER TABLE multimedia
    MODIFY url VARCHAR(500) NOT NULL,
    ADD CONSTRAINT uk_multimedia_servicio_url UNIQUE (SERVICIO_id, url);
