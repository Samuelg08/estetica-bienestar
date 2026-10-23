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

@Entity
@Table(
    name = "zonas_atencion", 
    uniqueConstraints = @UniqueConstraint(name = "uq_zonas_atencion_nombre", columnNames = "nombre")
)
@Getter
@Setter
@NoArgsConstructor
public class ZonaAtencion {

    @Id
    @Column(name = "id", length = 36, nullable = false)
    private String id;

    @Column(name = "nombre", length = 120, nullable = false)
    private String nombre;

    //@Builder en el constructor, evita la falla de Lombok
    @Builder
    public ZonaAtencion(String id, String nombre) {
        this.id = id;
        this.nombre = nombre;
    }
}