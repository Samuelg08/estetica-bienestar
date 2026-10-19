CREATE DATABASE IF NOT EXISTS `bienestar_en_casa`
    DEFAULT CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;
USE `bienestar_en_casa`;

CREATE TABLE IF NOT EXISTS `usuarios` (
  `id` char(36) NOT NULL,
  `correo_electronico` varchar(50) NOT NULL,
  `contrasena` varchar(255) NOT NULL,
  `nombres` varchar(50) NOT NULL,
  `apellidos` varchar(50) NOT NULL,
  `telefono` varchar(20) DEFAULT NULL,
  `rol` varchar(20) NOT NULL,
  `fecha_creacion` datetime(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  `version_sesion` bigint NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `correo_electronico_UNIQUE` (`correo_electronico`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `clientes` (
  `USUARIO_id` char(36) NOT NULL,
  `direccion_principal` varchar(200) DEFAULT NULL,
  `nombre_completo` varchar(100) DEFAULT NULL,
  `telefono` varchar(20) DEFAULT NULL,
  `direccion_atencion` varchar(200) DEFAULT NULL,
  `barrio_comuna` varchar(60) DEFAULT NULL,
  PRIMARY KEY (`USUARIO_id`),
  KEY `fk_CLIENTE_USUARIO1_idx` (`USUARIO_id`),
  CONSTRAINT `fk_CLIENTE_USUARIO1` FOREIGN KEY (`USUARIO_id`) REFERENCES `usuarios` (`id`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `proveedores` (
  `USUARIO_id` char(36) NOT NULL,
  `zona_atencion` varchar(100) DEFAULT NULL,
  `descripcion_perfil` varchar(500) DEFAULT NULL,
  `nombre_completo` varchar(100) DEFAULT NULL,
  `titulo_profesional` varchar(120) DEFAULT NULL,
  `anios_experiencia` int DEFAULT NULL,
  `telefono` varchar(20) DEFAULT NULL,
  PRIMARY KEY (`USUARIO_id`),
  KEY `fk_PROVEDOR_USUARIO1_idx` (`USUARIO_id`),
  CONSTRAINT `fk_PROVEDOR_USUARIO1` FOREIGN KEY (`USUARIO_id`) REFERENCES `usuarios` (`id`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `perfiles_proveedor` (
  `proveedor_id` char(36) NOT NULL,
  `descripcion_profesional` varchar(1000) DEFAULT NULL,
  `especialidades` varchar(500) DEFAULT NULL,
  PRIMARY KEY (`proveedor_id`),
  CONSTRAINT `fk_perfiles_proveedor` FOREIGN KEY (`proveedor_id`) REFERENCES `proveedores` (`USUARIO_id`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `zonas_atencion` (
  `id` char(36) NOT NULL,
  `nombre` varchar(120) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_zonas_atencion_nombre` (`nombre`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `proveedor_zonas_atencion` (
  `proveedor_id` char(36) NOT NULL,
  `zona_id` char(36) NOT NULL,
  PRIMARY KEY (`proveedor_id`, `zona_id`),
  KEY `idx_proveedor_zonas_zona` (`zona_id`),
  CONSTRAINT `fk_proveedor_zonas_perfil` FOREIGN KEY (`proveedor_id`) REFERENCES `perfiles_proveedor` (`proveedor_id`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_proveedor_zonas_catalogo` FOREIGN KEY (`zona_id`) REFERENCES `zonas_atencion` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `servicios` (
  `id` char(36) NOT NULL,
  `nombre` varchar(30) NOT NULL,
  `categoria` varchar(50) NOT NULL,
  `descripcion` varchar(200) DEFAULT NULL,
  `duracion_minutos` int NOT NULL,
  `precio` decimal(10,2) NOT NULL,
  `estado` varchar(20) NOT NULL DEFAULT 'ACTIVO',
  `PROVEEDORES_USUARIO_id` char(36) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `fk_SERVICIOS_PROVEEDORES1_idx` (`PROVEEDORES_USUARIO_id`),
  CONSTRAINT `fk_SERVICIOS_PROVEEDORES1` FOREIGN KEY (`PROVEEDORES_USUARIO_id`) REFERENCES `proveedores` (`USUARIO_id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `chk_servicio_duracion` CHECK (`duracion_minutos` > 0),
  CONSTRAINT `chk_servicio_precio` CHECK (`precio` > 0.00)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `disponibilidad` (
  `id` char(36) NOT NULL,
  `dia_semana` enum('L','M','W','J','V','S','D') DEFAULT NULL,
  `hora_inicio` time DEFAULT NULL,
  `hora_fin` time DEFAULT NULL,
  `fecha_inicio` date DEFAULT NULL,
  `fecha_fin` date DEFAULT NULL,
  `tipo` enum('D','N') DEFAULT NULL,
  `PROVEEDORES_USUARIO_id` char(36) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `fk_DISPONIBILIDAD_PROVEEDORES1_idx` (`PROVEEDORES_USUARIO_id`),
  CONSTRAINT `fk_DISPONIBILIDAD_PROVEEDORES1` FOREIGN KEY (`PROVEEDORES_USUARIO_id`) REFERENCES `proveedores` (`USUARIO_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `insumos` (
  `id` char(36) NOT NULL,
  `nombre` varchar(30) NOT NULL,
  `SERVICIO_id` char(36) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `fk_INSUMO_SERVICIO1_idx` (`SERVICIO_id`),
  CONSTRAINT `fk_INSUMO_SERVICIO1` FOREIGN KEY (`SERVICIO_id`) REFERENCES `servicios` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `multimedia` (
  `id` char(36) NOT NULL,
  `url` text NOT NULL,
  `tipo` enum('F','V') NOT NULL,
  `nombre` varchar(50) NOT NULL,
  `SERVICIO_id` char(36) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `fk_MULTIMEDIA_SERVICIO1_idx` (`SERVICIO_id`),
  CONSTRAINT `fk_MULTIMEDIA_SERVICIO1` FOREIGN KEY (`SERVICIO_id`) REFERENCES `servicios` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `solicitudes` (
  `id` char(36) NOT NULL,
  `fecha_creacion` datetime NOT NULL,
  `fecha_ultima_actualizacion` datetime NOT NULL,
  `fecha_hora_solicitada` datetime NOT NULL,
  `fecha_hora_propuesta` datetime DEFAULT NULL,
  `direccion` varchar(60) NOT NULL,
  `barrio` varchar(20) NOT NULL,
  `informacion_complementaria` varchar(100) DEFAULT NULL,
  `nombre_servicio` varchar(30) NOT NULL,
  `precio_servicio` decimal(10,2) NOT NULL,
  `duracion_servicio` time NOT NULL,
  `estado` enum('P','A','S','C','N') NOT NULL,
  `motivo_rechazo` varchar(500) DEFAULT NULL,
  `CLIENTE_USUARIO_id` char(36) NOT NULL,
  `SERVICIOS_id` char(36) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `fk_SOLICITUD_CLIENTE1_idx` (`CLIENTE_USUARIO_id`),
  KEY `fk_SOLICITUDES_SERVICIOS1_idx` (`SERVICIOS_id`),
  CONSTRAINT `fk_SOLICITUD_CLIENTE1` FOREIGN KEY (`CLIENTE_USUARIO_id`) REFERENCES `clientes` (`USUARIO_id`),
  CONSTRAINT `fk_SOLICITUDES_SERVICIOS1` FOREIGN KEY (`SERVICIOS_id`) REFERENCES `servicios` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
