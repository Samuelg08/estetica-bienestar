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
import jakarta.persistence.UniqueConstraint;
import org.hibernate.annotations.ColumnDefault;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "usuarios", uniqueConstraints = @UniqueConstraint(name = "uq_usuarios_correo", columnNames = "correo_electronico"))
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

    @Column(name = "correo_electronico", length = 50, nullable = false)
    private String correo;

    @Column(name = "contrasena", length = 255, nullable = false)
    private String passwordHash;

    @Column(name = "nombres", length = 50, nullable = false)
    private String nombre;

    @Column(name = "apellidos", length = 50, nullable = false)
    private String apellido;

    @Column(name = "telefono", length = 20)
    private String telefono;

    @Convert(converter = RolUsuarioConverter.class)
    @Column(name = "rol", length = 20, nullable = false)
    private RolUsuario rol;

    @Column(name = "version_sesion", nullable = false)
    private long versionSesion;

    @Column(name = "reset_nonce", length = 36)
    private String resetNonce;

    @ColumnDefault("CURRENT_TIMESTAMP(6)")
    @Column(name = "fecha_creacion", insertable = false, updatable = false)
    private LocalDateTime fechaCreacion;

    @OneToOne(mappedBy = "usuario", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private Cliente cliente;

    public Usuario(String id, String correo, String passwordHash, RolUsuario rol) {
        this.id = id;
        this.correo = correo;
        this.passwordHash = passwordHash;
        this.rol = rol;
    }
}
