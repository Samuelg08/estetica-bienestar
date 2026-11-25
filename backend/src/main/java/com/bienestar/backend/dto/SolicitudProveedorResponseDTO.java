package com.bienestar.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SolicitudProveedorResponseDTO {

    private String id;
    private String proveedorId;
    private String clienteNombre;
    private String clienteTelefono;
    private String servicioId;
    private String servicioNombre;
    private BigDecimal servicioPrecio;
    private Integer servicioDuracionMinutos;
    private LocalDateTime fechaHoraInicio;
    private LocalDateTime fechaHoraFin;
    private LocalDateTime fechaContrapropuestaInicio;
    private LocalDateTime fechaContrapropuestaFin;
    private String notaContrapropuesta;
    private String direccionAtencion;
    private String barrio;
    private String informacionComplementaria;
    private String observaciones;
    private String estado;
    private String motivoCierre;
    private String motivoCancelacion;
    private String canceladoPor;
    private LocalDateTime fechaCancelacion;
    private LocalDateTime fechaCompletada;
    private String observacionesCierre;
    private LocalDateTime fechaCreacion;
    private LocalDateTime fechaUltimaActualizacion;
}
