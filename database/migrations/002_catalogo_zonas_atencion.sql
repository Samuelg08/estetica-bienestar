USE bienestar_en_casa;

CREATE TABLE IF NOT EXISTS zonas_atencion (
    id VARCHAR(36) NOT NULL,
    nombre VARCHAR(120) NOT NULL,
    CONSTRAINT pk_zonas_atencion PRIMARY KEY (id),
    CONSTRAINT uq_zonas_atencion_nombre UNIQUE (nombre)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS proveedor_zonas_atencion (
    proveedor_id VARCHAR(36) NOT NULL,
    zona_id VARCHAR(36) NOT NULL,
    CONSTRAINT pk_proveedor_zonas_atencion PRIMARY KEY (proveedor_id, zona_id),
    INDEX idx_proveedor_zonas_zona (zona_id),
    CONSTRAINT fk_proveedor_zonas_perfil FOREIGN KEY (proveedor_id)
        REFERENCES perfiles_proveedor (proveedor_id)
        ON DELETE CASCADE
        ON UPDATE CASCADE,
    CONSTRAINT fk_proveedor_zonas_catalogo FOREIGN KEY (zona_id)
        REFERENCES zonas_atencion (id)
        ON DELETE RESTRICT
        ON UPDATE CASCADE
) ENGINE=InnoDB;

SET @legacy_zonas_existe := (
    SELECT COUNT(*) FROM information_schema.TABLES
    WHERE TABLE_SCHEMA = DATABASE()
      AND LOWER(TABLE_NAME) = 'zonas_atencion_proveedor'
);
SET @legacy_zonas_tabla := (
    SELECT MIN(TABLE_NAME) FROM information_schema.TABLES
    WHERE TABLE_SCHEMA = DATABASE()
      AND LOWER(TABLE_NAME) = 'zonas_atencion_proveedor'
);

SET @legacy_catalogo_ddl := IF(
    @legacy_zonas_existe > 0,
    CONCAT('INSERT IGNORE INTO zonas_atencion (id, nombre) SELECT UUID(), TRIM(zona) FROM `', @legacy_zonas_tabla, '` WHERE TRIM(zona) <> ''''  GROUP BY TRIM(zona)'),
    'SELECT 1'
);
PREPARE legacy_catalogo_stmt FROM @legacy_catalogo_ddl;
EXECUTE legacy_catalogo_stmt;
DEALLOCATE PREPARE legacy_catalogo_stmt;

SET @legacy_relacion_ddl := IF(
    @legacy_zonas_existe > 0,
    CONCAT('INSERT IGNORE INTO proveedor_zonas_atencion (proveedor_id, zona_id) SELECT DISTINCT legacy.proveedor_id, catalogo.id FROM `', @legacy_zonas_tabla, '` legacy JOIN zonas_atencion catalogo ON catalogo.nombre = TRIM(legacy.zona) JOIN perfiles_proveedor perfil ON perfil.proveedor_id = legacy.proveedor_id'),
    'SELECT 1'
);
PREPARE legacy_relacion_stmt FROM @legacy_relacion_ddl;
EXECUTE legacy_relacion_stmt;
DEALLOCATE PREPARE legacy_relacion_stmt;
