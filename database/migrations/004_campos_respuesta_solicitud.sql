SET @fecha_respuesta_existe := (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND LOWER(TABLE_NAME) = 'solicitudes_servicio'
      AND COLUMN_NAME = 'fecha_respuesta'
);
SET @fecha_respuesta_ddl := IF(
    @fecha_respuesta_existe = 0,
    'ALTER TABLE SOLICITUDES_SERVICIO ADD COLUMN fecha_respuesta DATETIME NULL AFTER motivo_cancelacion',
    'SELECT 1'
);
PREPARE sentencia_fecha_respuesta FROM @fecha_respuesta_ddl;
EXECUTE sentencia_fecha_respuesta;
DEALLOCATE PREPARE sentencia_fecha_respuesta;

SET @fecha_contrapropuesta_inicio_existe := (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND LOWER(TABLE_NAME) = 'solicitudes_servicio'
      AND COLUMN_NAME = 'fecha_contrapropuesta_inicio'
);
SET @fecha_contrapropuesta_inicio_ddl := IF(
    @fecha_contrapropuesta_inicio_existe = 0,
    'ALTER TABLE SOLICITUDES_SERVICIO ADD COLUMN fecha_contrapropuesta_inicio DATETIME NULL AFTER fecha_respuesta',
    'SELECT 1'
);
PREPARE sentencia_fecha_contrapropuesta_inicio FROM @fecha_contrapropuesta_inicio_ddl;
EXECUTE sentencia_fecha_contrapropuesta_inicio;
DEALLOCATE PREPARE sentencia_fecha_contrapropuesta_inicio;

SET @fecha_contrapropuesta_fin_existe := (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND LOWER(TABLE_NAME) = 'solicitudes_servicio'
      AND COLUMN_NAME = 'fecha_contrapropuesta_fin'
);
SET @fecha_contrapropuesta_fin_ddl := IF(
    @fecha_contrapropuesta_fin_existe = 0,
    'ALTER TABLE SOLICITUDES_SERVICIO ADD COLUMN fecha_contrapropuesta_fin DATETIME NULL AFTER fecha_contrapropuesta_inicio',
    'SELECT 1'
);
PREPARE sentencia_fecha_contrapropuesta_fin FROM @fecha_contrapropuesta_fin_ddl;
EXECUTE sentencia_fecha_contrapropuesta_fin;
DEALLOCATE PREPARE sentencia_fecha_contrapropuesta_fin;

SET @nota_contrapropuesta_existe := (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND LOWER(TABLE_NAME) = 'solicitudes_servicio'
      AND COLUMN_NAME = 'nota_contrapropuesta'
);
SET @nota_contrapropuesta_ddl := IF(
    @nota_contrapropuesta_existe = 0,
    'ALTER TABLE SOLICITUDES_SERVICIO ADD COLUMN nota_contrapropuesta VARCHAR(255) NULL AFTER fecha_contrapropuesta_fin',
    'SELECT 1'
);
PREPARE sentencia_nota_contrapropuesta FROM @nota_contrapropuesta_ddl;
EXECUTE sentencia_nota_contrapropuesta;
DEALLOCATE PREPARE sentencia_nota_contrapropuesta;

SET @cancelado_por_existe := (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND LOWER(TABLE_NAME) = 'solicitudes_servicio'
      AND COLUMN_NAME = 'cancelado_por'
);
SET @cancelado_por_ddl := IF(
    @cancelado_por_existe = 0,
    'ALTER TABLE SOLICITUDES_SERVICIO ADD COLUMN cancelado_por VARCHAR(20) NULL AFTER nota_contrapropuesta',
    'SELECT 1'
);
PREPARE sentencia_cancelado_por FROM @cancelado_por_ddl;
EXECUTE sentencia_cancelado_por;
DEALLOCATE PREPARE sentencia_cancelado_por;

SET @fecha_cancelacion_existe := (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND LOWER(TABLE_NAME) = 'solicitudes_servicio'
      AND COLUMN_NAME = 'fecha_cancelacion'
);
SET @fecha_cancelacion_ddl := IF(
    @fecha_cancelacion_existe = 0,
    'ALTER TABLE SOLICITUDES_SERVICIO ADD COLUMN fecha_cancelacion DATETIME NULL AFTER cancelado_por',
    'SELECT 1'
);
PREPARE sentencia_fecha_cancelacion FROM @fecha_cancelacion_ddl;
EXECUTE sentencia_fecha_cancelacion;
DEALLOCATE PREPARE sentencia_fecha_cancelacion;

SET @fecha_completada_existe := (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND LOWER(TABLE_NAME) = 'solicitudes_servicio'
      AND COLUMN_NAME = 'fecha_completada'
);
SET @fecha_completada_ddl := IF(
    @fecha_completada_existe = 0,
    'ALTER TABLE SOLICITUDES_SERVICIO ADD COLUMN fecha_completada DATETIME NULL AFTER fecha_cancelacion',
    'SELECT 1'
);
PREPARE sentencia_fecha_completada FROM @fecha_completada_ddl;
EXECUTE sentencia_fecha_completada;
DEALLOCATE PREPARE sentencia_fecha_completada;

SET @version_existe := (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND LOWER(TABLE_NAME) = 'solicitudes_servicio'
      AND COLUMN_NAME = 'version'
);
SET @version_ddl := IF(
    @version_existe = 0,
    'ALTER TABLE SOLICITUDES_SERVICIO ADD COLUMN version BIGINT NOT NULL DEFAULT 0 AFTER fecha_ultima_actualizacion',
    'SELECT 1'
);
PREPARE sentencia_version FROM @version_ddl;
EXECUTE sentencia_version;
DEALLOCATE PREPARE sentencia_version;

UPDATE SOLICITUDES_SERVICIO
SET version = 0
WHERE version IS NULL;

ALTER TABLE SOLICITUDES_SERVICIO
    MODIFY COLUMN version BIGINT NOT NULL DEFAULT 0;

UPDATE SOLICITUDES_SERVICIO
SET estado = 'Sugerida'
WHERE estado = 'Contrapropuesta';
