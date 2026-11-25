USE bienestar_en_casa;

SET @descripcion_perfil_existe := (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND LOWER(TABLE_NAME) = 'proveedores'
      AND COLUMN_NAME = 'descripcion_perfil'
);

SET @crear_perfiles_ddl := IF(
    @descripcion_perfil_existe > 0,
    'INSERT INTO perfiles_proveedor (proveedor_id, descripcion_profesional) SELECT p.usuario_id, TRIM(p.descripcion_perfil) FROM proveedores p WHERE TRIM(COALESCE(p.descripcion_perfil, '''')) <> '''' AND NOT EXISTS (SELECT 1 FROM perfiles_proveedor perfil WHERE perfil.proveedor_id = p.usuario_id)',
    'SELECT 1'
);
PREPARE crear_perfiles_stmt FROM @crear_perfiles_ddl;
EXECUTE crear_perfiles_stmt;
DEALLOCATE PREPARE crear_perfiles_stmt;

SET @completar_descripcion_ddl := IF(
    @descripcion_perfil_existe > 0,
    'UPDATE perfiles_proveedor perfil JOIN proveedores p ON p.usuario_id = perfil.proveedor_id SET perfil.descripcion_profesional = TRIM(p.descripcion_perfil) WHERE TRIM(COALESCE(perfil.descripcion_profesional, '''')) = '''' AND TRIM(COALESCE(p.descripcion_perfil, '''')) <> ''''',
    'SELECT 1'
);
PREPARE completar_descripcion_stmt FROM @completar_descripcion_ddl;
EXECUTE completar_descripcion_stmt;
DEALLOCATE PREPARE completar_descripcion_stmt;

SET @eliminar_descripcion_ddl := IF(
    @descripcion_perfil_existe > 0,
    'ALTER TABLE proveedores DROP COLUMN descripcion_perfil',
    'SELECT 1'
);
PREPARE eliminar_descripcion_stmt FROM @eliminar_descripcion_ddl;
EXECUTE eliminar_descripcion_stmt;
DEALLOCATE PREPARE eliminar_descripcion_stmt;

SET @zona_atencion_existe := (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND LOWER(TABLE_NAME) = 'proveedores'
      AND COLUMN_NAME = 'zona_atencion'
);
SET @eliminar_zona_ddl := IF(
    @zona_atencion_existe > 0,
    'ALTER TABLE proveedores DROP COLUMN zona_atencion',
    'SELECT 1'
);
PREPARE eliminar_zona_stmt FROM @eliminar_zona_ddl;
EXECUTE eliminar_zona_stmt;
DEALLOCATE PREPARE eliminar_zona_stmt;

SET @direccion_principal_existe := (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND LOWER(TABLE_NAME) = 'clientes'
      AND COLUMN_NAME = 'direccion_principal'
);
SET @completar_direccion_ddl := IF(
    @direccion_principal_existe > 0,
    'UPDATE clientes SET direccion_atencion = LEFT(TRIM(direccion_principal), 100) WHERE TRIM(COALESCE(direccion_atencion, '''')) = '''' AND TRIM(COALESCE(direccion_principal, '''')) <> ''''',
    'SELECT 1'
);
PREPARE completar_direccion_stmt FROM @completar_direccion_ddl;
EXECUTE completar_direccion_stmt;
DEALLOCATE PREPARE completar_direccion_stmt;

SET @eliminar_direccion_ddl := IF(
    @direccion_principal_existe > 0,
    'ALTER TABLE clientes DROP COLUMN direccion_principal',
    'SELECT 1'
);
PREPARE eliminar_direccion_stmt FROM @eliminar_direccion_ddl;
EXECUTE eliminar_direccion_stmt;
DEALLOCATE PREPARE eliminar_direccion_stmt;
