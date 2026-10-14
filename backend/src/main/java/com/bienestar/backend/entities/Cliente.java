package com.bienestar.backend.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
@Table(name = "clientes") // VERIFICA que coincida con el nombre real en tu esquema SQL
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Cliente {

    @Id
    @Column(name = "USUARIO_id", length = 36, nullable = false)
    private String id;

    @Column(name = "direccion_principal", length = 50, nullable = false)
    private String direccionPrincipal;

    @OneToOne
    @MapsId // Toma el ID de la entidad Usuario y lo usa como PK y FK
    @JoinColumn(name = "USUARIO_id")
    private Usuario usuario;
}
