-- Migración HU-05 (solo para BD existentes; schema.sql ya incluye estas tablas)
USE bienestar_en_casa;

CREATE TABLE IF NOT EXISTS perfiles_proveedor (
    proveedor_id VARCHAR(36) NOT NULL PRIMARY KEY,
    descripcion_profesional VARCHAR(1000) NULL,
    experiencia_anios INT NULL,
    especialidades VARCHAR(500) NULL,
    CONSTRAINT fk_perfiles_proveedor FOREIGN KEY (proveedor_id)
        REFERENCES proveedores (USUARIO_id) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT chk_perfil_experiencia CHECK (experiencia_anios IS NULL OR experiencia_anios BETWEEN 0 AND 80)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS zonas_atencion_proveedor (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    proveedor_id VARCHAR(36) NOT NULL,
    zona VARCHAR(120) NOT NULL,
    INDEX idx_zonas_proveedor (proveedor_id),
    CONSTRAINT fk_zonas_perfil FOREIGN KEY (proveedor_id)
        REFERENCES perfiles_proveedor (proveedor_id) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB;
