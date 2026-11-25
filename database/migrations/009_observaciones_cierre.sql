USE bienestar_en_casa;

SET @observaciones_cierre_existe := (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND LOWER(TABLE_NAME) = 'solicitudes_servicio'
      AND COLUMN_NAME = 'observaciones_cierre'
);
SET @observaciones_cierre_ddl := IF(
    @observaciones_cierre_existe = 0,
    'ALTER TABLE solicitudes_servicio ADD COLUMN observaciones_cierre VARCHAR(255) NULL AFTER cancelado_por',
    'SELECT 1'
);
PREPARE observaciones_cierre_stmt FROM @observaciones_cierre_ddl;
EXECUTE observaciones_cierre_stmt;
DEALLOCATE PREPARE observaciones_cierre_stmt;
