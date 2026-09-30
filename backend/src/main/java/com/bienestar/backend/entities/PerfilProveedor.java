package com.bienestar.backend.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.*;

@Entity
@Table(name = "PERFILES_PROVEEDOR")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PerfilProveedor {

    @Id
    @Column(name = "proveedor_id", length = 36, nullable = false)
    private String proveedorId;

    @Column(name = "descripcion_profesional", length = 1000)
    private String descripcionProfesional;

    @Column(name = "experiencia_anios")
    private Integer experienciaAnios;

    @Column(name = "especialidades", length = 500)
    private String especialidades;
}
