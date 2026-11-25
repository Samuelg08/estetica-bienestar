USE bienestar_en_casa;

SET @old_sql_safe_updates = @@SQL_SAFE_UPDATES;
SET SQL_SAFE_UPDATES = 0;

DELETE FROM multimedia
WHERE CHAR_LENGTH(url) > 500;

DELETE duplicado
FROM insumos duplicado
JOIN insumos conservado
    ON duplicado.servicio_id = conservado.servicio_id
    AND LOWER(duplicado.nombre) = LOWER(conservado.nombre)
    AND duplicado.id > conservado.id
WHERE duplicado.id IS NOT NULL;

DELETE duplicado
FROM multimedia duplicado
JOIN multimedia conservado
    ON duplicado.servicio_id = conservado.servicio_id
    AND CAST(duplicado.url AS BINARY) = CAST(conservado.url AS BINARY)
    AND duplicado.id > conservado.id
WHERE duplicado.id IS NOT NULL;

SET SQL_SAFE_UPDATES = @old_sql_safe_updates;

SET @constraint_count = (
    SELECT COUNT(*)
    FROM information_schema.TABLE_CONSTRAINTS
    WHERE CONSTRAINT_SCHEMA = DATABASE()
        AND TABLE_NAME = 'multimedia'
        AND CONSTRAINT_NAME = 'chk_multimedia_url_length'
);
SET @migration_statement = IF(
    @constraint_count = 0,
    'ALTER TABLE multimedia ADD CONSTRAINT chk_multimedia_url_length CHECK (CHAR_LENGTH(url) <= 500)',
    'SELECT 1'
);
PREPARE aura_migration_stmt FROM @migration_statement;
EXECUTE aura_migration_stmt;
DEALLOCATE PREPARE aura_migration_stmt;

SET @constraint_count = (
    SELECT COUNT(*)
    FROM information_schema.TABLE_CONSTRAINTS
    WHERE CONSTRAINT_SCHEMA = DATABASE()
        AND TABLE_NAME = 'insumos'
        AND CONSTRAINT_NAME = 'uk_insumos_servicio_nombre'
);
SET @migration_statement = IF(
    @constraint_count = 0,
    'ALTER TABLE insumos ADD CONSTRAINT uk_insumos_servicio_nombre UNIQUE (servicio_id, nombre)',
    'SELECT 1'
);
PREPARE aura_migration_stmt FROM @migration_statement;
EXECUTE aura_migration_stmt;
DEALLOCATE PREPARE aura_migration_stmt;

ALTER TABLE multimedia
    MODIFY url VARCHAR(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL;

SET @constraint_count = (
    SELECT COUNT(*)
    FROM information_schema.TABLE_CONSTRAINTS
    WHERE CONSTRAINT_SCHEMA = DATABASE()
        AND TABLE_NAME = 'multimedia'
        AND CONSTRAINT_NAME = 'uk_multimedia_servicio_url'
);
SET @migration_statement = IF(
    @constraint_count = 0,
    'ALTER TABLE multimedia ADD CONSTRAINT uk_multimedia_servicio_url UNIQUE (servicio_id, url)',
    'SELECT 1'
);
PREPARE aura_migration_stmt FROM @migration_statement;
EXECUTE aura_migration_stmt;
DEALLOCATE PREPARE aura_migration_stmt;
