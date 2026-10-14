package com.bienestar.backend.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "CLIENTES")
public class Cliente {

    @Id
    @Column(name = "USUARIO_id", length = 36, nullable = false)
    private String usuarioId;

    @Column(name = "nombre_completo", length = 100, nullable = false)
    private String nombreCompleto;

    @Column(name = "telefono", length = 20, nullable = false)
    private String telefono;

    @Column(name = "direccion_atencion", length = 200, nullable = false)
    private String direccionAtencion;

    @Column(name = "barrio_comuna", length = 60, nullable = false)
    private String barrioComuna;

    protected Cliente() {
    }

    public Cliente(String usuarioId, String nombreCompleto, String telefono,
                   String direccionAtencion, String barrioComuna) {
        this.usuarioId = usuarioId;
        this.nombreCompleto = nombreCompleto;
        this.telefono = telefono;
        this.direccionAtencion = direccionAtencion;
        this.barrioComuna = barrioComuna;
    }

    public String getUsuarioId() {
        return usuarioId;
    }

    public String getNombreCompleto() {
        return nombreCompleto;
    }

    public String getTelefono() {
        return telefono;
    }

    public String getDireccionAtencion() {
        return direccionAtencion;
    }

    public String getBarrioComuna() {
        return barrioComuna;
    }
}
