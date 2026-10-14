package com.bienestar.backend.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "proveedores") // VERIFICA que coincida con el nombre real en tu esquema SQL
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Proveedor {

    @Id
    @Column(name = "USUARIO_id", length = 36, nullable = false)
    private String id;

    @Column(name = "zona_atencion", length = 50, nullable = false)
    private String zonaAtencion;

    @Column(name = "descripcion_perfil", length = 200, nullable = false)
    private String descripcionPerfil;

    @OneToOne
    @MapsId
    @JoinColumn(name = "USUARIO_id")
    private Usuario usuario;
}
