package com.bienestar.backend.services;

import com.bienestar.backend.dto.AceptarSolicitudDTO;
import com.bienestar.backend.dto.CancelarSolicitudDTO;
import com.bienestar.backend.dto.CompletarSolicitudDTO;
import com.bienestar.backend.dto.ContrapropuestaSolicitudDTO;
import com.bienestar.backend.dto.RechazarSolicitudDTO;
import com.bienestar.backend.dto.SolicitudServicioResponseDTO;
import com.bienestar.backend.entities.Disponibilidad;
import com.bienestar.backend.entities.SolicitudServicio;
import com.bienestar.backend.entities.Usuario;
import com.bienestar.backend.exceptions.AccesoDenegadoException;
import com.bienestar.backend.exceptions.EstadoSolicitudInvalidoException;
import com.bienestar.backend.exceptions.HorarioNoDisponibleException;
import com.bienestar.backend.repositories.DisponibilidadRepository;
import com.bienestar.backend.repositories.PerfilProveedorRepository;
import com.bienestar.backend.repositories.ProveedorRepository;
import com.bienestar.backend.repositories.ServicioRepository;
import com.bienestar.backend.repositories.SolicitudServicioRepository;
import com.bienestar.backend.repositories.UsuarioRepository;
import com.bienestar.backend.services.impl.SolicitudServicioServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SolicitudServicioTransicionesTests {

    private SolicitudServicioRepository solicitudServicioRepository;
    private DisponibilidadRepository disponibilidadRepository;
    private ProveedorRepository proveedorRepository;
    private ServicioRepository servicioRepository;
    private UsuarioRepository usuarioRepository;
    private PerfilProveedorRepository perfilProveedorRepository;
    private ISolicitudServicioService service;

    @BeforeEach
    void setUp() {
        solicitudServicioRepository = mock(SolicitudServicioRepository.class);
        disponibilidadRepository = mock(DisponibilidadRepository.class);
        proveedorRepository = mock(ProveedorRepository.class);
        servicioRepository = mock(ServicioRepository.class);
        usuarioRepository = mock(UsuarioRepository.class);
        perfilProveedorRepository = mock(PerfilProveedorRepository.class);

        when(solicitudServicioRepository.findByIdForUpdate(anyString()))
                .thenAnswer(invocation -> solicitudServicioRepository.findById(invocation.getArgument(0)));
        when(usuarioRepository.findByIdForUpdate(anyString()))
                .thenReturn(Optional.of(Usuario.builder().build()));
        when(solicitudServicioRepository.findByProveedorIdAndEstadoInAndIdNotAndFechaHoraInicioLessThanAndFechaHoraFinGreaterThan(
                anyString(), any(), anyString(), any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenReturn(List.of());
        when(solicitudServicioRepository.existsByProveedorIdAndEstadoInAndIdNotAndFechaHoraInicioLessThanAndFechaHoraFinGreaterThan(
                anyString(), any(), anyString(), any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenReturn(false);
        when(disponibilidadRepository.existsByProveedorIdAndTipoAndFechaInicioLessThanEqualAndFechaFinGreaterThanEqual(
                anyString(), eq("N"), any(LocalDate.class), any(LocalDate.class)))
                .thenReturn(false);
        when(disponibilidadRepository.findByProveedorIdAndTipoAndDiaSemana(anyString(), eq("D"), anyString()))
                .thenAnswer(invocation -> List.of(Disponibilidad.builder()
                        .horaInicio(LocalTime.MIDNIGHT)
                        .horaFin(LocalTime.of(23, 59))
                        .tipo("D")
                        .build()));

        service = new SolicitudServicioServiceImpl(
                solicitudServicioRepository,
                disponibilidadRepository,
                proveedorRepository,
                servicioRepository,
                usuarioRepository,
                perfilProveedorRepository,
                Clock.system(ZoneId.of("America/Bogota"))
        );
    }

    @Test
    void aceptarSolicitudPendientePorProveedorExitoso() {
        SolicitudServicio solicitud = crearSolicitud("sol-1", "cli-1", "prov-1", "Pendiente");
        solicitud.setObservaciones("Preferencia de la cliente");

        when(solicitudServicioRepository.findById("sol-1")).thenReturn(Optional.of(solicitud));
        when(solicitudServicioRepository.findByProveedorIdAndEstadoInAndIdNotAndFechaHoraInicioLessThanAndFechaHoraFinGreaterThan(
                eq("prov-1"), eq(List.of("Aceptada")), eq("sol-1"), any(), any())).thenReturn(List.of());
        when(solicitudServicioRepository.saveAndFlush(any(SolicitudServicio.class))).thenAnswer(i -> i.getArgument(0));

        SolicitudServicioResponseDTO respuesta = service.aceptarSolicitud("sol-1", "prov-1", new AceptarSolicitudDTO());

        assertNotNull(respuesta);
        assertEquals("Aceptada", respuesta.getEstado());
        assertEquals("Preferencia de la cliente", respuesta.getObservaciones());
        assertNotNull(respuesta.getFechaRespuesta());
    }

    @Test
    void aceptarSolicitudContrapropuestaPorClienteExitoso() {
        LocalDateTime nuevaInicio = LocalDate.now().plusDays(4).atTime(10, 0);
        LocalDateTime nuevaFin = nuevaInicio.plusMinutes(60);

        SolicitudServicio solicitud = crearSolicitud("sol-cp", "cli-1", "prov-1", "Contrapropuesta");
        solicitud.setFechaContrapropuestaInicio(nuevaInicio);
        solicitud.setFechaContrapropuestaFin(nuevaFin);

        when(solicitudServicioRepository.findById("sol-cp")).thenReturn(Optional.of(solicitud));
        when(solicitudServicioRepository.findByProveedorIdAndEstadoInAndIdNotAndFechaHoraInicioLessThanAndFechaHoraFinGreaterThan(
                eq("prov-1"), eq(List.of("Aceptada")), eq("sol-cp"), any(), any())).thenReturn(List.of());
        when(solicitudServicioRepository.saveAndFlush(any(SolicitudServicio.class))).thenAnswer(i -> i.getArgument(0));

        SolicitudServicioResponseDTO respuesta = service.aceptarSolicitud("sol-cp", "cli-1", null);

        assertNotNull(respuesta);
        assertEquals("Aceptada", respuesta.getEstado());
        assertEquals(nuevaInicio, respuesta.getFechaHoraInicio());
        assertEquals(nuevaFin, respuesta.getFechaHoraFin());
        assertNotNull(respuesta.getFechaRespuesta());
    }

    @Test
    void aceptarSolicitudRechazaSiNoEsProveedorAutorizado() {
        SolicitudServicio solicitud = crearSolicitud("sol-1", "cli-1", "prov-1", "Pendiente");
        when(solicitudServicioRepository.findById("sol-1")).thenReturn(Optional.of(solicitud));

        assertThrows(AccesoDenegadoException.class, () -> service.aceptarSolicitud("sol-1", "otro-prov", null));
    }

    @Test
    void aceptarSolicitudContrapropuestaRechazaSiNoEsClienteAutorizado() {
        SolicitudServicio solicitud = crearSolicitud("sol-cp", "cli-1", "prov-1", "Contrapropuesta");
        when(solicitudServicioRepository.findById("sol-cp")).thenReturn(Optional.of(solicitud));

        assertThrows(AccesoDenegadoException.class, () -> service.aceptarSolicitud("sol-cp", "otro-cli", null));
    }

    @Test
    void aceptarSolicitudRechazaSiProveedorYaTieneOtraAceptadaEnHorario() {
        SolicitudServicio solicitud = crearSolicitud("sol-1", "cli-1", "prov-1", "Pendiente");

        when(solicitudServicioRepository.findById("sol-1")).thenReturn(Optional.of(solicitud));
        when(solicitudServicioRepository.findByProveedorIdAndEstadoInAndIdNotAndFechaHoraInicioLessThanAndFechaHoraFinGreaterThan(
                eq("prov-1"), eq(List.of("Aceptada")), eq("sol-1"), any(), any()))
                .thenReturn(List.of(crearSolicitud("reserva-1", "cli-2", "prov-1", "Aceptada")));

        assertThrows(HorarioNoDisponibleException.class, () -> service.aceptarSolicitud("sol-1", "prov-1", null));
    }

    @Test
    void aceptarSolicitudRechazaSiEstadoInvalido() {
        SolicitudServicio solicitud = crearSolicitud("sol-1", "cli-1", "prov-1", "Cancelada");
        when(solicitudServicioRepository.findById("sol-1")).thenReturn(Optional.of(solicitud));

        assertThrows(EstadoSolicitudInvalidoException.class, () -> service.aceptarSolicitud("sol-1", "prov-1", null));
    }

    @Test
    void aceptarSolicitudRechazaHorarioFueraDeDisponibilidadDelProveedor() {
        SolicitudServicio solicitud = crearSolicitud("sol-fuera-disponibilidad", "cli-1", "prov-1", "Pendiente");
        when(solicitudServicioRepository.findById("sol-fuera-disponibilidad")).thenReturn(Optional.of(solicitud));
        when(disponibilidadRepository.findByProveedorIdAndTipoAndDiaSemana(eq("prov-1"), eq("D"), anyString()))
                .thenReturn(List.of(Disponibilidad.builder()
                        .horaInicio(LocalTime.NOON)
                        .horaFin(LocalTime.of(13, 0))
                        .tipo("D")
                        .build()));

        assertThrows(HorarioNoDisponibleException.class,
                () -> service.aceptarSolicitud("sol-fuera-disponibilidad", "prov-1", null));
    }

    @Test
    void rechazarSolicitudPendientePorProveedorExitoso() {
        SolicitudServicio solicitud = crearSolicitud("sol-1", "cli-1", "prov-1", "Pendiente");
        when(solicitudServicioRepository.findById("sol-1")).thenReturn(Optional.of(solicitud));
        when(solicitudServicioRepository.saveAndFlush(any(SolicitudServicio.class))).thenAnswer(i -> i.getArgument(0));

        SolicitudServicioResponseDTO respuesta = service.rechazarSolicitud("sol-1", "prov-1", new RechazarSolicitudDTO("No disponible ese día"));

        assertNotNull(respuesta);
        assertEquals("Rechazada", respuesta.getEstado());
        assertEquals("No disponible ese día", respuesta.getMotivoRechazo());
        assertNotNull(respuesta.getFechaRespuesta());
    }

    @Test
    void rechazarSolicitudFallaSiMotivoVacio() {
        when(solicitudServicioRepository.findByIdForUpdate("sol-1")).thenReturn(Optional.of(crearSolicitud("sol-1", "cli-1", "prov-1", "Pendiente")));
        assertThrows(IllegalArgumentException.class, () -> service.rechazarSolicitud("sol-1", "prov-1", new RechazarSolicitudDTO("   ")));
    }

    @Test
    void rechazarSolicitudRechazaSiNoEsUsuarioAutorizado() {
        SolicitudServicio solicitud = crearSolicitud("sol-1", "cli-1", "prov-1", "Pendiente");
        when(solicitudServicioRepository.findById("sol-1")).thenReturn(Optional.of(solicitud));

        assertThrows(AccesoDenegadoException.class, () -> service.rechazarSolicitud("sol-1", "ajeno", new RechazarSolicitudDTO("Motivo")));
    }

    @Test
    void rechazarSolicitudSugeridaNoPermiteQueProveedorRechaceContrapropuesta() {
        SolicitudServicio solicitud = crearSolicitud("sol-sugerida", "cli-1", "prov-1", "Sugerida");
        when(solicitudServicioRepository.findById("sol-sugerida")).thenReturn(Optional.of(solicitud));

        assertThrows(AccesoDenegadoException.class,
                () -> service.rechazarSolicitud("sol-sugerida", "prov-1", new RechazarSolicitudDTO("Motivo")));
    }

    @Test
    void proponerContrapropuestaPorProveedorExitoso() {
        SolicitudServicio solicitud = crearSolicitud("sol-1", "cli-1", "prov-1", "Pendiente");
        when(solicitudServicioRepository.findById("sol-1")).thenReturn(Optional.of(solicitud));
        when(solicitudServicioRepository.saveAndFlush(any(SolicitudServicio.class))).thenAnswer(i -> i.getArgument(0));

        LocalDate fecha = LocalDate.now().plusDays(5);
        LocalDateTime nuevaHora = fecha.atTime(10, 0);

        when(disponibilidadRepository.existsByProveedorIdAndTipoAndFechaInicioLessThanEqualAndFechaFinGreaterThanEqual(
                eq("prov-1"), eq("N"), eq(fecha), eq(fecha))).thenReturn(false);

        String diaCodigo = switch (fecha.getDayOfWeek().getValue()) {
            case 1 -> "L"; case 2 -> "M"; case 3 -> "W"; case 4 -> "J"; case 5 -> "V"; case 6 -> "S"; default -> "D";
        };
        Disponibilidad franja = Disponibilidad.builder()
                .proveedorId("prov-1")
                .diaSemana(diaCodigo)
                .horaInicio(LocalTime.of(8, 0))
                .horaFin(LocalTime.of(18, 0))
                .tipo("D")
                .build();
        when(disponibilidadRepository.findByProveedorIdAndTipoAndDiaSemana(eq("prov-1"), eq("D"), eq(diaCodigo)))
                .thenReturn(List.of(franja));

        ContrapropuestaSolicitudDTO request = new ContrapropuestaSolicitudDTO(nuevaHora, "Propongo este nuevo horario");
        SolicitudServicioResponseDTO respuesta = service.proponerContrapropuesta("sol-1", "prov-1", request);

        assertNotNull(respuesta);
        assertEquals("Sugerida", respuesta.getEstado());
        assertEquals(nuevaHora, respuesta.getFechaContrapropuestaInicio());
        assertEquals("Propongo este nuevo horario", respuesta.getNotaContrapropuesta());
        assertNotNull(respuesta.getFechaRespuesta());
        verify(solicitudServicioRepository, times(2))
                .existsByProveedorIdAndEstadoInAndIdNotAndFechaHoraInicioLessThanAndFechaHoraFinGreaterThan(
                        eq("prov-1"),
                        eq(Set.of("Aceptada")),
                        eq("sol-1"),
                        any(LocalDateTime.class),
                        any(LocalDateTime.class)
                );
    }

    @Test
    void proponerContrapropuestaFallaSiEstadoNoEsPendiente() {
        SolicitudServicio solicitud = crearSolicitud("sol-1", "cli-1", "prov-1", "Aceptada");
        when(solicitudServicioRepository.findById("sol-1")).thenReturn(Optional.of(solicitud));

        ContrapropuestaSolicitudDTO request = new ContrapropuestaSolicitudDTO(LocalDateTime.now().plusDays(3).withHour(10).withMinute(0), "Nota");
        assertThrows(EstadoSolicitudInvalidoException.class, () -> service.proponerContrapropuesta("sol-1", "prov-1", request));
    }

    @Test
    void proponerContrapropuestaRechazaHorarioFueraDeDisponibilidad() {
        SolicitudServicio solicitud = crearSolicitud("sol-propuesta-fuera", "cli-1", "prov-1", "Pendiente");
        when(solicitudServicioRepository.findById("sol-propuesta-fuera")).thenReturn(Optional.of(solicitud));
        when(disponibilidadRepository.findByProveedorIdAndTipoAndDiaSemana(eq("prov-1"), eq("D"), anyString()))
                .thenReturn(List.of(Disponibilidad.builder()
                        .horaInicio(LocalTime.of(8, 0))
                        .horaFin(LocalTime.of(9, 0))
                        .tipo("D")
                        .build()));

        LocalDateTime propuesta = LocalDate.now().plusDays(5).atTime(10, 0);
        assertThrows(HorarioNoDisponibleException.class,
                () -> service.proponerContrapropuesta("sol-propuesta-fuera", "prov-1",
                        new ContrapropuestaSolicitudDTO(propuesta, null)));
    }

    @Test
    void proponerContrapropuestaRechazaElHorarioOriginal() {
        SolicitudServicio solicitud = crearSolicitud("sol-mismo-horario", "cli-1", "prov-1", "Pendiente");
        when(solicitudServicioRepository.findById("sol-mismo-horario")).thenReturn(Optional.of(solicitud));

        assertThrows(IllegalArgumentException.class,
                () -> service.proponerContrapropuesta("sol-mismo-horario", "prov-1",
                        new ContrapropuestaSolicitudDTO(solicitud.getFechaHoraInicio(), null)));
    }

    @Test
    void cancelarSolicitudPorClienteExitoso() {
        SolicitudServicio solicitud = crearSolicitud("sol-1", "cli-1", "prov-1", "Aceptada");
        when(solicitudServicioRepository.findById("sol-1")).thenReturn(Optional.of(solicitud));
        when(solicitudServicioRepository.saveAndFlush(any(SolicitudServicio.class))).thenAnswer(i -> i.getArgument(0));

        SolicitudServicioResponseDTO respuesta = service.cancelarSolicitud("sol-1", "cli-1", new CancelarSolicitudDTO("Emergencia laboral"));

        assertNotNull(respuesta);
        assertEquals("Cancelada", respuesta.getEstado());
        assertEquals("CLIENTE", respuesta.getCanceladoPor());
        assertEquals("Emergencia laboral", respuesta.getMotivoCancelacion());
        assertNotNull(respuesta.getFechaCancelacion());
        assertNotNull(respuesta.getFechaUltimaActualizacion());
    }

    @Test
    void cancelarSolicitudClienteDesdePendienteExitoso() {
        SolicitudServicio solicitud = crearSolicitud("sol-1", "cli-1", "prov-1", "Pendiente");
        when(solicitudServicioRepository.findById("sol-1")).thenReturn(Optional.of(solicitud));
        when(solicitudServicioRepository.saveAndFlush(any(SolicitudServicio.class))).thenAnswer(i -> i.getArgument(0));

        SolicitudServicioResponseDTO respuesta = service.cancelarSolicitud("sol-1", "cli-1", new CancelarSolicitudDTO("Ya no requiero el servicio"));

        assertNotNull(respuesta);
        assertEquals("Cancelada", respuesta.getEstado());
        assertEquals("CLIENTE", respuesta.getCanceladoPor());
        assertEquals("Ya no requiero el servicio", respuesta.getMotivoCancelacion());
        assertNotNull(respuesta.getFechaCancelacion());
    }

    @Test
    void cancelarSolicitudClienteDesdeContrapropuestaExitoso() {
        SolicitudServicio solicitud = crearSolicitud("sol-1", "cli-1", "prov-1", "Contrapropuesta");
        when(solicitudServicioRepository.findById("sol-1")).thenReturn(Optional.of(solicitud));
        when(solicitudServicioRepository.saveAndFlush(any(SolicitudServicio.class))).thenAnswer(i -> i.getArgument(0));

        SolicitudServicioResponseDTO respuesta = service.cancelarSolicitud("sol-1", "cli-1", new CancelarSolicitudDTO("El nuevo horario propuesto no me sirve"));

        assertNotNull(respuesta);
        assertEquals("Cancelada", respuesta.getEstado());
        assertEquals("CLIENTE", respuesta.getCanceladoPor());
        assertEquals("El nuevo horario propuesto no me sirve", respuesta.getMotivoCancelacion());
        assertNotNull(respuesta.getFechaCancelacion());
    }

    @Test
    void cancelarSolicitudPorProveedorFallaEnPendiente() {
        SolicitudServicio solicitud = crearSolicitud("sol-1", "cli-1", "prov-1", "Pendiente");
        when(solicitudServicioRepository.findById("sol-1")).thenReturn(Optional.of(solicitud));
        when(solicitudServicioRepository.saveAndFlush(any(SolicitudServicio.class))).thenAnswer(i -> i.getArgument(0));

        // El proveedor no debe poder cancelar una solicitud en estado 'Pendiente'
        assertThrows(EstadoSolicitudInvalidoException.class, () ->
                service.cancelarSolicitud("sol-1", "prov-1", new CancelarSolicitudDTO("Imprevisto operativo")));
    }

    @Test
    void cancelarSolicitudProveedorDesdeAceptadaExitoso() {
        SolicitudServicio solicitud = crearSolicitud("sol-1", "cli-1", "prov-1", "Aceptada");
        when(solicitudServicioRepository.findById("sol-1")).thenReturn(Optional.of(solicitud));
        when(solicitudServicioRepository.saveAndFlush(any(SolicitudServicio.class))).thenAnswer(i -> i.getArgument(0));

        SolicitudServicioResponseDTO respuesta = service.cancelarSolicitud("sol-1", "prov-1", new CancelarSolicitudDTO("Calamidad doméstica de fuerza mayor"));

        assertNotNull(respuesta);
        assertEquals("Cancelada", respuesta.getEstado());
        assertEquals("PROVEEDOR", respuesta.getCanceladoPor());
        assertEquals("Calamidad doméstica de fuerza mayor", respuesta.getMotivoCancelacion());
        assertNotNull(respuesta.getFechaCancelacion());
    }

    @Test
    void cancelarSolicitudFallaSiMotivoEsNulo() {
        SolicitudServicio solicitud = crearSolicitud("sol-1", "cli-1", "prov-1", "Aceptada");
        when(solicitudServicioRepository.findById("sol-1")).thenReturn(Optional.of(solicitud));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> service.cancelarSolicitud("sol-1", "cli-1", null));
        assertEquals("El motivo de cancelación es obligatorio", ex.getMessage());
    }

    @Test
    void cancelarSolicitudFallaSiMotivoEstaVacio() {
        SolicitudServicio solicitud = crearSolicitud("sol-1", "cli-1", "prov-1", "Aceptada");
        when(solicitudServicioRepository.findById("sol-1")).thenReturn(Optional.of(solicitud));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> service.cancelarSolicitud("sol-1", "cli-1", new CancelarSolicitudDTO("")));
        assertEquals("El motivo de cancelación es obligatorio", ex.getMessage());
    }

    @Test
    void cancelarSolicitudFallaSiMotivoSoloEspacios() {
        SolicitudServicio solicitud = crearSolicitud("sol-1", "cli-1", "prov-1", "Aceptada");
        when(solicitudServicioRepository.findById("sol-1")).thenReturn(Optional.of(solicitud));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> service.cancelarSolicitud("sol-1", "cli-1", new CancelarSolicitudDTO("   ")));
        assertEquals("El motivo de cancelación es obligatorio", ex.getMessage());
    }

    @Test
    void cancelarSolicitudFallaSiMotivoSupera255Caracteres() {
        SolicitudServicio solicitud = crearSolicitud("sol-1", "cli-1", "prov-1", "Aceptada");
        when(solicitudServicioRepository.findById("sol-1")).thenReturn(Optional.of(solicitud));

        String motivoLargo = "A".repeat(256);
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> service.cancelarSolicitud("sol-1", "cli-1", new CancelarSolicitudDTO(motivoLargo)));
        assertEquals("El motivo de cancelación no puede superar los 255 caracteres", ex.getMessage());
    }

    @Test
    void cancelarSolicitudFallaSiUsuarioNoAutorizado() {
        SolicitudServicio solicitud = crearSolicitud("sol-1", "cli-1", "prov-1", "Aceptada");
        when(solicitudServicioRepository.findById("sol-1")).thenReturn(Optional.of(solicitud));

        assertThrows(AccesoDenegadoException.class,
                () -> service.cancelarSolicitud("sol-1", "intruso-1", new CancelarSolicitudDTO("Motivo válido")));
    }

    @Test
    void cancelarSolicitudFallaSiEstadoYaFinalizado() {
        SolicitudServicio solicitud = crearSolicitud("sol-1", "cli-1", "prov-1", "Completada");
        when(solicitudServicioRepository.findById("sol-1")).thenReturn(Optional.of(solicitud));

        assertThrows(EstadoSolicitudInvalidoException.class,
                () -> service.cancelarSolicitud("sol-1", "cli-1", new CancelarSolicitudDTO("Motivo válido")));
    }

    @Test
    void cancelarSolicitudFallaSiYaEstaCancelada() {
        SolicitudServicio solicitud = crearSolicitud("sol-1", "cli-1", "prov-1", "Cancelada");
        when(solicitudServicioRepository.findById("sol-1")).thenReturn(Optional.of(solicitud));

        assertThrows(EstadoSolicitudInvalidoException.class,
                () -> service.cancelarSolicitud("sol-1", "cli-1", new CancelarSolicitudDTO("Intento duplicado")));
    }

    @Test
    void completarSolicitudAceptadaPorProveedorExitoso() {
        SolicitudServicio solicitud = crearSolicitud("sol-1", "cli-1", "prov-1", "Aceptada");
        solicitud.setFechaHoraInicio(LocalDateTime.now().minusHours(2));
        when(solicitudServicioRepository.findById("sol-1")).thenReturn(Optional.of(solicitud));
        when(solicitudServicioRepository.saveAndFlush(any(SolicitudServicio.class))).thenAnswer(i -> i.getArgument(0));

        SolicitudServicioResponseDTO respuesta = service.completarSolicitud("sol-1", "prov-1", new CompletarSolicitudDTO("Excelente servicio"));

        assertNotNull(respuesta);
        assertEquals("Completada", respuesta.getEstado());
        assertNotNull(respuesta.getFechaCompletada());
        assertEquals("Excelente servicio", respuesta.getObservacionesCierre());
    }

    @Test
    void completarSolicitudFallaSiEstadoNoEsAceptada() {
        SolicitudServicio solicitud = crearSolicitud("sol-1", "cli-1", "prov-1", "Pendiente");
        when(solicitudServicioRepository.findById("sol-1")).thenReturn(Optional.of(solicitud));

        assertThrows(EstadoSolicitudInvalidoException.class, () -> service.completarSolicitud("sol-1", "prov-1", null));
    }

    private SolicitudServicio crearSolicitud(String id, String clienteId, String proveedorId, String estado) {
        LocalDateTime inicio = LocalDate.now().plusDays(2).atTime(9, 0);
        return SolicitudServicio.builder()
                .id(id)
                .clienteId(clienteId)
                .proveedorId(proveedorId)
                .servicioId("serv-1")
                .servicioNombre("Limpieza Facial")
                .servicioPrecio(new BigDecimal("75000.00"))
                .servicioDuracionMinutos(60)
                .fechaHoraInicio(inicio)
                .fechaHoraFin(inicio.plusMinutes(60))
                .direccionAtencion("Calle 10 # 5-20")
                .barrio("Granada")
                .estado(estado)
                .fechaCreacion(LocalDateTime.now())
                .fechaUltimaActualizacion(LocalDateTime.now())
                .version(0L)
                .build();
    }

    @Test
    void noPermiteCompletarUnaCitaFuturaNiCancelarUnaAceptadaQueYaPaso() {
        SolicitudServicio futura = crearSolicitud("sol-fut", "cli-1", "prov-1", "Aceptada");
        futura.setFechaHoraInicio(LocalDateTime.now().plusDays(3));
        when(solicitudServicioRepository.findByIdForUpdate("sol-fut")).thenReturn(Optional.of(futura));
        assertThrows(EstadoSolicitudInvalidoException.class,
                () -> service.completarSolicitud("sol-fut", "prov-1", new CompletarSolicitudDTO("nota")));

        SolicitudServicio pasada = crearSolicitud("sol-pas", "cli-1", "prov-1", "Aceptada");
        pasada.setFechaHoraInicio(LocalDateTime.now().minusDays(7));
        when(solicitudServicioRepository.findByIdForUpdate("sol-pas")).thenReturn(Optional.of(pasada));
        assertThrows(EstadoSolicitudInvalidoException.class,
                () -> service.cancelarSolicitud("sol-pas", "cli-1", new CancelarSolicitudDTO("Ya no la necesito")));
    }

    @Test
    void elClienteRechazaUnaSugeridaPorCualquieraDeLasDosRutasSinMotivoObligatorio() {
        SolicitudServicio sugerida = crearSolicitud("sol-sug", "cli-1", "prov-1", "Sugerida");
        when(solicitudServicioRepository.findByIdForUpdate("sol-sug")).thenReturn(Optional.of(sugerida));
        when(solicitudServicioRepository.saveAndFlush(any(SolicitudServicio.class))).thenAnswer(i -> i.getArgument(0));

        SolicitudServicioResponseDTO respuesta = service.rechazarSolicitud("sol-sug", "cli-1", new RechazarSolicitudDTO("  "));

        assertEquals("Cancelada", respuesta.getEstado());
        assertEquals("CLIENTE", respuesta.getCanceladoPor());
    }
}
