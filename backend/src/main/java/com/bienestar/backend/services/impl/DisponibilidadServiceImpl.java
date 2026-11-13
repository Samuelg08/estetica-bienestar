package com.bienestar.backend.services.impl;

import com.bienestar.backend.dto.DiaSemanaDTO;
import com.bienestar.backend.dto.DisponibilidadRequestDTO;
import com.bienestar.backend.dto.DisponibilidadResponseDTO;
import com.bienestar.backend.dto.TipoDisponibilidadDTO;
import com.bienestar.backend.entities.Disponibilidad;
import com.bienestar.backend.repositories.DisponibilidadRepository;
import com.bienestar.backend.repositories.ProveedorRepository;
import com.bienestar.backend.repositories.SolicitudServicioRepository;
import com.bienestar.backend.services.IDisponibilidadService;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;

@Service
public class DisponibilidadServiceImpl implements IDisponibilidadService {

    private final DisponibilidadRepository disponibilidadRepository;
    private final ProveedorRepository proveedorRepository;
    private final SolicitudServicioRepository solicitudServicioRepository;

    public DisponibilidadServiceImpl(
            DisponibilidadRepository disponibilidadRepository,
            ProveedorRepository proveedorRepository,
            SolicitudServicioRepository solicitudServicioRepository
    ) {
        this.disponibilidadRepository = disponibilidadRepository;
        this.proveedorRepository = proveedorRepository;
        this.solicitudServicioRepository = solicitudServicioRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<DisponibilidadResponseDTO> consultar(String proveedorId) {
        verificarProveedor(proveedorId);
        return disponibilidadRepository.findByProveedorId(proveedorId).stream()
                .sorted(Comparator.comparing(Disponibilidad::getTipo)
                        .thenComparing(Disponibilidad::getDiaSemana, Comparator.nullsLast(String::compareTo))
                        .thenComparing(Disponibilidad::getHoraInicio, Comparator.nullsLast(LocalTime::compareTo))
                        .thenComparing(Disponibilidad::getFechaInicio, Comparator.nullsLast(LocalDate::compareTo)))
                .map(this::respuesta)
                .toList();
    }

    @Override
    @Transactional
    public DisponibilidadResponseDTO crear(String proveedorId, DisponibilidadRequestDTO request) {
        bloquearProveedor(proveedorId);
        validarRequest(request);
        validarCruces(proveedorId, null, request);

        Disponibilidad disponibilidad = new Disponibilidad();
        disponibilidad.setProveedorId(proveedorId);
        aplicar(disponibilidad, request);
        return respuesta(disponibilidadRepository.save(disponibilidad));
    }

    @Override
    @Transactional
    public DisponibilidadResponseDTO actualizar(
            String proveedorId,
            String disponibilidadId,
            DisponibilidadRequestDTO request
    ) {
        bloquearProveedor(proveedorId);
        Disponibilidad disponibilidad = buscarDisponibilidad(proveedorId, disponibilidadId);
        validarRequest(request);
        validarCruces(proveedorId, disponibilidadId, request);
        aplicar(disponibilidad, request);
        return respuesta(disponibilidadRepository.save(disponibilidad));
    }

    @Override
    @Transactional
    public void eliminar(String proveedorId, String disponibilidadId) {
        bloquearProveedor(proveedorId);
        disponibilidadRepository.delete(buscarDisponibilidad(proveedorId, disponibilidadId));
    }

    private void validarRequest(DisponibilidadRequestDTO request) {
        if (request == null || request.tipo() == null) {
            throw new IllegalArgumentException("Selecciona el tipo de registro");
        }

        if (request.tipo() == TipoDisponibilidadDTO.DISPONIBLE) {
            if (request.diaSemana() == null || request.horaInicio() == null || request.horaFin() == null) {
                throw new IllegalArgumentException("Selecciona el día y las horas de inicio y finalización");
            }
            if (request.fechaInicio() != null || request.fechaFin() != null) {
                throw new IllegalArgumentException("Un horario semanal no debe incluir fechas de periodo");
            }
            if (!request.horaInicio().isBefore(request.horaFin())) {
                throw new IllegalArgumentException("La hora inicial debe ser anterior a la hora final");
            }
            return;
        }

        if (request.fechaInicio() == null || request.fechaFin() == null) {
            throw new IllegalArgumentException("Indica la fecha inicial y final del periodo no disponible");
        }
        if (request.diaSemana() != null || request.horaInicio() != null || request.horaFin() != null) {
            throw new IllegalArgumentException("Un periodo no disponible debe contener solo fechas");
        }
        if (request.fechaInicio().isAfter(request.fechaFin())) {
            throw new IllegalArgumentException("La fecha inicial debe ser anterior o igual a la fecha final");
        }
    }

    private void validarCruces(String proveedorId, String ignorarId, DisponibilidadRequestDTO request) {
        boolean cruce = disponibilidadRepository.findByProveedorId(proveedorId).stream()
                .filter(actual -> !actual.getId().equals(ignorarId))
                .anyMatch(actual -> seCruza(actual, request));
        if (cruce && request.tipo() == TipoDisponibilidadDTO.DISPONIBLE) {
            throw new IllegalArgumentException("El horario se cruza con otra franja de ese día");
        }
        if (cruce) {
            throw new IllegalArgumentException("El periodo se cruza con otro periodo no disponible");
        }

        if (request.tipo() == TipoDisponibilidadDTO.NO_DISPONIBLE) {
            LocalDateTime inicioBloqueo = request.horaInicio() != null
                    ? LocalDateTime.of(request.fechaInicio(), request.horaInicio())
                    : request.fechaInicio().atStartOfDay();
            LocalDateTime finBloqueo = request.horaFin() != null
                    ? LocalDateTime.of(request.fechaFin(), request.horaFin())
                    : request.fechaFin().atTime(LocalTime.MAX);

            boolean tieneCitasAceptadas = solicitudServicioRepository
                    .existsByProveedorIdAndEstadoInAndFechaHoraInicioLessThanAndFechaHoraFinGreaterThan(
                            proveedorId,
                            List.of("Aceptada"),
                            finBloqueo,
                            inicioBloqueo
                    );

            if (tieneCitasAceptadas) {
                throw new IllegalArgumentException("No es posible registrar el periodo de no disponibilidad porque existen citas aceptadas en ese horario. Debe cancelarlas o reprogramarlas primero.");
            }
        }
    }

    private boolean seCruza(Disponibilidad actual, DisponibilidadRequestDTO request) {
        if (request.tipo() == TipoDisponibilidadDTO.DISPONIBLE) {
            if (!"D".equals(actual.getTipo()) || actual.getDiaSemana() == null
                    || actual.getHoraInicio() == null || actual.getHoraFin() == null
                    || !codigoDia(request.diaSemana()).equals(actual.getDiaSemana())) {
                return false;
            }
            return request.horaInicio().isBefore(actual.getHoraFin())
                    && actual.getHoraInicio().isBefore(request.horaFin());
        }

        if (!"N".equals(actual.getTipo()) || actual.getFechaInicio() == null || actual.getFechaFin() == null) {
            return false;
        }
        return !request.fechaInicio().isAfter(actual.getFechaFin())
                && !actual.getFechaInicio().isAfter(request.fechaFin());
    }

    private void aplicar(Disponibilidad disponibilidad, DisponibilidadRequestDTO request) {
        if (request.tipo() == TipoDisponibilidadDTO.DISPONIBLE) {
            disponibilidad.setTipo("D");
            disponibilidad.setDiaSemana(codigoDia(request.diaSemana()));
            disponibilidad.setHoraInicio(request.horaInicio());
            disponibilidad.setHoraFin(request.horaFin());
            disponibilidad.setFechaInicio(null);
            disponibilidad.setFechaFin(null);
            return;
        }

        disponibilidad.setTipo("N");
        disponibilidad.setDiaSemana(null);
        disponibilidad.setHoraInicio(null);
        disponibilidad.setHoraFin(null);
        disponibilidad.setFechaInicio(request.fechaInicio());
        disponibilidad.setFechaFin(request.fechaFin());
    }

    private DisponibilidadResponseDTO respuesta(Disponibilidad disponibilidad) {
        TipoDisponibilidadDTO tipo = switch (disponibilidad.getTipo()) {
            case "D" -> TipoDisponibilidadDTO.DISPONIBLE;
            case "N" -> TipoDisponibilidadDTO.NO_DISPONIBLE;
            default -> throw new IllegalStateException("Tipo de disponibilidad desconocido");
        };
        return new DisponibilidadResponseDTO(
                disponibilidad.getId(),
                tipo,
                diaSemana(disponibilidad.getDiaSemana()),
                disponibilidad.getHoraInicio(),
                disponibilidad.getHoraFin(),
                disponibilidad.getFechaInicio(),
                disponibilidad.getFechaFin()
        );
    }

    private void bloquearProveedor(String proveedorId) {
        proveedorRepository.bloquearPorId(proveedorId)
                .orElseThrow(() -> new EntityNotFoundException("No se encontró el proveedor autenticado"));
    }

    private void verificarProveedor(String proveedorId) {
        if (!proveedorRepository.existsById(proveedorId)) {
            throw new EntityNotFoundException("No se encontró el proveedor autenticado");
        }
    }

    private Disponibilidad buscarDisponibilidad(String proveedorId, String disponibilidadId) {
        return disponibilidadRepository.findByIdAndProveedorId(disponibilidadId, proveedorId)
                .orElseThrow(() -> new EntityNotFoundException("No se encontró la disponibilidad solicitada"));
    }

    private String codigoDia(DiaSemanaDTO dia) {
        return switch (dia) {
            case LUNES -> "L";
            case MARTES -> "M";
            case MIERCOLES -> "W";
            case JUEVES -> "J";
            case VIERNES -> "V";
            case SABADO -> "S";
            case DOMINGO -> "D";
        };
    }

    private DiaSemanaDTO diaSemana(String codigo) {
        if (codigo == null) return null;
        return switch (codigo) {
            case "L" -> DiaSemanaDTO.LUNES;
            case "M" -> DiaSemanaDTO.MARTES;
            case "W" -> DiaSemanaDTO.MIERCOLES;
            case "J" -> DiaSemanaDTO.JUEVES;
            case "V" -> DiaSemanaDTO.VIERNES;
            case "S" -> DiaSemanaDTO.SABADO;
            case "D" -> DiaSemanaDTO.DOMINGO;
            default -> throw new IllegalStateException("Día de disponibilidad desconocido");
        };
    }
}
