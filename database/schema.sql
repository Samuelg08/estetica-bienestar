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

CREATE TABLE IF NOT EXISTS PERFILES_PROVEEDOR (
  proveedor_id VARCHAR(36) NOT NULL,
  descripcion_profesional VARCHAR(1000) NULL,
  especialidades VARCHAR(500) NULL,
  CONSTRAINT pk_perfiles_proveedor PRIMARY KEY (proveedor_id),
  CONSTRAINT fk_perfiles_proveedor FOREIGN KEY (proveedor_id)
    REFERENCES PROVEEDORES (USUARIO_id)
    ON DELETE CASCADE
    ON UPDATE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS ZONAS_ATENCION (
  id VARCHAR(36) NOT NULL,
  nombre VARCHAR(120) NOT NULL,
  CONSTRAINT pk_zonas_atencion PRIMARY KEY (id),
  CONSTRAINT uq_zonas_atencion_nombre UNIQUE (nombre)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS PROVEEDOR_ZONAS_ATENCION (
  proveedor_id VARCHAR(36) NOT NULL,
  zona_id VARCHAR(36) NOT NULL,
  CONSTRAINT pk_proveedor_zonas_atencion PRIMARY KEY (proveedor_id, zona_id),
  INDEX idx_proveedor_zonas_zona (zona_id),
  CONSTRAINT fk_proveedor_zonas_perfil FOREIGN KEY (proveedor_id)
    REFERENCES PERFILES_PROVEEDOR (proveedor_id)
    ON DELETE CASCADE
    ON UPDATE CASCADE,
  CONSTRAINT fk_proveedor_zonas_catalogo FOREIGN KEY (zona_id)
    REFERENCES ZONAS_ATENCION (id)
    ON DELETE RESTRICT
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
