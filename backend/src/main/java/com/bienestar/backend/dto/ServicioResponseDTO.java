package com.bienestar.backend.dto;

import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ServicioResponseDTO {
    private String id;
    private String nombre;
    private String categoria;
    private String descripcion;
    private Integer duracionMinutos;
    private BigDecimal precio;
    private String estado;
    private String proveedorId;
}