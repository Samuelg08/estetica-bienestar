CREATE TABLE IF NOT EXISTS insumos (
    id VARCHAR(36) NOT NULL,
    nombre VARCHAR(30) NOT NULL,
    SERVICIO_id VARCHAR(36) NOT NULL,
    CONSTRAINT pk_insumos PRIMARY KEY (id),
    KEY idx_insumos_servicio (SERVICIO_id),
    CONSTRAINT fk_insumos_servicios FOREIGN KEY (SERVICIO_id)
        REFERENCES SERVICIOS (id)
        ON DELETE CASCADE
        ON UPDATE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS multimedia (
    id VARCHAR(36) NOT NULL,
    url TEXT NOT NULL,
    tipo ENUM('F', 'V') NOT NULL,
    nombre VARCHAR(50) NOT NULL,
    SERVICIO_id VARCHAR(36) NOT NULL,
    CONSTRAINT pk_multimedia PRIMARY KEY (id),
    KEY idx_multimedia_servicio (SERVICIO_id),
    CONSTRAINT fk_multimedia_servicios FOREIGN KEY (SERVICIO_id)
        REFERENCES SERVICIOS (id)
        ON DELETE CASCADE
        ON UPDATE CASCADE
) ENGINE=InnoDB;
