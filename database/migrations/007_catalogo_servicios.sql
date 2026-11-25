USE bienestar_en_casa;

SET @old_sql_safe_updates = @@SQL_SAFE_UPDATES;
SET SQL_SAFE_UPDATES = 0;

UPDATE servicios SET estado = 'ACTIVO' WHERE UPPER(estado) = 'A';
UPDATE servicios SET estado = 'INACTIVO' WHERE UPPER(estado) = 'I';

ALTER TABLE servicios MODIFY nombre VARCHAR(80) NOT NULL;
ALTER TABLE solicitudes_servicio MODIFY servicio_nombre VARCHAR(80) NOT NULL;

UPDATE servicios duplicado
JOIN servicios conservado
    ON duplicado.proveedores_usuario_id = conservado.proveedores_usuario_id
    AND LOWER(TRIM(duplicado.nombre)) = LOWER(TRIM(conservado.nombre))
    AND duplicado.id > conservado.id
SET duplicado.nombre = CONCAT(LEFT(TRIM(duplicado.nombre), 72), ' (', LEFT(duplicado.id, 5), ')');

SET SQL_SAFE_UPDATES = @old_sql_safe_updates;

SET @unico_existe := (
    SELECT COUNT(*) FROM information_schema.TABLE_CONSTRAINTS
    WHERE CONSTRAINT_SCHEMA = DATABASE()
      AND TABLE_NAME = 'servicios'
      AND CONSTRAINT_NAME = 'uk_servicios_proveedor_nombre'
);
SET @unico_ddl := IF(
    @unico_existe = 0,
    'ALTER TABLE servicios ADD CONSTRAINT uk_servicios_proveedor_nombre UNIQUE (proveedores_usuario_id, nombre)',
    'SELECT 1'
);
PREPARE unico_stmt FROM @unico_ddl;
EXECUTE unico_stmt;
DEALLOCATE PREPARE unico_stmt;

SET @estado_check_existe := (
    SELECT COUNT(*) FROM information_schema.TABLE_CONSTRAINTS
    WHERE CONSTRAINT_SCHEMA = DATABASE()
      AND TABLE_NAME = 'servicios'
      AND CONSTRAINT_NAME = 'chk_servicio_estado'
);
SET @estado_check_ddl := IF(
    @estado_check_existe = 0,
    'ALTER TABLE servicios ADD CONSTRAINT chk_servicio_estado CHECK (estado IN (''ACTIVO'', ''INACTIVO''))',
    'SELECT 1'
);
PREPARE estado_check_stmt FROM @estado_check_ddl;
EXECUTE estado_check_stmt;
DEALLOCATE PREPARE estado_check_stmt;
