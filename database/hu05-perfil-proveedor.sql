USE bienestar_en_casa;

CREATE TABLE IF NOT EXISTS perfiles_proveedor (
    proveedor_id VARCHAR(36) NOT NULL PRIMARY KEY,
    descripcion_profesional VARCHAR(1000) NULL,
    especialidades VARCHAR(500) NULL,
    CONSTRAINT fk_perfiles_proveedor FOREIGN KEY (proveedor_id)
        REFERENCES proveedores (USUARIO_id) ON DELETE CASCADE ON UPDATE CASCADE
);

CREATE TABLE IF NOT EXISTS zonas_atencion (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    nombre VARCHAR(120) NOT NULL,
    CONSTRAINT uq_zonas_atencion_nombre UNIQUE (nombre)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS proveedor_zonas_atencion (
    proveedor_id VARCHAR(36) NOT NULL,
    zona_id VARCHAR(36) NOT NULL,
    PRIMARY KEY (proveedor_id, zona_id),
    INDEX idx_proveedor_zonas_zona (zona_id),
    CONSTRAINT fk_proveedor_zonas_perfil FOREIGN KEY (proveedor_id)
        REFERENCES perfiles_proveedor (proveedor_id) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_proveedor_zonas_catalogo FOREIGN KEY (zona_id)
        REFERENCES zonas_atencion (id) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB;
