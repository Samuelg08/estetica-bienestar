package com.bienestar.backend.dto;

import lombok.Builder;
import lombok.Value;

import java.util.List;

@Value
@Builder
public class PerfilProveedorResponseDTO {
    String proveedorId;
    String correo;
    String nombres;
    String apellidos;
    String telefono;
    String tituloProfesional;
    Integer aniosExperiencia;
    String descripcionProfesional;
    String especialidades;
    List<ZonaAtencionResponseDTO> zonasAtencion;
}
