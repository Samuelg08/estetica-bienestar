package com.bienestar.backend.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "multimedia")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Multimedia {

    @Id
    @Column(name = "id", length = 36, nullable = false)
    private String id;

    @Column(name = "url", columnDefinition = "TEXT", nullable = false)
    private String url;

    @Column(name = "tipo", length = 1, nullable = false)
    private String tipo;

    @Column(name = "nombre", length = 50, nullable = false)
    private String nombre;

    @Column(name = "SERVICIO_id", length = 36, nullable = false)
    private String servicioId;
}
