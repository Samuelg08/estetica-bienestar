USE bienestar_en_casa;

ALTER TABLE multimedia
    ADD CONSTRAINT chk_multimedia_url_length CHECK (CHAR_LENGTH(url) <= 500);

SET @old_sql_safe_updates = @@SQL_SAFE_UPDATES;
SET SQL_SAFE_UPDATES = 0;

DELETE duplicado
FROM insumos duplicado
JOIN insumos conservado
    ON duplicado.SERVICIO_id = conservado.SERVICIO_id
    AND LOWER(duplicado.nombre) = LOWER(conservado.nombre)
    AND duplicado.id > conservado.id
WHERE duplicado.id IS NOT NULL;

DELETE duplicado
FROM multimedia duplicado
JOIN multimedia conservado
    ON duplicado.SERVICIO_id = conservado.SERVICIO_id
    AND BINARY duplicado.url = BINARY conservado.url
    AND duplicado.id > conservado.id
WHERE duplicado.id IS NOT NULL;

SET SQL_SAFE_UPDATES = @old_sql_safe_updates;

ALTER TABLE insumos
    ADD CONSTRAINT uk_insumos_servicio_nombre UNIQUE (SERVICIO_id, nombre);

ALTER TABLE multimedia
    MODIFY url VARCHAR(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL,
    ADD CONSTRAINT uk_multimedia_servicio_url UNIQUE (SERVICIO_id, url);
