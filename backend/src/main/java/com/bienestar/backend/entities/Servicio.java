package com.bienestar.backend.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "SERVICIOS")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Servicio {

    @Id
    @Column(name = "id", length = 36, nullable = false)
    private String id;

    @Column(name = "nombre", length = 30, nullable = false)
    private String nombre;

    @Column(name = "categoria", length = 30, nullable = false)
    private String categoria;

    @Column(name = "descripcion", length = 200, nullable = false)
    private String descripcion;

    @Column(name = "duracion_minutos", nullable = false)
    private Integer duracionMinutos;

    @Column(name = "precio", precision = 10, scale = 2, nullable = false)
    private BigDecimal precio;

    // En la BD es ENUM('A','I'): los valores válidos son "A" (activo) e "I" (inactivo)
    @Column(name = "estado", length = 1, nullable = false)
    private String estado;

    @Column(name = "PROVEEDORES_USUARIO_id", length = 36, nullable = false)
    private String proveedorId;
}
