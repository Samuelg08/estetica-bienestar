USE bienestar_en_casa;

SET @reset_nonce_existe := (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND LOWER(TABLE_NAME) = 'usuarios'
      AND COLUMN_NAME = 'reset_nonce'
);
SET @reset_nonce_ddl := IF(
    @reset_nonce_existe = 0,
    'ALTER TABLE usuarios ADD COLUMN reset_nonce VARCHAR(36) NULL AFTER version_sesion',
    'SELECT 1'
);
PREPARE reset_nonce_stmt FROM @reset_nonce_ddl;
EXECUTE reset_nonce_stmt;
DEALLOCATE PREPARE reset_nonce_stmt;
