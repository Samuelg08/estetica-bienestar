package com.bienestar.backend.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalTime;

@Entity
@Table(name = "disponibilidad")
@Getter
@Setter
@NoArgsConstructor
public class Disponibilidad {

    @Id
    @Column(name = "id", length = 36, nullable = false)
    private String id;

    @Column(name = "dia_semana", length = 1)
    private String diaSemana;

    @Column(name = "hora_inicio")
    private LocalTime horaInicio;

    @Column(name = "hora_fin")
    private LocalTime horaFin;

    @Column(name = "fecha_inicio")
    private LocalDate fechaInicio;

    @Column(name = "fecha_fin")
    private LocalDate fechaFin;

    @Column(name = "tipo", length = 1)
    private String tipo;

    @Column(name = "PROVEEDORES_USUARIO_id", length = 36, nullable = false)
    private String proveedorId;
}
