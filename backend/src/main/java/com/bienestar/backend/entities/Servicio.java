package com.bienestar.backend.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "servicios", uniqueConstraints = @UniqueConstraint(name = "uk_servicios_proveedor_nombre", columnNames = {"PROVEEDORES_USUARIO_id", "nombre"}))
@Getter
@Setter
@NoArgsConstructor
public class Servicio {

    @Id
    @Column(name = "id", length = 36, nullable = false)
    private String id;

    @Column(name = "nombre", length = 80, nullable = false)
    private String nombre;

    @Column(name = "categoria", length = 50, nullable = false)
    private String categoria;

    @Column(name = "descripcion", length = 200)
    private String descripcion;

    @Column(name = "duracion_minutos", nullable = false)
    private Integer duracionMinutos;

    @Column(name = "precio", precision = 10, scale = 2, nullable = false)
    private BigDecimal precio;

    @Column(name = "estado", length = 20, nullable = false)
    private String estado;

    @Column(name = "PROVEEDORES_USUARIO_id", length = 36, nullable = false)
    private String proveedorId;

    @Builder
    public Servicio(String id, String nombre, String categoria, String descripcion,
                    Integer duracionMinutos, BigDecimal precio, String estado, String proveedorId) {
        this.id = id;
        this.nombre = nombre;
        this.categoria = categoria;
        this.descripcion = descripcion;
        this.duracionMinutos = duracionMinutos;
        this.precio = precio;
        this.estado = estado;
        this.proveedorId = proveedorId;
    }
}