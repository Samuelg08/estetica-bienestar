package com.bienestar.backend.services;

import java.time.ZoneId;
import java.time.Clock;
import com.bienestar.backend.dto.RechazarContrapropuestaDTO;
import com.bienestar.backend.dto.SolicitudServicioResponseDTO;
import com.bienestar.backend.entities.Disponibilidad;
import com.bienestar.backend.entities.RolUsuario;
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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RespuestaContrapropuestaServiceTests {

    private SolicitudServicioRepository solicitudServicioRepository;
    private DisponibilidadRepository disponibilidadRepository;
    private UsuarioRepository usuarioRepository;
    private ISolicitudServicioService service;

    @BeforeEach
    void setUp() {
        solicitudServicioRepository = mock(SolicitudServicioRepository.class);
        disponibilidadRepository = mock(DisponibilidadRepository.class);
        ProveedorRepository proveedorRepository = mock(ProveedorRepository.class);
        ServicioRepository servicioRepository = mock(ServicioRepository.class);
        usuarioRepository = mock(UsuarioRepository.class);
        PerfilProveedorRepository perfilProveedorRepository = mock(PerfilProveedorRepository.class);

        when(solicitudServicioRepository.findByIdForUpdate(anyString()))
                .thenAnswer(invocation -> solicitudServicioRepository.findById(invocation.getArgument(0)));
        when(usuarioRepository.findByIdForUpdate("prov-1"))
                .thenReturn(Optional.of(Usuario.builder().id("prov-1").rol(RolUsuario.PROVEEDOR).build()));
        when(disponibilidadRepository.existsByProveedorIdAndTipoAndFechaInicioLessThanEqualAndFechaFinGreaterThanEqual(
                anyString(), eq("N"), any(LocalDate.class), any(LocalDate.class)))
                .thenReturn(false);
        when(disponibilidadRepository.findByProveedorIdAndTipoAndDiaSemana(anyString(), eq("D"), anyString()))
                .thenReturn(List.of(Disponibilidad.builder()
                        .horaInicio(LocalTime.of(8, 0))
                        .horaFin(LocalTime.of(18, 0))
                        .tipo("D")
                        .build()));
        when(solicitudServicioRepository.findByProveedorIdAndEstadoInAndIdNotAndFechaHoraInicioLessThanAndFechaHoraFinGreaterThan(
                anyString(), any(), anyString(), any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenReturn(List.of());
        when(solicitudServicioRepository.saveAndFlush(any(SolicitudServicio.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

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
    void aceptarContrapropuestaDisponibleSinSolapamientoConfirmaReservaYCalculaPeriodo() {
        LocalDateTime fechaSugerida = LocalDate.now().plusDays(4).atTime(14, 0);
        SolicitudServicio solicitud = crearSolicitudSugerida("sol-1", "cli-1", "prov-1", 90, fechaSugerida);
        LocalDateTime actualizacionPrevia = solicitud.getFechaUltimaActualizacion();

        when(solicitudServicioRepository.findById("sol-1")).thenReturn(Optional.of(solicitud));

        SolicitudServicioResponseDTO respuesta = service.aceptarContrapropuesta("sol-1", "cli-1");

        assertNotNull(respuesta);
        assertEquals("Aceptada", respuesta.getEstado());
        assertEquals(fechaSugerida, respuesta.getFechaHoraInicio());
        assertEquals(fechaSugerida.plusMinutes(90), respuesta.getFechaHoraFin());
        assertTrue(!respuesta.getFechaUltimaActualizacion().isBefore(actualizacionPrevia));
    }

    @Test
    void aceptarContrapropuestaFallaSiHorarioDejoDeEstarDisponiblePorFranja() {
        LocalDateTime fechaSugerida = LocalDate.now().plusDays(4).atTime(14, 0);
        SolicitudServicio solicitud = crearSolicitudSugerida("sol-1", "cli-1", "prov-1", 60, fechaSugerida);

        when(solicitudServicioRepository.findById("sol-1")).thenReturn(Optional.of(solicitud));
        when(disponibilidadRepository.findByProveedorIdAndTipoAndDiaSemana(eq("prov-1"), eq("D"), anyString()))
                .thenReturn(List.of());

        HorarioNoDisponibleException ex = assertThrows(
                HorarioNoDisponibleException.class,
                () -> service.aceptarContrapropuesta("sol-1", "cli-1")
        );

        assertTrue(ex.getMessage().contains("no se encuentra disponible"));
        assertEquals("Sugerida", solicitud.getEstado());
        verify(solicitudServicioRepository, never()).saveAndFlush(any());
    }

    @Test
    void aceptarContrapropuestaFallaSiProveedorBloqueoFecha() {
        LocalDateTime fechaSugerida = LocalDate.now().plusDays(4).atTime(14, 0);
        SolicitudServicio solicitud = crearSolicitudSugerida("sol-1", "cli-1", "prov-1", 60, fechaSugerida);

        when(solicitudServicioRepository.findById("sol-1")).thenReturn(Optional.of(solicitud));
        when(disponibilidadRepository.existsByProveedorIdAndTipoAndFechaInicioLessThanEqualAndFechaFinGreaterThanEqual(
                eq("prov-1"), eq("N"), eq(fechaSugerida.toLocalDate()), eq(fechaSugerida.toLocalDate())))
                .thenReturn(true);

        HorarioNoDisponibleException ex = assertThrows(
                HorarioNoDisponibleException.class,
                () -> service.aceptarContrapropuesta("sol-1", "cli-1")
        );

        assertTrue(ex.getMessage().contains("no se encuentra disponible"));
        assertEquals("Sugerida", solicitud.getEstado());
        verify(solicitudServicioRepository, never()).saveAndFlush(any());
    }

    @Test
    void aceptarContrapropuestaFallaSiExisteSolapamientoConReservaAceptada() {
        LocalDateTime fechaSugerida = LocalDate.now().plusDays(4).atTime(14, 0);
        SolicitudServicio solicitud = crearSolicitudSugerida("sol-1", "cli-1", "prov-1", 60, fechaSugerida);
        SolicitudServicio reservaExistente = crearSolicitudSugerida("sol-otra", "cli-2", "prov-1", 60, fechaSugerida);
        reservaExistente.setEstado("Aceptada");

        when(solicitudServicioRepository.findById("sol-1")).thenReturn(Optional.of(solicitud));
        when(solicitudServicioRepository.findByProveedorIdAndEstadoInAndIdNotAndFechaHoraInicioLessThanAndFechaHoraFinGreaterThan(
                eq("prov-1"), eq(List.of("Aceptada")), eq("sol-1"), any(), any()))
                .thenReturn(List.of(reservaExistente));

        HorarioNoDisponibleException ex = assertThrows(
                HorarioNoDisponibleException.class,
                () -> service.aceptarContrapropuesta("sol-1", "cli-1")
        );

        assertTrue(ex.getMessage().contains("conflicto con otra reserva aceptada"));
        assertEquals("Sugerida", solicitud.getEstado());
        verify(solicitudServicioRepository, never()).saveAndFlush(any());
    }

    @Test
    void rechazarContrapropuestaSinMotivoCambiaEstadoACancelada() {
        LocalDateTime fechaSugerida = LocalDate.now().plusDays(4).atTime(14, 0);
        SolicitudServicio solicitud = crearSolicitudSugerida("sol-1", "cli-1", "prov-1", 60, fechaSugerida);
        LocalDateTime actualizacionPrevia = solicitud.getFechaUltimaActualizacion();

        when(solicitudServicioRepository.findById("sol-1")).thenReturn(Optional.of(solicitud));

        SolicitudServicioResponseDTO respuesta = service.rechazarContrapropuesta("sol-1", "cli-1", null);

        assertEquals("Cancelada", respuesta.getEstado());
        assertEquals("CLIENTE", respuesta.getCanceladoPor());
        assertEquals("Contrapropuesta rechazada por el cliente", respuesta.getMotivoCancelacion());
        assertNotNull(respuesta.getFechaCancelacion());
        assertTrue(!respuesta.getFechaUltimaActualizacion().isBefore(actualizacionPrevia));
    }

    @Test
    void rechazarContrapropuestaConMotivoOpcionalRegistraMotivoYCancela() {
        LocalDateTime fechaSugerida = LocalDate.now().plusDays(4).atTime(14, 0);
        SolicitudServicio solicitud = crearSolicitudSugerida("sol-1", "cli-1", "prov-1", 60, fechaSugerida);

        when(solicitudServicioRepository.findById("sol-1")).thenReturn(Optional.of(solicitud));

        SolicitudServicioResponseDTO respuesta = service.rechazarContrapropuesta(
                "sol-1",
                "cli-1",
                new RechazarContrapropuestaDTO("No puedo en ese horario")
        );

        assertEquals("Cancelada", respuesta.getEstado());
        assertEquals("No puedo en ese horario", respuesta.getMotivoCancelacion());
    }

    @Test
    void consultarDetallePosteriorARespuestaExponeEstadoYFechasPrincipales() {
        LocalDateTime fechaSugerida = LocalDate.now().plusDays(4).atTime(14, 0);
        SolicitudServicio solicitud = crearSolicitudSugerida("sol-1", "cli-1", "prov-1", 60, fechaSugerida);

        when(usuarioRepository.findById("cli-1"))
                .thenReturn(Optional.of(Usuario.builder().id("cli-1").rol(RolUsuario.CLIENTE).build()));
        when(solicitudServicioRepository.findById("sol-1")).thenReturn(Optional.of(solicitud));

        service.aceptarContrapropuesta("sol-1", "cli-1");
        SolicitudServicioResponseDTO detalle = service.consultarDetalleSolicitud("sol-1", "cli-1");

        assertEquals("Aceptada", detalle.getEstado());
        assertNotNull(detalle.getFechaCreacion());
        assertNotNull(detalle.getFechaUltimaActualizacion());
    }

    @Test
    void otroClienteNoPuedeAceptarNiRechazarContrapropuestaAjena() {
        LocalDateTime fechaSugerida = LocalDate.now().plusDays(4).atTime(14, 0);
        SolicitudServicio solicitud = crearSolicitudSugerida("sol-1", "cli-1", "prov-1", 60, fechaSugerida);

        when(solicitudServicioRepository.findById("sol-1")).thenReturn(Optional.of(solicitud));

        assertThrows(AccesoDenegadoException.class, () -> service.aceptarContrapropuesta("sol-1", "cli-otro"));
        assertThrows(AccesoDenegadoException.class, () -> service.rechazarContrapropuesta("sol-1", "cli-otro", null));
        assertEquals("Sugerida", solicitud.getEstado());
        verify(solicitudServicioRepository, never()).saveAndFlush(any());
    }

    @ParameterizedTest
    @ValueSource(strings = {"Pendiente", "Aceptada", "Rechazada", "Cancelada", "Completada"})
    void noPermiteResponderContrapropuestaSiEstadoNoEsSugerida(String estadoActual) {
        LocalDateTime fechaSugerida = LocalDate.now().plusDays(4).atTime(14, 0);
        SolicitudServicio solicitud = crearSolicitudSugerida("sol-1", "cli-1", "prov-1", 60, fechaSugerida);
        solicitud.setEstado(estadoActual);

        when(solicitudServicioRepository.findById("sol-1")).thenReturn(Optional.of(solicitud));

        EstadoSolicitudInvalidoException exAceptar = assertThrows(
                EstadoSolicitudInvalidoException.class,
                () -> service.aceptarContrapropuesta("sol-1", "cli-1")
        );
        EstadoSolicitudInvalidoException exRechazar = assertThrows(
                EstadoSolicitudInvalidoException.class,
                () -> service.rechazarContrapropuesta("sol-1", "cli-1", null)
        );

        assertTrue(exAceptar.getMessage().contains("Sugerida"));
        assertTrue(exRechazar.getMessage().contains("Sugerida"));
        assertEquals(estadoActual, solicitud.getEstado());
        verify(solicitudServicioRepository, never()).saveAndFlush(any());
    }

    private SolicitudServicio crearSolicitudSugerida(
            String id,
            String clienteId,
            String proveedorId,
            int duracionMinutos,
            LocalDateTime fechaSugerida
    ) {
        LocalDateTime inicioOriginal = LocalDate.now().plusDays(3).atTime(9, 0);
        LocalDateTime creacion = LocalDateTime.now().minusHours(2);
        return SolicitudServicio.builder()
                .id(id)
                .clienteId(clienteId)
                .proveedorId(proveedorId)
                .servicioId("serv-1")
                .servicioNombre("Masaje Relajante")
                .servicioPrecio(new BigDecimal("95000.00"))
                .servicioDuracionMinutos(duracionMinutos)
                .fechaHoraInicio(inicioOriginal)
                .fechaHoraFin(inicioOriginal.plusMinutes(duracionMinutos))
                .fechaContrapropuestaInicio(fechaSugerida)
                .fechaContrapropuestaFin(fechaSugerida.plusMinutes(duracionMinutos))
                .direccionAtencion("Calle 5 # 38 - 25")
                .barrio("Tequendama")
                .estado("Sugerida")
                .fechaCreacion(creacion)
                .fechaUltimaActualizacion(creacion.plusMinutes(10))
                .version(0L)
                .build();
    }
}
