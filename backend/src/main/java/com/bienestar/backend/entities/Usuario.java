package com.bienestar.backend.entities;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "usuarios")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", length = 36, nullable = false)
    private String id;

    @Column(name = "correo_electronico", length = 50, nullable = false, unique = true)
    private String correo;

    @Column(name = "contrasena", length = 255, nullable = false)
    private String passwordHash;

    @Column(name = "nombres", length = 30, nullable = false)
    private String nombre;

    @Column(name = "apellidos", length = 30, nullable = false)
    private String apellido;

    @Column(name = "telefono", length = 15)
    private String telefono;

    @Convert(converter = RolUsuarioConverter.class)
    @Column(name = "rol", length = 1, nullable = false)
    private RolUsuario rol;

    // OJO: esta columna NO está en tu esquema actual. Ejecuta el ALTER TABLE indicado.
    @Column(name = "version_sesion", nullable = false)
    private long versionSesion;

    // OJO: esta columna NO está en tu esquema actual. Ejecuta el ALTER TABLE indicado.
    @Column(name = "fecha_creacion", insertable = false, updatable = false)
    private LocalDateTime fechaCreacion;

    @OneToOne(mappedBy = "usuario", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private Cliente cliente;

    // Constructor de conveniencia (por si otras clases lo usan)
    public Usuario(String id, String correo, String passwordHash, RolUsuario rol) {
        this.id = id;
        this.correo = correo;
        this.passwordHash = passwordHash;
        this.rol = rol;
    }
}
