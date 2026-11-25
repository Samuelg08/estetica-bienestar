package com.bienestar.backend.services;

import com.bienestar.backend.dto.DiaSemanaDTO;
import com.bienestar.backend.dto.DisponibilidadRequestDTO;
import com.bienestar.backend.dto.DisponibilidadResponseDTO;
import com.bienestar.backend.dto.TipoDisponibilidadDTO;
import com.bienestar.backend.entities.Disponibilidad;
import com.bienestar.backend.entities.SolicitudServicio;
import com.bienestar.backend.entities.Proveedor;
import com.bienestar.backend.repositories.DisponibilidadRepository;
import com.bienestar.backend.repositories.ProveedorRepository;
import com.bienestar.backend.repositories.SolicitudServicioRepository;
import com.bienestar.backend.entities.Usuario;
import com.bienestar.backend.repositories.UsuarioRepository;
import com.bienestar.backend.services.impl.DisponibilidadServiceImpl;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DisponibilidadServiceTests {

    private DisponibilidadRepository disponibilidadRepository;
    private ProveedorRepository proveedorRepository;
    private SolicitudServicioRepository solicitudServicioRepository;
    private UsuarioRepository usuarioRepository;
    private IDisponibilidadService service;

    private static final String PROVEEDOR_ID = "prov-uuid-123";

    @BeforeEach
    void setUp() {
        disponibilidadRepository = mock(DisponibilidadRepository.class);
        proveedorRepository = mock(ProveedorRepository.class);
        solicitudServicioRepository = mock(SolicitudServicioRepository.class);
        usuarioRepository = mock(UsuarioRepository.class);
        service = new DisponibilidadServiceImpl(disponibilidadRepository, proveedorRepository, solicitudServicioRepository, usuarioRepository);

        Proveedor mockProveedor = new Proveedor();
        mockProveedor.setUsuarioId(PROVEEDOR_ID);
        when(usuarioRepository.findByIdForUpdate(PROVEEDOR_ID)).thenReturn(Optional.of(new Usuario()));
        when(proveedorRepository.existsById(PROVEEDOR_ID)).thenReturn(true);
        when(proveedorRepository.existsById(PROVEEDOR_ID)).thenReturn(true);
    }

    @Test
    void configuraHorarioSemanalExitosamente() {
        when(disponibilidadRepository.findByProveedorId(PROVEEDOR_ID)).thenReturn(Collections.emptyList());
        when(disponibilidadRepository.save(any(Disponibilidad.class))).thenAnswer(i -> guardarConIdGenerado(i.getArgument(0)));

        DisponibilidadRequestDTO request = new DisponibilidadRequestDTO(
                TipoDisponibilidadDTO.DISPONIBLE,
                DiaSemanaDTO.LUNES,
                LocalTime.of(8, 0),
                LocalTime.of(12, 0),
                null,
                null
        );

        DisponibilidadResponseDTO response = service.crear(PROVEEDOR_ID, request);

        ArgumentCaptor<Disponibilidad> captor = ArgumentCaptor.forClass(Disponibilidad.class);
        verify(disponibilidadRepository).save(captor.capture());
        Disponibilidad guardada = captor.getValue();

        assertNotNull(guardada.getId());
        assertEquals(PROVEEDOR_ID, guardada.getProveedorId());
        assertEquals("D", guardada.getTipo());
        assertEquals("L", guardada.getDiaSemana());
        assertEquals(LocalTime.of(8, 0), guardada.getHoraInicio());
        assertEquals(LocalTime.of(12, 0), guardada.getHoraFin());
        assertNull(guardada.getFechaInicio());
        assertNull(guardada.getFechaFin());

        assertEquals(TipoDisponibilidadDTO.DISPONIBLE, response.tipo());
        assertEquals(DiaSemanaDTO.LUNES, response.diaSemana());
        assertEquals(LocalTime.of(8, 0), response.horaInicio());
        assertEquals(LocalTime.of(12, 0), response.horaFin());
    }

    @Test
    void rechazaHorarioCuandoHoraInicioIgualOPosteriorAHoraFin() {
        DisponibilidadRequestDTO requestIgual = new DisponibilidadRequestDTO(
                TipoDisponibilidadDTO.DISPONIBLE,
                DiaSemanaDTO.MARTES,
                LocalTime.of(14, 0),
                LocalTime.of(14, 0),
                null,
                null
        );

        IllegalArgumentException exIgual = assertThrows(
                IllegalArgumentException.class,
                () -> service.crear(PROVEEDOR_ID, requestIgual)
        );
        assertEquals("La hora inicial debe ser anterior a la hora final", exIgual.getMessage());

        DisponibilidadRequestDTO requestPosterior = new DisponibilidadRequestDTO(
                TipoDisponibilidadDTO.DISPONIBLE,
                DiaSemanaDTO.MARTES,
                LocalTime.of(18, 0),
                LocalTime.of(9, 0),
                null,
                null
        );

        IllegalArgumentException exPosterior = assertThrows(
                IllegalArgumentException.class,
                () -> service.crear(PROVEEDOR_ID, requestPosterior)
        );
        assertEquals("La hora inicial debe ser anterior a la hora final", exPosterior.getMessage());
        verify(disponibilidadRepository, never()).save(any());
    }

    @Test
    void configuraPeriodoNoDisponibleExitosamente() {
        when(disponibilidadRepository.findByProveedorId(PROVEEDOR_ID)).thenReturn(Collections.emptyList());
        when(disponibilidadRepository.save(any(Disponibilidad.class))).thenAnswer(i -> guardarConIdGenerado(i.getArgument(0)));
        when(solicitudServicioRepository.existsByProveedorIdAndEstadoInAndFechaHoraInicioLessThanAndFechaHoraFinGreaterThan(
                eq(PROVEEDOR_ID), any(), any(), any())).thenReturn(false);

        DisponibilidadRequestDTO request = new DisponibilidadRequestDTO(
                TipoDisponibilidadDTO.NO_DISPONIBLE,
                null,
                null,
                null,
                LocalDate.of(2026, 12, 24),
                LocalDate.of(2026, 12, 31)
        );

        DisponibilidadResponseDTO response = service.crear(PROVEEDOR_ID, request);

        ArgumentCaptor<Disponibilidad> captor = ArgumentCaptor.forClass(Disponibilidad.class);
        verify(disponibilidadRepository).save(captor.capture());
        Disponibilidad guardada = captor.getValue();

        assertEquals("N", guardada.getTipo());
        assertNull(guardada.getDiaSemana());
        assertNull(guardada.getHoraInicio());
        assertNull(guardada.getHoraFin());
        assertEquals(LocalDate.of(2026, 12, 24), guardada.getFechaInicio());
        assertEquals(LocalDate.of(2026, 12, 31), guardada.getFechaFin());

        assertEquals(TipoDisponibilidadDTO.NO_DISPONIBLE, response.tipo());
        assertEquals(LocalDate.of(2026, 12, 24), response.fechaInicio());
        assertEquals(LocalDate.of(2026, 12, 31), response.fechaFin());
    }

    @Test
    void rechazaPeriodoNoDisponibleConFechasInconsistentes() {
        DisponibilidadRequestDTO requestInconsistente = new DisponibilidadRequestDTO(
                TipoDisponibilidadDTO.NO_DISPONIBLE,
                null,
                null,
                null,
                LocalDate.of(2026, 12, 31),
                LocalDate.of(2026, 12, 24)
        );

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> service.crear(PROVEEDOR_ID, requestInconsistente)
        );
        assertEquals("La fecha inicial debe ser anterior o igual a la fecha final", exception.getMessage());
        verify(disponibilidadRepository, never()).save(any());
    }

    @Test
    void rechazaOperacionCuandoProveedorNoExiste() {
        when(usuarioRepository.findByIdForUpdate("prov-inexistente")).thenReturn(Optional.empty());
        when(proveedorRepository.existsById("prov-inexistente")).thenReturn(false);

        DisponibilidadRequestDTO request = new DisponibilidadRequestDTO(
                TipoDisponibilidadDTO.DISPONIBLE,
                DiaSemanaDTO.VIERNES,
                LocalTime.of(8, 0),
                LocalTime.of(12, 0),
                null,
                null
        );

        assertThrows(
                EntityNotFoundException.class,
                () -> service.crear("prov-inexistente", request)
        );

        assertThrows(
                EntityNotFoundException.class,
                () -> service.consultar("prov-inexistente")
        );
    }

    @Test
    void rechazaHorarioCuandoSeCruzaConOtraFranjaDelMismoDia() {
        Disponibilidad existente = new Disponibilidad();
        existente.setId("disp-1");
        existente.setProveedorId(PROVEEDOR_ID);
        existente.setTipo("D");
        existente.setDiaSemana("L");
        existente.setHoraInicio(LocalTime.of(9, 0));
        existente.setHoraFin(LocalTime.of(13, 0));

        when(disponibilidadRepository.findByProveedorId(PROVEEDOR_ID)).thenReturn(List.of(existente));

        DisponibilidadRequestDTO requestSolapado = new DisponibilidadRequestDTO(
                TipoDisponibilidadDTO.DISPONIBLE,
                DiaSemanaDTO.LUNES,
                LocalTime.of(11, 0),
                LocalTime.of(15, 0),
                null,
                null
        );

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> service.crear(PROVEEDOR_ID, requestSolapado)
        );
        assertEquals("El horario se cruza con otra franja de ese día", exception.getMessage());
    }

    @Test
    void permiteFranjasContiguasEnElMismoDiaSinCruce() {
        Disponibilidad existente = new Disponibilidad();
        existente.setId("disp-1");
        existente.setProveedorId(PROVEEDOR_ID);
        existente.setTipo("D");
        existente.setDiaSemana("L");
        existente.setHoraInicio(LocalTime.of(8, 0));
        existente.setHoraFin(LocalTime.of(12, 0));

        when(disponibilidadRepository.findByProveedorId(PROVEEDOR_ID)).thenReturn(List.of(existente));
        when(disponibilidadRepository.save(any(Disponibilidad.class))).thenAnswer(i -> guardarConIdGenerado(i.getArgument(0)));

        DisponibilidadRequestDTO requestContiguo = new DisponibilidadRequestDTO(
                TipoDisponibilidadDTO.DISPONIBLE,
                DiaSemanaDTO.LUNES,
                LocalTime.of(12, 0),
                LocalTime.of(16, 0),
                null,
                null
        );

        DisponibilidadResponseDTO response = service.crear(PROVEEDOR_ID, requestContiguo);
        assertNotNull(response);
        assertEquals(LocalTime.of(12, 0), response.horaInicio());
        assertEquals(LocalTime.of(16, 0), response.horaFin());
    }

    @Test
    void rechazaPeriodoCuandoSeCruzaConOtroPeriodoNoDisponible() {
        Disponibilidad existente = new Disponibilidad();
        existente.setId("disp-n-1");
        existente.setProveedorId(PROVEEDOR_ID);
        existente.setTipo("N");
        existente.setFechaInicio(LocalDate.now().plusDays(10));
        existente.setFechaFin(LocalDate.now().plusDays(20));

        when(disponibilidadRepository.findByProveedorId(PROVEEDOR_ID)).thenReturn(List.of(existente));

        DisponibilidadRequestDTO requestSolapado = new DisponibilidadRequestDTO(
                TipoDisponibilidadDTO.NO_DISPONIBLE,
                null,
                null,
                null,
                LocalDate.now().plusDays(15),
                LocalDate.now().plusDays(25)
        );

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> service.crear(PROVEEDOR_ID, requestSolapado)
        );
        assertEquals("El periodo se cruza con otro periodo no disponible", exception.getMessage());
    }

    @Test
    void rechazaPeriodoNoDisponibleCuandoExistenCitasAceptadasSolapadas() {
        when(disponibilidadRepository.findByProveedorId(PROVEEDOR_ID)).thenReturn(Collections.emptyList());
        when(solicitudServicioRepository.existsByProveedorIdAndEstadoInAndFechaHoraInicioLessThanAndFechaHoraFinGreaterThan(
                eq(PROVEEDOR_ID),
                eq(List.of("Aceptada", "Pendiente", "Sugerida")),
                any(LocalDateTime.class),
                any(LocalDateTime.class)
        )).thenReturn(true);

        DisponibilidadRequestDTO requestConCitas = new DisponibilidadRequestDTO(
                TipoDisponibilidadDTO.NO_DISPONIBLE,
                null,
                null,
                null,
                LocalDate.now().plusDays(30),
                LocalDate.now().plusDays(35)
        );

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> service.crear(PROVEEDOR_ID, requestConCitas)
        );
        assertTrue(exception.getMessage().startsWith("No es posible registrar el periodo no disponible"));
        verify(disponibilidadRepository, never()).save(any());
    }

    @Test
    void actualizaDisponibilidadExitosamenteIgnorandoSuPropioIdEnValidacionDeCruces() {
        Disponibilidad existente = new Disponibilidad();
        existente.setId("disp-actualizar");
        existente.setProveedorId(PROVEEDOR_ID);
        existente.setTipo("D");
        existente.setDiaSemana("M");
        existente.setHoraInicio(LocalTime.of(10, 0));
        existente.setHoraFin(LocalTime.of(14, 0));

        when(disponibilidadRepository.findByIdAndProveedorId("disp-actualizar", PROVEEDOR_ID))
                .thenReturn(Optional.of(existente));
        when(disponibilidadRepository.findByProveedorId(PROVEEDOR_ID))
                .thenReturn(List.of(existente));
        when(disponibilidadRepository.save(any(Disponibilidad.class)))
                .thenAnswer(i -> i.getArgument(0));

        DisponibilidadRequestDTO requestModificado = new DisponibilidadRequestDTO(
                TipoDisponibilidadDTO.DISPONIBLE,
                DiaSemanaDTO.MARTES,
                LocalTime.of(9, 30),
                LocalTime.of(14, 30),
                null,
                null
        );

        DisponibilidadResponseDTO response = service.actualizar(PROVEEDOR_ID, "disp-actualizar", requestModificado);
        assertEquals(LocalTime.of(9, 30), response.horaInicio());
        assertEquals(LocalTime.of(14, 30), response.horaFin());
    }

    @Test
    void eliminaDisponibilidadExitosamente() {
        Disponibilidad existente = new Disponibilidad();
        existente.setId("disp-eliminar");
        existente.setProveedorId(PROVEEDOR_ID);

        when(disponibilidadRepository.findByIdAndProveedorId("disp-eliminar", PROVEEDOR_ID))
                .thenReturn(Optional.of(existente));

        service.eliminar(PROVEEDOR_ID, "disp-eliminar");
        verify(disponibilidadRepository).delete(existente);
    }

    @Test
    void rechazaAccesoADisponibilidadDeOtroProveedor() {
        when(disponibilidadRepository.findByIdAndProveedorId("disp-ajena", PROVEEDOR_ID))
                .thenReturn(Optional.empty());

        assertThrows(
                EntityNotFoundException.class,
                () -> service.eliminar(PROVEEDOR_ID, "disp-ajena")
        );
    }

    @Test
    void consultaDisponibilidadOrdenada() {
        Disponibilidad disp1 = new Disponibilidad();
        disp1.setId("1");
        disp1.setTipo("D");
        disp1.setDiaSemana("W");
        disp1.setHoraInicio(LocalTime.of(9, 0));

        Disponibilidad disp2 = new Disponibilidad();
        disp2.setId("2");
        disp2.setTipo("D");
        disp2.setDiaSemana("L");
        disp2.setHoraInicio(LocalTime.of(8, 0));

        Disponibilidad disp3 = new Disponibilidad();
        disp3.setId("3");
        disp3.setTipo("N");
        disp3.setFechaInicio(LocalDate.of(2026, 12, 1));
        disp3.setFechaFin(LocalDate.of(2026, 12, 5));

        when(disponibilidadRepository.findByProveedorId(PROVEEDOR_ID)).thenReturn(List.of(disp1, disp2, disp3));

        List<DisponibilidadResponseDTO> lista = service.consultar(PROVEEDOR_ID);
        assertEquals(3, lista.size());
        assertEquals("D", lista.get(0).tipo() == TipoDisponibilidadDTO.DISPONIBLE ? "D" : "N");
    }

    private Disponibilidad guardarConIdGenerado(Disponibilidad disponibilidad) {
        assertNull(disponibilidad.getId());
        disponibilidad.setId("b6088ce7-13c2-4977-be18-91577037eeaf");
        return disponibilidad;
    }

    @Test
    void rechazaHorasFueraDeBloquesDe30FranjasCortasYPeriodosPasadosOLejanos() {
        when(disponibilidadRepository.findByProveedorId(PROVEEDOR_ID)).thenReturn(Collections.emptyList());

        IllegalArgumentException minutos = assertThrows(IllegalArgumentException.class, () -> service.crear(PROVEEDOR_ID,
                new DisponibilidadRequestDTO(TipoDisponibilidadDTO.DISPONIBLE, DiaSemanaDTO.LUNES, LocalTime.of(8, 7), LocalTime.of(11, 53), null, null)));
        assertTrue(minutos.getMessage().contains("bloques de 30 minutos"));

        IllegalArgumentException corta = assertThrows(IllegalArgumentException.class, () -> service.crear(PROVEEDOR_ID,
                new DisponibilidadRequestDTO(TipoDisponibilidadDTO.DISPONIBLE, DiaSemanaDTO.LUNES, LocalTime.of(9, 0), LocalTime.of(9, 5), null, null)));
        assertTrue(corta.getMessage().contains("bloques de 30 minutos"));

        IllegalArgumentException pasado = assertThrows(IllegalArgumentException.class, () -> service.crear(PROVEEDOR_ID,
                new DisponibilidadRequestDTO(TipoDisponibilidadDTO.NO_DISPONIBLE, null, null, null, LocalDate.of(2020, 1, 1), LocalDate.now().plusDays(3))));
        assertTrue(pasado.getMessage().contains("fecha pasada"));

        IllegalArgumentException lejano = assertThrows(IllegalArgumentException.class, () -> service.crear(PROVEEDOR_ID,
                new DisponibilidadRequestDTO(TipoDisponibilidadDTO.NO_DISPONIBLE, null, null, null, LocalDate.now().plusDays(1), LocalDate.of(2099, 1, 1))));
        assertTrue(lejano.getMessage().contains("como máximo"));
    }

    @Test
    void noPermiteCambiarElTipoDeUnRegistroExistente() {
        Disponibilidad franja = new Disponibilidad();
        franja.setId("disp-d-1");
        franja.setProveedorId(PROVEEDOR_ID);
        franja.setTipo("D");
        franja.setDiaSemana("L");
        franja.setHoraInicio(LocalTime.of(8, 0));
        franja.setHoraFin(LocalTime.of(12, 0));
        when(disponibilidadRepository.findByIdAndProveedorId("disp-d-1", PROVEEDOR_ID)).thenReturn(Optional.of(franja));

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> service.actualizar(PROVEEDOR_ID, "disp-d-1",
                new DisponibilidadRequestDTO(TipoDisponibilidadDTO.NO_DISPONIBLE, null, null, null, LocalDate.now().plusDays(1), LocalDate.now().plusDays(2))));
        assertTrue(error.getMessage().contains("Elimina el registro"));
    }

    @Test
    void noPermiteEliminarUnaFranjaQueDejaUnaCitaAceptadaSinCobertura() {
        LocalDateTime proximoLunes = LocalDate.now().with(java.time.temporal.TemporalAdjusters.next(java.time.DayOfWeek.MONDAY)).atTime(10, 0);
        Disponibilidad franja = new Disponibilidad();
        franja.setId("disp-d-1");
        franja.setProveedorId(PROVEEDOR_ID);
        franja.setTipo("D");
        franja.setDiaSemana("L");
        franja.setHoraInicio(LocalTime.of(8, 0));
        franja.setHoraFin(LocalTime.of(12, 0));
        when(disponibilidadRepository.findByIdAndProveedorId("disp-d-1", PROVEEDOR_ID)).thenReturn(Optional.of(franja));
        when(disponibilidadRepository.findByProveedorIdAndTipo(PROVEEDOR_ID, "D")).thenReturn(List.of(franja));
        SolicitudServicio cita = SolicitudServicio.builder()
                .id("sol-1").proveedorId(PROVEEDOR_ID).estado("Aceptada")
                .fechaHoraInicio(proximoLunes).fechaHoraFin(proximoLunes.plusHours(1)).build();
        when(solicitudServicioRepository.findByProveedorIdAndEstadoInAndFechaHoraInicioBetween(
                eq(PROVEEDOR_ID), any(), any(LocalDateTime.class), any(LocalDateTime.class))).thenReturn(List.of(cita));

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> service.eliminar(PROVEEDOR_ID, "disp-d-1"));
        assertTrue(error.getMessage().contains("quedaría fuera de tu horario"));
        verify(disponibilidadRepository, never()).delete(any(Disponibilidad.class));
    }
}
