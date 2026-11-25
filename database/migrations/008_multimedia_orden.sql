USE bienestar_en_casa;

SET @orden_existe := (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND LOWER(TABLE_NAME) = 'multimedia'
      AND COLUMN_NAME = 'orden'
);
SET @orden_ddl := IF(
    @orden_existe = 0,
    'ALTER TABLE multimedia ADD COLUMN orden INT NOT NULL DEFAULT 0',
    'SELECT 1'
);
PREPARE orden_stmt FROM @orden_ddl;
EXECUTE orden_stmt;
DEALLOCATE PREPARE orden_stmt;

SET @old_sql_safe_updates = @@SQL_SAFE_UPDATES;
SET SQL_SAFE_UPDATES = 0;

UPDATE multimedia destino
JOIN (
    SELECT id, ROW_NUMBER() OVER (PARTITION BY servicio_id ORDER BY nombre, id) - 1 AS posicion
    FROM multimedia
) numerado ON numerado.id = destino.id
SET destino.orden = numerado.posicion
WHERE destino.orden = 0;

SET SQL_SAFE_UPDATES = @old_sql_safe_updates;
