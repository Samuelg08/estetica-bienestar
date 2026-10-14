package com.bienestar.backend.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.OrderBy;
import java.util.LinkedHashSet;
import java.util.Set;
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

    @Column(name = "especialidades", length = 500)
    private String especialidades;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "PROVEEDOR_ZONAS_ATENCION",
            joinColumns = @JoinColumn(name = "proveedor_id"),
            inverseJoinColumns = @JoinColumn(name = "zona_id")
    )
    @OrderBy("nombre ASC")
    @Builder.Default
    private Set<ZonaAtencion> zonasAtencion = new LinkedHashSet<>();
}
