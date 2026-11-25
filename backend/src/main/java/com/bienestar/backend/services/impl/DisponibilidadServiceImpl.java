package com.bienestar.backend.services.impl;

import com.bienestar.backend.dto.DiaSemanaDTO;
import com.bienestar.backend.dto.DisponibilidadRequestDTO;
import com.bienestar.backend.dto.DisponibilidadResponseDTO;
import com.bienestar.backend.dto.TipoDisponibilidadDTO;
import com.bienestar.backend.entities.Disponibilidad;
import com.bienestar.backend.entities.SolicitudServicio;
import com.bienestar.backend.repositories.DisponibilidadRepository;
import com.bienestar.backend.repositories.ProveedorRepository;
import com.bienestar.backend.repositories.SolicitudServicioRepository;
import com.bienestar.backend.repositories.UsuarioRepository;
import com.bienestar.backend.services.IDisponibilidadService;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class DisponibilidadServiceImpl implements IDisponibilidadService {

    private final DisponibilidadRepository disponibilidadRepository;
    private final ProveedorRepository proveedorRepository;
    private static final int DURACION_MINIMA_FRANJA_MINUTOS = 30;
    private static final int HORIZONTE_MAXIMO_DIAS = 365;
    private static final List<String> ESTADOS_ACTIVOS = List.of("Aceptada", "Pendiente", "Sugerida");

    private final SolicitudServicioRepository solicitudServicioRepository;
    private final UsuarioRepository usuarioRepository;

    public DisponibilidadServiceImpl(
            DisponibilidadRepository disponibilidadRepository,
            ProveedorRepository proveedorRepository,
            SolicitudServicioRepository solicitudServicioRepository,
            UsuarioRepository usuarioRepository
    ) {
        this.usuarioRepository = usuarioRepository;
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
                        .thenComparing(Disponibilidad::getDiaSemana, Comparator.nullsLast(Comparator.comparingInt(this::ordenDia)))
                        .thenComparing(Disponibilidad::getHoraInicio, Comparator.nullsLast(LocalTime::compareTo))
                        .thenComparing(Disponibilidad::getFechaInicio, Comparator.nullsLast(LocalDate::compareTo)))
                .map(this::respuesta)
                .toList();
    }

    @Override
    @Transactional
    public DisponibilidadResponseDTO crear(String proveedorId, DisponibilidadRequestDTO request) {
        bloquearProveedor(proveedorId);
        validarRequest(request, null);
        validarCruces(proveedorId, null, request);
        Disponibilidad disponibilidad = new Disponibilidad();
        disponibilidad.setProveedorId(proveedorId);
        aplicar(disponibilidad, request);
        fusionarContiguas(proveedorId, disponibilidad, null);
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
        TipoDisponibilidadDTO tipoActual = "D".equals(disponibilidad.getTipo())
                ? TipoDisponibilidadDTO.DISPONIBLE
                : TipoDisponibilidadDTO.NO_DISPONIBLE;
        if (request != null && request.tipo() != null && request.tipo() != tipoActual) {
            throw new IllegalArgumentException("No se puede convertir un horario semanal en un periodo no disponible (ni al revés). Elimina el registro y crea uno nuevo.");
        }
        validarRequest(request, disponibilidad);
        validarCruces(proveedorId, disponibilidadId, request);
        if (request.tipo() == TipoDisponibilidadDTO.DISPONIBLE) {
            Disponibilidad propuesta = new Disponibilidad();
            aplicar(propuesta, request);
            validarCitasCubiertas(proveedorId, disponibilidadId, propuesta);
        }
        aplicar(disponibilidad, request);
        fusionarContiguas(proveedorId, disponibilidad, disponibilidadId);
        return respuesta(disponibilidadRepository.save(disponibilidad));
    }

    @Override
    @Transactional
    public void eliminar(String proveedorId, String disponibilidadId) {
        bloquearProveedor(proveedorId);
        Disponibilidad disponibilidad = buscarDisponibilidad(proveedorId, disponibilidadId);
        if ("D".equals(disponibilidad.getTipo())) {
            validarCitasCubiertas(proveedorId, disponibilidadId, null);
        }
        disponibilidadRepository.delete(disponibilidad);
    }

    private void validarRequest(DisponibilidadRequestDTO request, Disponibilidad existente) {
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
            if (!esBloqueDeTreinta(request.horaInicio()) || !esBloqueDeTreinta(request.horaFin())) {
                throw new IllegalArgumentException("Las horas deben estar en bloques de 30 minutos (por ejemplo 08:00 u 08:30)");
            }
            if (Duration.between(request.horaInicio(), request.horaFin()).toMinutes() < DURACION_MINIMA_FRANJA_MINUTOS) {
                throw new IllegalArgumentException("La franja debe durar al menos " + DURACION_MINIMA_FRANJA_MINUTOS + " minutos");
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
        LocalDate hoy = LocalDate.now();
        boolean inicioSinCambios = existente != null && request.fechaInicio().equals(existente.getFechaInicio());
        if (!inicioSinCambios && request.fechaInicio().isBefore(hoy)) {
            throw new IllegalArgumentException("El periodo no disponible no puede empezar en una fecha pasada");
        }
        if (request.fechaFin().isAfter(hoy.plusDays(HORIZONTE_MAXIMO_DIAS))) {
            throw new IllegalArgumentException("El periodo no disponible puede extenderse como máximo hasta " + hoy.plusDays(HORIZONTE_MAXIMO_DIAS));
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

            boolean tieneSolicitudesActivas = solicitudServicioRepository
                    .existsByProveedorIdAndEstadoInAndFechaHoraInicioLessThanAndFechaHoraFinGreaterThan(
                            proveedorId,
                            ESTADOS_ACTIVOS,
                            finBloqueo,
                            inicioBloqueo
                    );
            if (tieneSolicitudesActivas) {
                throw new IllegalArgumentException("No es posible registrar el periodo no disponible porque hay citas aceptadas o solicitudes pendientes/sugeridas en esas fechas. Respóndelas, cancélalas o reprográmalas primero.");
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
        usuarioRepository.findByIdForUpdate(proveedorId)
                .orElseThrow(() -> new EntityNotFoundException("No se encontró el proveedor autenticado"));
        verificarProveedor(proveedorId);
    }

    private boolean esBloqueDeTreinta(LocalTime hora) {
        return hora.getSecond() == 0 && hora.getNano() == 0 && hora.getMinute() % 30 == 0;
    }

    private int ordenDia(String codigo) {
        return "LMWJVSD".indexOf(codigo);
    }

    private void fusionarContiguas(String proveedorId, Disponibilidad franja, String ignorarId) {
        if (!"D".equals(franja.getTipo())) {
            return;
        }
        boolean fusiono = true;
        while (fusiono) {
            fusiono = false;
            for (Disponibilidad otra : disponibilidadRepository.findByProveedorIdAndTipoAndDiaSemana(proveedorId, "D", franja.getDiaSemana())) {
                if (otra.getId() == null || otra.getId().equals(ignorarId) || otra.getId().equals(franja.getId())) {
                    continue;
                }
                if (otra.getHoraFin().equals(franja.getHoraInicio()) || otra.getHoraInicio().equals(franja.getHoraFin())) {
                    franja.setHoraInicio(otra.getHoraInicio().isBefore(franja.getHoraInicio()) ? otra.getHoraInicio() : franja.getHoraInicio());
                    franja.setHoraFin(otra.getHoraFin().isAfter(franja.getHoraFin()) ? otra.getHoraFin() : franja.getHoraFin());
                    disponibilidadRepository.delete(otra);
                    fusiono = true;
                    break;
                }
            }
        }
    }

    private void validarCitasCubiertas(String proveedorId, String franjaModificadaId, Disponibilidad reemplazo) {
        List<Disponibilidad> actuales = disponibilidadRepository.findByProveedorIdAndTipo(proveedorId, "D");
        List<Disponibilidad> resultantes = new ArrayList<>(actuales.stream()
                .filter(franja -> !franja.getId().equals(franjaModificadaId))
                .toList());
        if (reemplazo != null) {
            resultantes.add(reemplazo);
        }
        LocalDateTime ahora = LocalDateTime.now();
        List<SolicitudServicio> futuras = solicitudServicioRepository.findByProveedorIdAndEstadoInAndFechaHoraInicioBetween(
                proveedorId, ESTADOS_ACTIVOS, ahora, ahora.plusDays(HORIZONTE_MAXIMO_DIAS * 2L));
        for (SolicitudServicio cita : futuras) {
            if (cita.getFechaHoraInicio() == null || cita.getFechaHoraFin() == null
                    || !cita.getFechaHoraInicio().toLocalDate().equals(cita.getFechaHoraFin().toLocalDate())) {
                continue;
            }
            if (estaCubierta(cita, actuales) && !estaCubierta(cita, resultantes)) {
                throw new IllegalArgumentException("Hay una cita o solicitud activa el "
                        + cita.getFechaHoraInicio().toLocalDate() + " a las " + cita.getFechaHoraInicio().toLocalTime()
                        + " que quedaría fuera de tu horario. Cancélala, reprográmala o recházala primero.");
            }
        }
    }

    private boolean estaCubierta(SolicitudServicio cita, List<Disponibilidad> franjas) {
        String dia = codigoDiaDe(cita.getFechaHoraInicio().getDayOfWeek());
        LocalTime inicio = cita.getFechaHoraInicio().toLocalTime();
        LocalTime fin = cita.getFechaHoraFin().toLocalTime();
        List<Disponibilidad> delDia = franjas.stream()
                .filter(franja -> dia.equals(franja.getDiaSemana()) && franja.getHoraInicio() != null && franja.getHoraFin() != null)
                .sorted(Comparator.comparing(Disponibilidad::getHoraInicio))
                .toList();
        LocalTime coberturaInicio = null;
        LocalTime coberturaFin = null;
        for (Disponibilidad franja : delDia) {
            if (coberturaFin != null && !franja.getHoraInicio().isAfter(coberturaFin)) {
                coberturaFin = franja.getHoraFin().isAfter(coberturaFin) ? franja.getHoraFin() : coberturaFin;
            } else {
                if (coberturaInicio != null && !inicio.isBefore(coberturaInicio) && !fin.isAfter(coberturaFin)) {
                    return true;
                }
                coberturaInicio = franja.getHoraInicio();
                coberturaFin = franja.getHoraFin();
            }
        }
        return coberturaInicio != null && !inicio.isBefore(coberturaInicio) && !fin.isAfter(coberturaFin);
    }

    private String codigoDiaDe(DayOfWeek dia) {
        return switch (dia) {
            case MONDAY -> "L";
            case TUESDAY -> "M";
            case WEDNESDAY -> "W";
            case THURSDAY -> "J";
            case FRIDAY -> "V";
            case SATURDAY -> "S";
            case SUNDAY -> "D";
        };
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
