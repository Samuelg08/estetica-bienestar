package com.bienestar.backend.dto;

import java.util.List;

public record DetalleProveedorPublicoDTO(
        String id,
        String proveedorId,
        String nombreCompleto,
        String tituloProfesional,
        Integer aniosExperiencia,
        String telefono,
        String descripcionProfesional,
        String especialidades,
        List<String> zonasCobertura,
        List<ServicioExploracionResponseDTO> catalogoDisponible
) {}
