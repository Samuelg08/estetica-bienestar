package com.bienestar.backend.dto;
import java.math.BigDecimal;
public record ServicioExploracionResponseDTO(String id, String nombre, String categoria, String descripcion, Integer duracionMinutos, BigDecimal precio, String proveedorNombre, String proveedorTitulo) {}
