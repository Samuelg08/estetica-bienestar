CREATE DATABASE IF NOT EXISTS bienestar_en_casa
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE bienestar_en_casa;

CREATE TABLE IF NOT EXISTS USUARIOS (
                                        id VARCHAR(36) NOT NULL,
                                        email VARCHAR(100) NOT NULL,
                                        password_hash VARCHAR(255) NOT NULL,
                                        rol ENUM('CLIENTE', 'PROVEEDOR') NOT NULL,
                                        version_sesion BIGINT NOT NULL DEFAULT 0,
                                        fecha_creacion DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                        CONSTRAINT pk_usuarios PRIMARY KEY (id),
                                        CONSTRAINT uq_usuarios_email UNIQUE (email)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS PROVEEDORES (
                                           USUARIO_id VARCHAR(36) NOT NULL,
                                           nombre_completo VARCHAR(100) NOT NULL,
                                           titulo_profesional VARCHAR(120) NOT NULL,
                                           anios_experiencia INT NOT NULL,
                                           telefono VARCHAR(20) NOT NULL,
                                           CONSTRAINT pk_proveedores PRIMARY KEY (USUARIO_id),
                                           CONSTRAINT fk_proveedores_usuarios FOREIGN KEY (USUARIO_id)
                                               REFERENCES USUARIOS (id)
                                               ON DELETE CASCADE
                                               ON UPDATE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS SERVICIOS (
                                         id VARCHAR(36) NOT NULL,
                                         nombre VARCHAR(30) NOT NULL,
                                         categoria VARCHAR(50) NOT NULL,
                                         descripcion VARCHAR(200) NULL,
                                         duracion_minutos INT NOT NULL,
                                         precio DECIMAL(10,2) NOT NULL,
                                         estado VARCHAR(20) NOT NULL DEFAULT 'ACTIVO',
                                         PROVEEDORES_USUARIO_id VARCHAR(36) NOT NULL,
                                         CONSTRAINT pk_servicios PRIMARY KEY (id),
                                         CONSTRAINT fk_servicios_proveedores FOREIGN KEY (PROVEEDORES_USUARIO_id)
                                             REFERENCES PROVEEDORES (USUARIO_id)
                                             ON DELETE RESTRICT
                                             ON UPDATE CASCADE,
                                         CONSTRAINT chk_servicio_duracion CHECK (duracion_minutos > 0),
                                         CONSTRAINT chk_servicio_precio CHECK (precio > 0.00)
) ENGINE=InnoDB;


CREATE TABLE IF NOT EXISTS disponibilidad (
    id CHAR(36) NOT NULL,
    dia_semana ENUM('L','M','W','J','V','S','D') NULL,
    hora_inicio TIME NULL,
    hora_fin TIME NULL,
    fecha_inicio DATE NULL,
    fecha_fin DATE NULL,
    tipo ENUM('D','N') NOT NULL,
    PROVEEDORES_USUARIO_id CHAR(36) NOT NULL,
    CONSTRAINT pk_disponibilidad PRIMARY KEY (id),
    CONSTRAINT fk_disponibilidad_proveedores FOREIGN KEY (PROVEEDORES_USUARIO_id)
        REFERENCES PROVEEDORES (USUARIO_id)
        ON DELETE CASCADE
        ON UPDATE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS SOLICITUDES_SERVICIO (
    id VARCHAR(36) NOT NULL,
    cliente_id VARCHAR(36) NOT NULL,
    proveedor_id VARCHAR(36) NOT NULL,
    servicio_id VARCHAR(36) NOT NULL,
    servicio_nombre VARCHAR(30) NOT NULL,
    servicio_precio DECIMAL(10,2) NOT NULL,
    servicio_duracion_minutos INT NOT NULL,
    fecha_hora_inicio DATETIME NOT NULL,
    fecha_hora_fin DATETIME NOT NULL,
    direccion_atencion VARCHAR(100) NOT NULL,
    barrio VARCHAR(50) NOT NULL,
    informacion_complementaria VARCHAR(255) NULL,
    observaciones VARCHAR(255) NULL,
    estado VARCHAR(20) NOT NULL DEFAULT 'Pendiente',
    motivo_cierre VARCHAR(255) NULL,
    motivo_rechazo VARCHAR(255) NULL,
    motivo_cancelacion VARCHAR(255) NULL,
    fecha_respuesta DATETIME NULL,
    fecha_contrapropuesta_inicio DATETIME NULL,
    fecha_contrapropuesta_fin DATETIME NULL,
    nota_contrapropuesta VARCHAR(255) NULL,
    cancelado_por VARCHAR(20) NULL,
    fecha_cancelacion DATETIME NULL,
    fecha_completada DATETIME NULL,
    fecha_creacion DATETIME NOT NULL,
    fecha_ultima_actualizacion DATETIME NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT pk_solicitudes_servicio PRIMARY KEY (id),
    CONSTRAINT fk_solicitudes_cliente FOREIGN KEY (cliente_id)
        REFERENCES USUARIOS (id)
        ON DELETE RESTRICT
        ON UPDATE CASCADE,
    CONSTRAINT fk_solicitudes_proveedor FOREIGN KEY (proveedor_id)
        REFERENCES PROVEEDORES (USUARIO_id)
        ON DELETE RESTRICT
        ON UPDATE CASCADE,
    CONSTRAINT fk_solicitudes_servicio FOREIGN KEY (servicio_id)
        REFERENCES SERVICIOS (id)
        ON DELETE RESTRICT
        ON UPDATE CASCADE
) ENGINE=InnoDB;

SET @motivo_cierre_existe := (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND LOWER(TABLE_NAME) = 'solicitudes_servicio'
      AND COLUMN_NAME = 'motivo_cierre'
);
SET @motivo_cierre_ddl := IF(
    @motivo_cierre_existe = 0,
    'ALTER TABLE SOLICITUDES_SERVICIO ADD COLUMN motivo_cierre VARCHAR(255) NULL AFTER estado',
    'SELECT 1'
);
PREPARE motivo_cierre_stmt FROM @motivo_cierre_ddl;
EXECUTE motivo_cierre_stmt;
DEALLOCATE PREPARE motivo_cierre_stmt;

-- HU-08: insumos y contenido multimedia asociado a cada servicio.
CREATE TABLE IF NOT EXISTS insumos (
    id VARCHAR(36) NOT NULL,
    nombre VARCHAR(30) NOT NULL,
    SERVICIO_id VARCHAR(36) NOT NULL,
    CONSTRAINT pk_insumos PRIMARY KEY (id),
    CONSTRAINT uk_insumos_servicio_nombre UNIQUE (SERVICIO_id, nombre),
    KEY idx_insumos_servicio (SERVICIO_id),
    CONSTRAINT fk_insumos_servicios FOREIGN KEY (SERVICIO_id)
        REFERENCES SERVICIOS (id)
        ON DELETE CASCADE
        ON UPDATE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS multimedia (
    id VARCHAR(36) NOT NULL,
    url VARCHAR(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL,
    tipo ENUM('F', 'V') NOT NULL,
    nombre VARCHAR(50) NOT NULL,
    SERVICIO_id VARCHAR(36) NOT NULL,
    CONSTRAINT pk_multimedia PRIMARY KEY (id),
    CONSTRAINT chk_multimedia_url_length CHECK (CHAR_LENGTH(url) <= 500),
    CONSTRAINT uk_multimedia_servicio_url UNIQUE (SERVICIO_id, url),
    KEY idx_multimedia_servicio (SERVICIO_id),
    CONSTRAINT fk_multimedia_servicios FOREIGN KEY (SERVICIO_id)
        REFERENCES SERVICIOS (id)
        ON DELETE CASCADE
        ON UPDATE CASCADE
) ENGINE=InnoDB;
