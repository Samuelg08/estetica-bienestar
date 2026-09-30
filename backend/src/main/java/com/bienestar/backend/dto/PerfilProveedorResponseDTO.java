package com.bienestar.backend.dto;

import lombok.Builder;
import lombok.Value;

import java.util.List;

@Value
@Builder
public class PerfilProveedorResponseDTO {
    String proveedorId;
    String descripcionProfesional;
    Integer experienciaAnios;
    String especialidades;
    List<String> zonasAtencion;
}
