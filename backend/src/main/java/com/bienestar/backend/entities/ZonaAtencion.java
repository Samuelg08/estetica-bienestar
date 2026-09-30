package com.bienestar.backend.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.*;

@Entity
@Table(name = "ZONAS_ATENCION_PROVEEDOR")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ZonaAtencion {

    @Id
    @Column(name = "id", length = 36, nullable = false)
    private String id;

    @Column(name = "proveedor_id", length = 36, nullable = false)
    private String proveedorId;

    @Column(name = "zona", length = 120, nullable = false)
    private String zona;
}
