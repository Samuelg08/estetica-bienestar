package com.bienestar.backend.services;

import java.time.ZoneId;
import java.time.Clock;
import com.bienestar.backend.dto.CompletarSolicitudDTO;
import com.bienestar.backend.dto.SolicitudProveedorResponseDTO;
import com.bienestar.backend.dto.SolicitudServicioResponseDTO;
import com.bienestar.backend.entities.RolUsuario;
import com.bienestar.backend.entities.SolicitudServicio;
import com.bienestar.backend.entities.Usuario;
import com.bienestar.backend.exceptions.AccesoDenegadoException;
import com.bienestar.backend.exceptions.EstadoSolicitudInvalidoException;
import com.bienestar.backend.repositories.DisponibilidadRepository;
import com.bienestar.backend.repositories.PerfilProveedorRepository;
import com.bienestar.backend.repositories.ProveedorRepository;
import com.bienestar.backend.repositories.ServicioRepository;
import com.bienestar.backend.repositories.SolicitudServicioRepository;
import com.bienestar.backend.repositories.UsuarioRepository;
import com.bienestar.backend.services.impl.SolicitudProveedorServiceImpl;
import com.bienestar.backend.services.impl.SolicitudServicioServiceImpl;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class FinalizacionServicioServiceTests {

    private SolicitudServicioRepository solicitudServicioRepository;
    private UsuarioRepository usuarioRepository;
    private ISolicitudServicioService solicitudServicioService;
    private ISolicitudProveedorService solicitudProveedorService;

    @BeforeEach
    void setUp() {
        solicitudServicioRepository = mock(SolicitudServicioRepository.class);
        DisponibilidadRepository disponibilidadRepository = mock(DisponibilidadRepository.class);
        ProveedorRepository proveedorRepository = mock(ProveedorRepository.class);
        ServicioRepository servicioRepository = mock(ServicioRepository.class);
        usuarioRepository = mock(UsuarioRepository.class);
        PerfilProveedorRepository perfilProveedorRepository = mock(PerfilProveedorRepository.class);

        when(solicitudServicioRepository.findByIdForUpdate(anyString()))
                .thenAnswer(invocation -> solicitudServicioRepository.findById(invocation.getArgument(0)));
        when(solicitudServicioRepository.saveAndFlush(any(SolicitudServicio.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        solicitudServicioService = new SolicitudServicioServiceImpl(
                solicitudServicioRepository,
                disponibilidadRepository,
                proveedorRepository,
                servicioRepository,
                usuarioRepository,
                perfilProveedorRepository,
                Clock.system(ZoneId.of("America/Bogota"))
        );
        solicitudProveedorService = new SolicitudProveedorServiceImpl(
                solicitudServicioRepository,
                usuarioRepository
        );
    }

    @Test
    void completarReservaAceptadaPorProveedorAsignadoCambiaACompletadaYActualizaFechas() {
        SolicitudServicio reserva = crearReserva("sol-1", "cli-1", "prov-1", "Aceptada");
        LocalDateTime actualizacionPrevia = reserva.getFechaUltimaActualizacion();

        when(solicitudServicioRepository.findById("sol-1")).thenReturn(Optional.of(reserva));

        SolicitudServicioResponseDTO respuesta = solicitudServicioService.completarSolicitud(
                "sol-1",
                "prov-1",
                new CompletarSolicitudDTO("Atención finalizada sin novedades")
        );

        assertNotNull(respuesta);
        assertEquals("Completada", respuesta.getEstado());
        assertNotNull(respuesta.getFechaCompletada());
        assertNotNull(respuesta.getFechaUltimaActualizacion());
        assertTrue(!respuesta.getFechaUltimaActualizacion().isBefore(actualizacionPrevia));
        assertEquals("Atención finalizada sin novedades", respuesta.getObservacionesCierre());
        assertNotEquals("Atención finalizada sin novedades", respuesta.getObservaciones());
    }

    @ParameterizedTest
    @ValueSource(strings = {"Pendiente", "Sugerida", "Rechazada", "Cancelada", "Completada"})
    void completarReservaEnEstadoNoPermitidoLanzaExcepcionYConservaEstado(String estadoInicial) {
        SolicitudServicio reserva = crearReserva("sol-1", "cli-1", "prov-1", estadoInicial);
        when(solicitudServicioRepository.findById("sol-1")).thenReturn(Optional.of(reserva));

        assertThrows(
                EstadoSolicitudInvalidoException.class,
                () -> solicitudServicioService.completarSolicitud("sol-1", "prov-1", null)
        );

        assertEquals(estadoInicial, reserva.getEstado());
        verify(solicitudServicioRepository, never()).saveAndFlush(any());
    }

    @Test
    void completarReservaDeOtroProveedorLanzaAccesoDenegadoYConservaEstado() {
        SolicitudServicio reserva = crearReserva("sol-1", "cli-1", "prov-1", "Aceptada");
        when(solicitudServicioRepository.findById("sol-1")).thenReturn(Optional.of(reserva));

        assertThrows(
                AccesoDenegadoException.class,
                () -> solicitudServicioService.completarSolicitud("sol-1", "prov-otro", null)
        );

        assertEquals("Aceptada", reserva.getEstado());
        verify(solicitudServicioRepository, never()).saveAndFlush(any());
    }

    @Test
    void completarReservaPorClienteLanzaAccesoDenegadoYConservaEstado() {
        SolicitudServicio reserva = crearReserva("sol-1", "cli-1", "prov-1", "Aceptada");
        when(solicitudServicioRepository.findById("sol-1")).thenReturn(Optional.of(reserva));

        assertThrows(
                AccesoDenegadoException.class,
                () -> solicitudServicioService.completarSolicitud("sol-1", "cli-1", null)
        );

        assertEquals("Aceptada", reserva.getEstado());
        verify(solicitudServicioRepository, never()).saveAndFlush(any());
    }

    @Test
    void completarReservaInexistenteLanzaEntityNotFound() {
        when(solicitudServicioRepository.findById("no-existe")).thenReturn(Optional.empty());

        assertThrows(
                EntityNotFoundException.class,
                () -> solicitudServicioService.completarSolicitud("no-existe", "prov-1", null)
        );
    }

    @Test
    void consultaPosteriorTrasFinalizacionMuestraCompletadaYFechasPrincipales() {
        SolicitudServicio reserva = crearReserva("sol-1", "cli-1", "prov-1", "Aceptada");
        when(solicitudServicioRepository.findById("sol-1")).thenReturn(Optional.of(reserva));
        when(usuarioRepository.findById("prov-1"))
                .thenReturn(Optional.of(Usuario.builder().id("prov-1").rol(RolUsuario.PROVEEDOR).build()));
        when(usuarioRepository.findById("cli-1"))
                .thenReturn(Optional.of(Usuario.builder().id("cli-1").rol(RolUsuario.CLIENTE).build()));

        solicitudServicioService.completarSolicitud("sol-1", "prov-1", null);

        SolicitudProveedorResponseDTO vistaProveedor = solicitudProveedorService.consultarSolicitudRecibida("sol-1", "prov-1");
        SolicitudServicioResponseDTO vistaCliente = solicitudServicioService.consultarDetalleSolicitud("sol-1", "cli-1");

        assertEquals("Completada", vistaProveedor.getEstado());
        assertNotNull(vistaProveedor.getFechaCreacion());
        assertNotNull(vistaProveedor.getFechaUltimaActualizacion());
        assertNotNull(vistaProveedor.getFechaCompletada());

        assertEquals("Completada", vistaCliente.getEstado());
        assertNotNull(vistaCliente.getFechaCreacion());
        assertNotNull(vistaCliente.getFechaUltimaActualizacion());
        assertNotNull(vistaCliente.getFechaCompletada());
    }

    private SolicitudServicio crearReserva(String id, String clienteId, String proveedorId, String estado) {
        LocalDateTime creacion = LocalDateTime.now().minusDays(1);
        LocalDateTime inicio = LocalDateTime.now().minusHours(3).withSecond(0).withNano(0);
        return SolicitudServicio.builder()
                .id(id)
                .clienteId(clienteId)
                .proveedorId(proveedorId)
                .servicioId("serv-1")
                .servicioNombre("Masaje Relajante")
                .servicioPrecio(new BigDecimal("95000.00"))
                .servicioDuracionMinutos(60)
                .fechaHoraInicio(inicio)
                .fechaHoraFin(inicio.plusMinutes(60))
                .direccionAtencion("Calle 5 # 38 - 25")
                .barrio("Tequendama")
                .estado(estado)
                .fechaCreacion(creacion)
                .fechaUltimaActualizacion(creacion.plusHours(1))
                .version(0L)
                .build();
    }
}
