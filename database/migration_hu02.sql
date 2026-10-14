USE bienestar_en_casa;

ALTER TABLE usuarios
  ADD COLUMN version_sesion BIGINT NOT NULL DEFAULT 0;