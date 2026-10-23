package com.bienestar.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProveedorResumenDTO {
    private String id;
    private String nombreCompleto;
    private String zonaAtencion;
    private List<String> zonasAtencion;
    private String descripcionPerfil;
    private List<ServicioResponseDTO> servicios;
}
