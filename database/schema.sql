CREATE DATABASE  IF NOT EXISTS `bienestar_en_casa` /*!40100 DEFAULT CHARACTER SET utf8mb3 */ /*!80016 DEFAULT ENCRYPTION='N' */;
USE `bienestar_en_casa`;
-- MySQL dump 10.13  Distrib 8.0.45, for Win64 (x86_64)
--
-- Host: localhost    Database: bienestar_en_casa
-- ------------------------------------------------------
-- Server version	8.0.45

/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;

--
-- Table structure for table `clientes`
--

DROP TABLE IF EXISTS `clientes`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `clientes` (
  `USUARIO_id` char(36) NOT NULL,
  `direccion_principal` varchar(60) NOT NULL,
  PRIMARY KEY (`USUARIO_id`),
  KEY `fk_CLIENTE_USUARIO1_idx` (`USUARIO_id`),
  CONSTRAINT `fk_CLIENTE_USUARIO1` FOREIGN KEY (`USUARIO_id`) REFERENCES `usuarios` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `clientes`
--

LOCK TABLES `clientes` WRITE;
/*!40000 ALTER TABLE `clientes` DISABLE KEYS */;
INSERT INTO `clientes` VALUES ('5416afd4-c086-4b96-9ec6-a52795086597','LA FONTANA CON CLL FARLLONES'),('e1c569a6-8d69-4adc-af6d-879395bc98a2','Via Comercial 203 Conjunto Residencial Tucan Casa 126 Ciudad');
/*!40000 ALTER TABLE `clientes` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `disponibilidad`
--

DROP TABLE IF EXISTS `disponibilidad`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `disponibilidad` (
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
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `disponibilidad`
--

LOCK TABLES `disponibilidad` WRITE;
/*!40000 ALTER TABLE `disponibilidad` DISABLE KEYS */;
/*!40000 ALTER TABLE `disponibilidad` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `insumos`
--

DROP TABLE IF EXISTS `insumos`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `insumos` (
  `id` char(36) NOT NULL,
  `nombre` varchar(30) NOT NULL,
  `SERVICIO_id` char(36) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `fk_INSUMO_SERVICIO1_idx` (`SERVICIO_id`),
  CONSTRAINT `fk_INSUMO_SERVICIO1` FOREIGN KEY (`SERVICIO_id`) REFERENCES `servicios` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `insumos`
--

LOCK TABLES `insumos` WRITE;
/*!40000 ALTER TABLE `insumos` DISABLE KEYS */;
/*!40000 ALTER TABLE `insumos` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `multimedia`
--

DROP TABLE IF EXISTS `multimedia`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `multimedia` (
  `id` char(36) NOT NULL,
  `url` text NOT NULL,
  `tipo` enum('F','V') NOT NULL,
  `nombre` varchar(50) NOT NULL,
  `SERVICIO_id` char(36) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `fk_MULTIMEDIA_SERVICIO1_idx` (`SERVICIO_id`),
  CONSTRAINT `fk_MULTIMEDIA_SERVICIO1` FOREIGN KEY (`SERVICIO_id`) REFERENCES `servicios` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `multimedia`
--

LOCK TABLES `multimedia` WRITE;
/*!40000 ALTER TABLE `multimedia` DISABLE KEYS */;
/*!40000 ALTER TABLE `multimedia` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `proveedores`
--

DROP TABLE IF EXISTS `proveedores`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `proveedores` (
  `USUARIO_id` char(36) NOT NULL,
  `zona_atencion` varchar(100) NOT NULL,
  `descripcion_perfil` varchar(500) DEFAULT NULL,
  PRIMARY KEY (`USUARIO_id`),
  KEY `fk_PROVEDOR_USUARIO1_idx` (`USUARIO_id`),
  CONSTRAINT `fk_PROVEDOR_USUARIO1` FOREIGN KEY (`USUARIO_id`) REFERENCES `usuarios` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `proveedores`
--

LOCK TABLES `proveedores` WRITE;
/*!40000 ALTER TABLE `proveedores` DISABLE KEYS */;
INSERT INTO `proveedores` VALUES ('ff3c293d-4aec-4043-9f02-2d77c2c34b3a','Sur de Cali','Profesional en Estetica');
/*!40000 ALTER TABLE `proveedores` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `servicios`
--

DROP TABLE IF EXISTS `servicios`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `servicios` (
  `id` char(36) NOT NULL,
  `nombre` varchar(30) NOT NULL,
  `categoria` varchar(30) NOT NULL,
  `descripcion` varchar(200) NOT NULL,
  `duracion_minutos` int NOT NULL,
  `precio` decimal(10,2) NOT NULL,
  `estado` enum('A','I') NOT NULL,
  `PROVEEDORES_USUARIO_id` char(36) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `fk_SERVICIOS_PROVEEDORES1_idx` (`PROVEEDORES_USUARIO_id`),
  CONSTRAINT `fk_SERVICIOS_PROVEEDORES1` FOREIGN KEY (`PROVEEDORES_USUARIO_id`) REFERENCES `proveedores` (`USUARIO_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `servicios`
--

LOCK TABLES `servicios` WRITE;
/*!40000 ALTER TABLE `servicios` DISABLE KEYS */;
/*!40000 ALTER TABLE `servicios` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `solicitudes`
--

DROP TABLE IF EXISTS `solicitudes`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `solicitudes` (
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
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `solicitudes`
--

LOCK TABLES `solicitudes` WRITE;
/*!40000 ALTER TABLE `solicitudes` DISABLE KEYS */;
/*!40000 ALTER TABLE `solicitudes` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `usuarios`
--

DROP TABLE IF EXISTS `usuarios`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `usuarios` (
  `id` char(36) NOT NULL,
  `correo_electronico` varchar(50) NOT NULL,
  `contrasena` varchar(255) NOT NULL,
  `nombres` varchar(50) NOT NULL,
  `apellidos` varchar(50) NOT NULL,
  `telefono` varchar(20) DEFAULT NULL,
  `rol` enum('C','P') NOT NULL,
  `fecha_creacion` datetime(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  `version_sesion` bigint NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `correo_electronico_UNIQUE` (`correo_electronico`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `usuarios`
--

LOCK TABLES `usuarios` WRITE;
/*!40000 ALTER TABLE `usuarios` DISABLE KEYS */;
INSERT INTO `usuarios` VALUES ('5416afd4-c086-4b96-9ec6-a52795086597','juan_seb.rozo@uao.edu.co','$2a$10$.QvG3UjNTxgwtoeLLMsK6eN2BL0Bh.lzTFL4sviaY7Sz6d5OtJvRK','Juan Sebastian','Rozo Blanco',NULL,'C','2026-10-14 16:18:36.943015',3),('e1c569a6-8d69-4adc-af6d-879395bc98a2','jsebastian.rozo.12@gmail.com','$2a$10$NMJo7Mx5iNtXf.MHU2yFuujQ8U15ZQvxmhOpdgeA4MFROuGPETTBC','Juan','Rozo',NULL,'C','2026-10-14 19:10:33.569466',0),('ff3c293d-4aec-4043-9f02-2d77c2c34b3a','andres4567891267@gmail.com','$2a$10$K1o/zVmh/7hQ0YUfb.OhHu.6PAkIcTwP3CXeM090xqHLCUQXM8iYe','Juan','Rozo','+573170381800','P','2026-10-14 19:11:24.944092',0);
/*!40000 ALTER TABLE `usuarios` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Dumping events for database 'bienestar_en_casa'
--

--
-- Dumping routines for database 'bienestar_en_casa'
--
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-10-14 19:22:47
