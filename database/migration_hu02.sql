USE bienestar_en_casa;

SET @version_sesion_existe := (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND LOWER(TABLE_NAME) = 'usuarios'
      AND COLUMN_NAME = 'version_sesion'
);
SET @version_sesion_ddl := IF(
    @version_sesion_existe = 0,
    'ALTER TABLE usuarios ADD COLUMN version_sesion BIGINT NOT NULL DEFAULT 0',
    'SELECT 1'
);
PREPARE version_sesion_stmt FROM @version_sesion_ddl;
EXECUTE version_sesion_stmt;
DEALLOCATE PREPARE version_sesion_stmt;
