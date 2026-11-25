package com.bienestar.backend.dto;

import java.math.BigDecimal;
import java.util.List;

public record ServicioExploracionResponseDTO(
        String id,
        String nombre,
        String categoria,
        String descripcion,
        Integer duracionMinutos,
        BigDecimal precio,
        String proveedorId,
        String proveedorNombre,
        String proveedorTitulo,
        String imagenPortadaUrl,
        List<String> zonasCobertura
) {}
