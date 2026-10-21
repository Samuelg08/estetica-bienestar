USE `bienestar_en_casa`;

UPDATE `usuarios`
SET `correo_electronico` = LOWER(TRIM(`email`))
WHERE (`correo_electronico` IS NULL OR TRIM(`correo_electronico`) = '')
  AND `email` IS NOT NULL
  AND TRIM(`email`) <> '';

ALTER TABLE `usuarios`
  MODIFY COLUMN `email` varchar(100) NULL,
  MODIFY COLUMN `password_hash` varchar(255) NULL;

ALTER TABLE `usuarios`
  ADD UNIQUE KEY `uq_usuarios_correo_electronico` (`correo_electronico`);
