package com.bienestar.backend.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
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
@Table(name = "clientes")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Cliente {

    @Id
    @Column(name = "USUARIO_id", length = 36, nullable = false)
    private String usuarioId;

    @Column(name = "direccion_principal", length = 200)
    private String direccionPrincipal;

    @Column(name = "nombre_completo", length = 100)
    private String nombreCompleto;

    @Column(name = "telefono", length = 20)
    private String telefono;

    @Column(name = "direccion_atencion", length = 200)
    private String direccionAtencion;

    @Column(name = "barrio_comuna", length = 60)
    private String barrioComuna;

    @OneToOne(fetch = FetchType.LAZY)
    @MapsId
    @JoinColumn(name = "USUARIO_id")
    private Usuario usuario;

    public Cliente(String usuarioId, String nombreCompleto, String telefono,
                   String direccionAtencion, String barrioComuna) {
        this.usuarioId = usuarioId;
        this.nombreCompleto = nombreCompleto;
        this.telefono = telefono;
        this.direccionAtencion = direccionAtencion;
        this.direccionPrincipal = direccionAtencion;
        this.barrioComuna = barrioComuna;
    }

    public String getId() {
        return getUsuarioId();
    }

    public void setId(String id) {
        this.usuarioId = id;
    }

    public String getUsuarioId() {
        if (usuarioId != null) {
            return usuarioId;
        }
        return usuario != null ? usuario.getId() : null;
    }

    public String getDireccionPrincipal() {
        return direccionPrincipal != null ? direccionPrincipal : direccionAtencion;
    }

    public String getDireccionAtencion() {
        return direccionAtencion != null ? direccionAtencion : direccionPrincipal;
    }
}
