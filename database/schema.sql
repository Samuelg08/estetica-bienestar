CREATE DATABASE IF NOT EXISTS bienestar_en_casa
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE bienestar_en_casa;

CREATE TABLE IF NOT EXISTS usuarios (
    id VARCHAR(36) NOT NULL,
    correo_electronico VARCHAR(50) NOT NULL,
    contrasena VARCHAR(255) NOT NULL,
    nombres VARCHAR(50) NOT NULL,
    apellidos VARCHAR(50) NOT NULL,
    telefono VARCHAR(20) NULL,
    rol VARCHAR(20) NOT NULL,
    version_sesion BIGINT NOT NULL DEFAULT 0,
    reset_nonce VARCHAR(36) NULL,
    fecha_creacion DATETIME(6) NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_usuarios PRIMARY KEY (id),
    CONSTRAINT uq_usuarios_correo UNIQUE (correo_electronico),
    CONSTRAINT chk_usuarios_rol CHECK (rol IN ('C', 'P'))
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS clientes (
    usuario_id VARCHAR(36) NOT NULL,
    nombre_completo VARCHAR(100) NULL,
    telefono VARCHAR(20) NULL,
    direccion_atencion VARCHAR(100) NULL,
    barrio_comuna VARCHAR(50) NULL,
    CONSTRAINT pk_clientes PRIMARY KEY (usuario_id),
    CONSTRAINT fk_clientes_usuarios FOREIGN KEY (usuario_id)
        REFERENCES usuarios (id)
        ON DELETE CASCADE
        ON UPDATE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS proveedores (
    usuario_id VARCHAR(36) NOT NULL,
    nombre_completo VARCHAR(100) NULL,
    titulo_profesional VARCHAR(120) NULL,
    anios_experiencia INT NULL,
    telefono VARCHAR(20) NULL,
    CONSTRAINT pk_proveedores PRIMARY KEY (usuario_id),
    CONSTRAINT fk_proveedores_usuarios FOREIGN KEY (usuario_id)
        REFERENCES usuarios (id)
        ON DELETE CASCADE
        ON UPDATE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS perfiles_proveedor (
    proveedor_id VARCHAR(36) NOT NULL,
    descripcion_profesional VARCHAR(1000) NULL,
    especialidades VARCHAR(500) NULL,
    CONSTRAINT pk_perfiles_proveedor PRIMARY KEY (proveedor_id),
    CONSTRAINT fk_perfiles_proveedor_proveedores FOREIGN KEY (proveedor_id)
        REFERENCES proveedores (usuario_id)
        ON DELETE CASCADE
        ON UPDATE CASCADE
) ENGINE=InnoDB;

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

CREATE TABLE IF NOT EXISTS servicios (
    id VARCHAR(36) NOT NULL,
    nombre VARCHAR(80) NOT NULL,
    categoria VARCHAR(50) NOT NULL,
    descripcion VARCHAR(200) NULL,
    duracion_minutos INT NOT NULL,
    precio DECIMAL(10,2) NOT NULL,
    estado VARCHAR(20) NOT NULL DEFAULT 'ACTIVO',
    proveedores_usuario_id VARCHAR(36) NOT NULL,
    CONSTRAINT pk_servicios PRIMARY KEY (id),
    CONSTRAINT uk_servicios_proveedor_nombre UNIQUE (proveedores_usuario_id, nombre),
    CONSTRAINT fk_servicios_proveedores FOREIGN KEY (proveedores_usuario_id)
        REFERENCES proveedores (usuario_id)
        ON DELETE RESTRICT
        ON UPDATE CASCADE,
    CONSTRAINT chk_servicio_duracion CHECK (duracion_minutos > 0),
    CONSTRAINT chk_servicio_precio CHECK (precio > 0.00),
    CONSTRAINT chk_servicio_estado CHECK (estado IN ('ACTIVO', 'INACTIVO')),
    CONSTRAINT chk_servicio_categoria CHECK (categoria IN (
        'Masajes Corporales',
        'Cuidado Facial',
        'Manicura & Pedicura',
        'Depilación',
        'Terapias Holísticas'
    ))
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS disponibilidad (
    id VARCHAR(36) NOT NULL,
    dia_semana VARCHAR(1) NULL,
    hora_inicio TIME NULL,
    hora_fin TIME NULL,
    fecha_inicio DATE NULL,
    fecha_fin DATE NULL,
    tipo VARCHAR(1) NOT NULL,
    proveedores_usuario_id VARCHAR(36) NOT NULL,
    CONSTRAINT pk_disponibilidad PRIMARY KEY (id),
    CONSTRAINT fk_disponibilidad_proveedores FOREIGN KEY (proveedores_usuario_id)
        REFERENCES proveedores (usuario_id)
        ON DELETE CASCADE
        ON UPDATE CASCADE,
    CONSTRAINT chk_disponibilidad_dia CHECK (dia_semana IS NULL OR dia_semana IN ('L', 'M', 'W', 'J', 'V', 'S', 'D')),
    CONSTRAINT chk_disponibilidad_tipo CHECK (tipo IN ('D', 'N')),
    CONSTRAINT chk_disponibilidad_horas CHECK (hora_inicio IS NULL OR hora_fin IS NULL OR hora_inicio < hora_fin)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS solicitudes_servicio (
    id VARCHAR(36) NOT NULL,
    cliente_id VARCHAR(36) NOT NULL,
    proveedor_id VARCHAR(36) NOT NULL,
    servicio_id VARCHAR(36) NOT NULL,
    servicio_nombre VARCHAR(80) NOT NULL,
    servicio_precio DECIMAL(10,2) NOT NULL,
    servicio_duracion_minutos INT NOT NULL,
    fecha_hora_inicio DATETIME(6) NOT NULL,
    fecha_hora_fin DATETIME(6) NOT NULL,
    direccion_atencion VARCHAR(100) NOT NULL,
    barrio VARCHAR(50) NOT NULL,
    informacion_complementaria VARCHAR(255) NULL,
    observaciones VARCHAR(255) NULL,
    estado VARCHAR(20) NOT NULL DEFAULT 'Pendiente',
    motivo_cierre VARCHAR(255) NULL,
    motivo_rechazo VARCHAR(255) NULL,
    motivo_cancelacion VARCHAR(255) NULL,
    fecha_respuesta DATETIME(6) NULL,
    fecha_contrapropuesta_inicio DATETIME(6) NULL,
    fecha_contrapropuesta_fin DATETIME(6) NULL,
    nota_contrapropuesta VARCHAR(255) NULL,
    cancelado_por VARCHAR(20) NULL,
    fecha_cancelacion DATETIME(6) NULL,
    observaciones_cierre VARCHAR(255) NULL,
    fecha_completada DATETIME(6) NULL,
    fecha_creacion DATETIME(6) NOT NULL,
    fecha_ultima_actualizacion DATETIME(6) NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT pk_solicitudes_servicio PRIMARY KEY (id),
    CONSTRAINT fk_solicitudes_cliente FOREIGN KEY (cliente_id)
        REFERENCES clientes (usuario_id)
        ON DELETE RESTRICT
        ON UPDATE CASCADE,
    CONSTRAINT fk_solicitudes_proveedor FOREIGN KEY (proveedor_id)
        REFERENCES proveedores (usuario_id)
        ON DELETE RESTRICT
        ON UPDATE CASCADE,
    CONSTRAINT fk_solicitudes_servicio FOREIGN KEY (servicio_id)
        REFERENCES servicios (id)
        ON DELETE RESTRICT
        ON UPDATE CASCADE,
    CONSTRAINT chk_solicitud_estado CHECK (estado IN ('Pendiente', 'Aceptada', 'Rechazada', 'Cancelada', 'Completada', 'Sugerida')),
    CONSTRAINT chk_solicitud_rango CHECK (fecha_hora_fin > fecha_hora_inicio)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS insumos (
    id VARCHAR(36) NOT NULL,
    nombre VARCHAR(30) NOT NULL,
    servicio_id VARCHAR(36) NOT NULL,
    CONSTRAINT pk_insumos PRIMARY KEY (id),
    CONSTRAINT uk_insumos_servicio_nombre UNIQUE (servicio_id, nombre),
    KEY idx_insumos_servicio (servicio_id),
    CONSTRAINT fk_insumos_servicios FOREIGN KEY (servicio_id)
        REFERENCES servicios (id)
        ON DELETE CASCADE
        ON UPDATE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS multimedia (
    id VARCHAR(36) NOT NULL,
    url VARCHAR(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL,
    tipo VARCHAR(1) NOT NULL,
    nombre VARCHAR(50) NOT NULL,
    servicio_id VARCHAR(36) NOT NULL,
    orden INT NOT NULL DEFAULT 0,
    CONSTRAINT pk_multimedia PRIMARY KEY (id),
    CONSTRAINT chk_multimedia_url_length CHECK (CHAR_LENGTH(url) <= 500),
    CONSTRAINT chk_multimedia_tipo CHECK (tipo IN ('F', 'V')),
    CONSTRAINT uk_multimedia_servicio_url UNIQUE (servicio_id, url),
    KEY idx_multimedia_servicio (servicio_id),
    CONSTRAINT fk_multimedia_servicios FOREIGN KEY (servicio_id)
        REFERENCES servicios (id)
        ON DELETE CASCADE
        ON UPDATE CASCADE
) ENGINE=InnoDB;
