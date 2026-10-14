package com.bienestar.backend.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "proveedores")
public class Proveedor {

    @Id
    @Column(name = "USUARIO_id", length = 36, nullable = false)
    private String usuarioId;

    @Column(name = "nombre_completo", length = 100, nullable = false)
    private String nombreCompleto;

    @Column(name = "titulo_profesional", length = 120, nullable = false)
    private String tituloProfesional;

    @Column(name = "anios_experiencia", nullable = false)
    private Integer aniosExperiencia;

    @Column(name = "telefono", length = 20, nullable = false)
    private String telefono;

    protected Proveedor() {
    }

    public Proveedor(String usuarioId, String nombreCompleto, String tituloProfesional,
                     Integer aniosExperiencia, String telefono) {
        this.usuarioId = usuarioId;
        this.nombreCompleto = nombreCompleto;
        this.tituloProfesional = tituloProfesional;
        this.aniosExperiencia = aniosExperiencia;
        this.telefono = telefono;
    }

    public String getUsuarioId() {
        return usuarioId;
    }

    public String getNombreCompleto() {
        return nombreCompleto;
    }

    public String getTituloProfesional() {
        return tituloProfesional;
    }

    public Integer getAniosExperiencia() {
        return aniosExperiencia;
    }

    public String getTelefono() {
        return telefono;
    }

    public void actualizarDatosProfesionales(String tituloProfesional, Integer aniosExperiencia) {
        this.tituloProfesional = tituloProfesional;
        this.aniosExperiencia = aniosExperiencia;
    }
}
