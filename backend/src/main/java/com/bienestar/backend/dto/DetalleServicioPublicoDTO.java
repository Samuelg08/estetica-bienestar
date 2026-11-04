package com.bienestar.backend.dto;

import java.math.BigDecimal;
import java.util.List;

public record DetalleServicioPublicoDTO(
        String id,
        String servicioId,
        String nombre,
        String categoria,
        String descripcion,
        Integer duracionMinutos,
        BigDecimal precio,
        String proveedorId,
        String proveedorNombre,
        String proveedorTitulo,
        Integer aniosExperiencia,
        String telefono,
        String descripcionProfesional,
        String especialidades,
        List<String> zonasCobertura,
        List<MultimediaResponseDTO> multimedia,
        List<InsumoResponseDTO> insumos
) {}
