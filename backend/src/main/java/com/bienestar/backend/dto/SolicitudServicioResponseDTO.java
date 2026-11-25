package com.bienestar.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SolicitudServicioResponseDTO {

    private String id;
    private String clienteId;
    private String proveedorId;
    private String proveedorNombre;
    private String proveedorTitulo;
    private String proveedorTelefono;
    private String servicioId;
    private String servicioNombre;
    private BigDecimal servicioPrecio;
    private Integer servicioDuracionMinutos;
    private LocalDateTime fechaHoraInicio;
    private LocalDateTime fechaHoraFin;
    private String direccionAtencion;
    private String barrio;
    private String informacionComplementaria;
    private String observaciones;
    private String estado;
    private String motivoRechazo;
    private String motivoCancelacion;
    private LocalDateTime fechaRespuesta;
    private LocalDateTime fechaContrapropuestaInicio;
    private LocalDateTime fechaContrapropuestaFin;
    private String notaContrapropuesta;
    private String canceladoPor;
    private LocalDateTime fechaCancelacion;
    private LocalDateTime fechaCompletada;
    private String observacionesCierre;
    private List<String> zonasAtencionProveedor;
    private String notaOrientativaZona;
    private LocalDateTime fechaCreacion;
    private LocalDateTime fechaUltimaActualizacion;
    private Long version;
}
