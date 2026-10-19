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
@Table(name = "proveedores")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Proveedor {

    @Id
    @Column(name = "USUARIO_id", length = 36, nullable = false)
    private String usuarioId;

    @Column(name = "zona_atencion", length = 100)
    private String zonaAtencion;

    @Column(name = "descripcion_perfil", length = 500)
    private String descripcionPerfil;

    @Column(name = "nombre_completo", length = 100)
    private String nombreCompleto;

    @Column(name = "titulo_profesional", length = 120)
    private String tituloProfesional;

    @Column(name = "anios_experiencia")
    private Integer aniosExperiencia;

    @Column(name = "telefono", length = 20)
    private String telefono;

    @OneToOne(fetch = FetchType.LAZY)
    @MapsId
    @JoinColumn(name = "USUARIO_id")
    private Usuario usuario;

    public Proveedor(String usuarioId, String nombreCompleto, String tituloProfesional,
                     Integer aniosExperiencia, String telefono) {
        this.usuarioId = usuarioId;
        this.nombreCompleto = nombreCompleto;
        this.tituloProfesional = tituloProfesional;
        this.aniosExperiencia = aniosExperiencia;
        this.telefono = telefono;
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

    public String getNombreCompleto() {
        if (nombreCompleto != null && !nombreCompleto.isBlank()) {
            return nombreCompleto;
        }
        if (usuario != null) {
            String n = usuario.getNombre() != null ? usuario.getNombre().trim() : "";
            String a = usuario.getApellido() != null ? usuario.getApellido().trim() : "";
            String combinado = (n + " " + a).trim();
            if (!combinado.isEmpty()) {
                return combinado;
            }
        }
        return "Proveedor";
    }

    public String getTituloProfesional() {
        return tituloProfesional != null ? tituloProfesional : "";
    }

    public Integer getAniosExperiencia() {
        return aniosExperiencia != null ? aniosExperiencia : 0;
    }

    public String getTelefono() {
        if (telefono != null && !telefono.isBlank()) {
            return telefono;
        }
        return usuario != null ? usuario.getTelefono() : null;
    }

    public void actualizarDatosProfesionales(String tituloProfesional, Integer aniosExperiencia) {
        this.tituloProfesional = tituloProfesional;
        this.aniosExperiencia = aniosExperiencia;
    }
}
