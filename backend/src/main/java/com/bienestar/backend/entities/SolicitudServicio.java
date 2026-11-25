package com.bienestar.backend.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "solicitudes_servicio")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SolicitudServicio {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", length = 36, nullable = false)
    private String id;

    @Column(name = "cliente_id", length = 36, nullable = false)
    private String clienteId;

    @Column(name = "proveedor_id", length = 36, nullable = false)
    private String proveedorId;

    @Column(name = "servicio_id", length = 36, nullable = false)
    private String servicioId;

    @Column(name = "servicio_nombre", length = 80, nullable = false)
    private String servicioNombre;

    @Column(name = "servicio_precio", precision = 10, scale = 2, nullable = false)
    private BigDecimal servicioPrecio;

    @Column(name = "servicio_duracion_minutos", nullable = false)
    private Integer servicioDuracionMinutos;

    @Column(name = "fecha_hora_inicio", nullable = false)
    private LocalDateTime fechaHoraInicio;

    @Column(name = "fecha_hora_fin", nullable = false)
    private LocalDateTime fechaHoraFin;

    @Column(name = "direccion_atencion", length = 100, nullable = false)
    private String direccionAtencion;

    @Column(name = "barrio", length = 50, nullable = false)
    private String barrio;

    @Column(name = "informacion_complementaria", length = 255)
    private String informacionComplementaria;

    @Column(name = "observaciones", length = 255)
    private String observaciones;

    @Column(name = "estado", length = 20, nullable = false)
    private String estado;

    @Column(name = "motivo_cierre", length = 255)
    private String motivoCierre;

    @Column(name = "motivo_rechazo", length = 255)
    private String motivoRechazo;

    @Column(name = "motivo_cancelacion", length = 255)
    private String motivoCancelacion;

    @Column(name = "fecha_respuesta")
    private LocalDateTime fechaRespuesta;

    @Column(name = "fecha_contrapropuesta_inicio")
    private LocalDateTime fechaContrapropuestaInicio;

    @Column(name = "fecha_contrapropuesta_fin")
    private LocalDateTime fechaContrapropuestaFin;

    @Column(name = "nota_contrapropuesta", length = 255)
    private String notaContrapropuesta;

    @Column(name = "cancelado_por", length = 20)
    private String canceladoPor;

    @Column(name = "fecha_cancelacion")
    private LocalDateTime fechaCancelacion;

    @Column(name = "observaciones_cierre", length = 255)
    private String observacionesCierre;

    @Column(name = "fecha_completada")
    private LocalDateTime fechaCompletada;

    @Column(name = "fecha_creacion", nullable = false)
    private LocalDateTime fechaCreacion;

    @Column(name = "fecha_ultima_actualizacion", nullable = false)
    private LocalDateTime fechaUltimaActualizacion;

    @Version
    @Column(name = "version")
    private Long version;
}
