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

INSERT IGNORE INTO ZONAS_ATENCION (id, nombre)
SELECT UUID(), TRIM(zona)
FROM ZONAS_ATENCION_PROVEEDOR
WHERE TRIM(zona) <> '';

INSERT IGNORE INTO PROVEEDOR_ZONAS_ATENCION (proveedor_id, zona_id)
SELECT DISTINCT legacy.proveedor_id, catalogo.id
FROM ZONAS_ATENCION_PROVEEDOR legacy
JOIN ZONAS_ATENCION catalogo ON catalogo.nombre = TRIM(legacy.zona);

