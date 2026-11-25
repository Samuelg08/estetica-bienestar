package com.bienestar.backend.services;

import java.time.ZoneId;
import java.time.Clock;
import com.bienestar.backend.dto.FiltroSolicitudClienteDTO;
import com.bienestar.backend.dto.PaginaResponseDTO;
import com.bienestar.backend.dto.ProveedorResumenDTO;
import com.bienestar.backend.dto.SolicitudServicioRequestDTO;
import com.bienestar.backend.dto.SolicitudServicioResponseDTO;
import com.bienestar.backend.entities.Cliente;
import com.bienestar.backend.entities.Disponibilidad;
import com.bienestar.backend.entities.PerfilProveedor;
import com.bienestar.backend.entities.Proveedor;
import com.bienestar.backend.entities.RolUsuario;
import com.bienestar.backend.entities.Servicio;
import com.bienestar.backend.entities.SolicitudServicio;
import com.bienestar.backend.entities.Usuario;
import com.bienestar.backend.entities.ZonaAtencion;
import com.bienestar.backend.exceptions.AccesoDenegadoException;
import com.bienestar.backend.exceptions.HorarioNoDisponibleException;
import com.bienestar.backend.repositories.DisponibilidadRepository;
import com.bienestar.backend.repositories.PerfilProveedorRepository;
import com.bienestar.backend.repositories.ProveedorRepository;
import com.bienestar.backend.repositories.ServicioRepository;
import com.bienestar.backend.repositories.SolicitudServicioRepository;
import com.bienestar.backend.repositories.UsuarioRepository;
import com.bienestar.backend.services.impl.SolicitudServicioServiceImpl;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SolicitudServicioServiceTests {

    private SolicitudServicioRepository solicitudServicioRepository;
    private DisponibilidadRepository disponibilidadRepository;
    private ProveedorRepository proveedorRepository;
    private ServicioRepository servicioRepository;
    private UsuarioRepository usuarioRepository;
    private PerfilProveedorRepository perfilProveedorRepository;
    private ISolicitudServicioService service;
    private Validator validator;

    @BeforeEach
    void setUp() {
        solicitudServicioRepository = mock(SolicitudServicioRepository.class);
        disponibilidadRepository = mock(DisponibilidadRepository.class);
        proveedorRepository = mock(ProveedorRepository.class);
        servicioRepository = mock(ServicioRepository.class);
        usuarioRepository = mock(UsuarioRepository.class);
        when(usuarioRepository.findByIdForUpdate(org.mockito.ArgumentMatchers.anyString())).thenReturn(Optional.of(new Usuario()));
        perfilProveedorRepository = mock(PerfilProveedorRepository.class);

        service = new SolicitudServicioServiceImpl(
                solicitudServicioRepository,
                disponibilidadRepository,
                proveedorRepository,
                servicioRepository,
                usuarioRepository,
                perfilProveedorRepository,
                Clock.system(ZoneId.of("America/Bogota"))
        );

        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    private static String obtenerCodigoDiaSemana(int dayOfWeekValue) {
        return switch (dayOfWeekValue) {
            case 1 -> "L";
            case 2 -> "M";
            case 3 -> "W";
            case 4 -> "J";
            case 5 -> "V";
            case 6 -> "S";
            case 7 -> "D";
            default -> throw new IllegalArgumentException("Día no válido: " + dayOfWeekValue);
        };
    }

    @Test
    void creacionExitosaEnHorarioDisponibleConConservacionDeCondicionesYCalculoDePeriodo() {
        String clienteId = "cliente-uuid-1";
        String proveedorId = "proveedor-uuid-1";
        String servicioId = "servicio-uuid-1";

        Usuario clienteUsuario = Usuario.builder()
                .id(clienteId)
                .correo("cliente@aura.com")
                .rol(RolUsuario.CLIENTE)
                .nombre("Laura")
                .apellido("Gómez")
                .build();
        when(usuarioRepository.findById(clienteId)).thenReturn(Optional.of(clienteUsuario));

        Proveedor proveedor = Proveedor.builder()
                .id(proveedorId)
                .build();
        when(proveedorRepository.findById(proveedorId)).thenReturn(Optional.of(proveedor));

        Servicio servicio = Servicio.builder()
                .id(servicioId)
                .proveedorId(proveedorId)
                .nombre("Masaje Sueco Relajante")
                .categoria("Masajes Corporales")
                .descripcion("Masaje corporal integral")
                .duracionMinutos(90)
                .precio(new BigDecimal("120000.00"))
                .estado("A")
                .build();
        when(servicioRepository.findById(servicioId)).thenReturn(Optional.of(servicio));

        LocalDateTime fechaHora = LocalDate.now().plusDays(7).atTime(10, 0);
        String diaCodigo = obtenerCodigoDiaSemana(fechaHora.getDayOfWeek().getValue());

        when(disponibilidadRepository.existsByProveedorIdAndTipoAndFechaInicioLessThanEqualAndFechaFinGreaterThanEqual(
                eq(proveedorId), eq("N"), any(LocalDate.class), any(LocalDate.class))).thenReturn(false);

        Disponibilidad franjaLunes = Disponibilidad.builder()
                .id("disp-1")
                .proveedorId(proveedorId)
                .diaSemana(diaCodigo)
                .horaInicio(LocalTime.of(8, 0))
                .horaFin(LocalTime.of(18, 0))
                .tipo("D")
                .build();
        when(disponibilidadRepository.findByProveedorIdAndTipoAndDiaSemana(proveedorId, "D", diaCodigo))
                .thenReturn(List.of(franjaLunes));

        when(solicitudServicioRepository.saveAndFlush(any(SolicitudServicio.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        SolicitudServicioRequestDTO request = SolicitudServicioRequestDTO.builder()
                .proveedorId(proveedorId)
                .servicioId(servicioId)
                .fechaHora(fechaHora)
                .direccion("Carrera 42 # 5B - 18")
                .barrio("Tequendama")
                .informacionComplementaria("Apto 302, Edificio Los Robles")
                .observaciones("Disponer de camilla en sala")
                .build();

        SolicitudServicioResponseDTO response = service.crearSolicitud(request, clienteId);

        assertNotNull(response);
        assertEquals(clienteId, response.getClienteId());
        assertEquals(proveedorId, response.getProveedorId());
        assertEquals(servicioId, response.getServicioId());
        assertEquals("Pendiente", response.getEstado());
        assertEquals("Masaje Sueco Relajante", response.getServicioNombre());
        assertEquals(new BigDecimal("120000.00"), response.getServicioPrecio());
        assertEquals(90, response.getServicioDuracionMinutos());
        assertEquals(fechaHora, response.getFechaHoraInicio());
        assertEquals(fechaHora.plusMinutes(90), response.getFechaHoraFin());
        assertEquals("Carrera 42 # 5B - 18", response.getDireccionAtencion());
        assertEquals("Tequendama", response.getBarrio());
        assertEquals("Apto 302, Edificio Los Robles", response.getInformacionComplementaria());
        assertEquals("Disponer de camilla en sala", response.getObservaciones());
        assertNotNull(response.getFechaCreacion());
        assertNotNull(response.getFechaUltimaActualizacion());

        ArgumentCaptor<SolicitudServicio> captor = ArgumentCaptor.forClass(SolicitudServicio.class);
        verify(solicitudServicioRepository).saveAndFlush(captor.capture());
        SolicitudServicio guardada = captor.getValue();
        assertEquals("Pendiente", guardada.getEstado());
        assertEquals(fechaHora.plusMinutes(90), guardada.getFechaHoraFin());
    }

    @Test
    void rechazaCreacionSiHorarioFueraDeDisponibilidadDelProveedor() {
        String clienteId = "cliente-uuid-1";
        String proveedorId = "proveedor-uuid-1";
        String servicioId = "servicio-uuid-1";

        Usuario clienteUsuario = Usuario.builder()
                .id(clienteId)
                .rol(RolUsuario.CLIENTE)
                .build();
        when(usuarioRepository.findById(clienteId)).thenReturn(Optional.of(clienteUsuario));

        Proveedor proveedor = Proveedor.builder().id(proveedorId).build();
        when(proveedorRepository.findById(proveedorId)).thenReturn(Optional.of(proveedor));

        Servicio servicio = Servicio.builder()
                .id(servicioId)
                .proveedorId(proveedorId)
                .nombre("Limpieza Facial")
                .duracionMinutos(60)
                .precio(new BigDecimal("80000.00"))
                .estado("ACTIVO")
                .build();
        when(servicioRepository.findById(servicioId)).thenReturn(Optional.of(servicio));

        LocalDateTime fechaHora = LocalDate.now().plusDays(7).atTime(19, 0);
        String diaCodigo = obtenerCodigoDiaSemana(fechaHora.getDayOfWeek().getValue());

        when(disponibilidadRepository.existsByProveedorIdAndTipoAndFechaInicioLessThanEqualAndFechaFinGreaterThanEqual(
                eq(proveedorId), eq("N"), any(LocalDate.class), any(LocalDate.class))).thenReturn(false);

        Disponibilidad franjaLunes = Disponibilidad.builder()
                .id("disp-1")
                .proveedorId(proveedorId)
                .diaSemana(diaCodigo)
                .horaInicio(LocalTime.of(8, 0))
                .horaFin(LocalTime.of(18, 0))
                .tipo("D")
                .build();
        when(disponibilidadRepository.findByProveedorIdAndTipoAndDiaSemana(proveedorId, "D", diaCodigo))
                .thenReturn(List.of(franjaLunes));

        SolicitudServicioRequestDTO request = SolicitudServicioRequestDTO.builder()
                .proveedorId(proveedorId)
                .servicioId(servicioId)
                .fechaHora(fechaHora)
                .direccion("Calle 5 # 10 - 20")
                .barrio("San Fernando")
                .build();

        assertThrows(HorarioNoDisponibleException.class, () -> service.crearSolicitud(request, clienteId));
    }

    @Test
    void rechazaCreacionSiPeriodoNoDisponibleEstaBloqueado() {
        String clienteId = "cliente-uuid-1";
        String proveedorId = "proveedor-uuid-1";
        String servicioId = "servicio-uuid-1";

        Usuario clienteUsuario = Usuario.builder().id(clienteId).rol(RolUsuario.CLIENTE).build();
        when(usuarioRepository.findById(clienteId)).thenReturn(Optional.of(clienteUsuario));
        Proveedor proveedor = Proveedor.builder().id(proveedorId).build();
        when(proveedorRepository.findById(proveedorId)).thenReturn(Optional.of(proveedor));
        Servicio servicio = Servicio.builder().id(servicioId).proveedorId(proveedorId).duracionMinutos(60).estado("ACTIVO").build();
        when(servicioRepository.findById(servicioId)).thenReturn(Optional.of(servicio));

        LocalDateTime fechaHora = LocalDate.now().plusDays(7).atTime(10, 0);
        when(disponibilidadRepository.existsByProveedorIdAndTipoAndFechaInicioLessThanEqualAndFechaFinGreaterThanEqual(
                eq(proveedorId), eq("N"), any(LocalDate.class), any(LocalDate.class))).thenReturn(true);

        SolicitudServicioRequestDTO request = SolicitudServicioRequestDTO.builder()
                .proveedorId(proveedorId)
                .servicioId(servicioId)
                .fechaHora(fechaHora)
                .direccion("Calle 5 # 10 - 20")
                .barrio("San Fernando")
                .build();

        assertThrows(HorarioNoDisponibleException.class, () -> service.crearSolicitud(request, clienteId));
    }

    @Test
    void noPermiteCrearSolicitudEnNombreDeOtroCliente() {
        String clienteAutenticadoId = "cliente-1";
        String otroClienteId = "cliente-2";

        Usuario clienteUsuario = Usuario.builder().id(clienteAutenticadoId).rol(RolUsuario.CLIENTE).build();
        when(usuarioRepository.findById(clienteAutenticadoId)).thenReturn(Optional.of(clienteUsuario));

        SolicitudServicioRequestDTO request = SolicitudServicioRequestDTO.builder()
                .proveedorId("prov-1")
                .servicioId("serv-1")
                .clienteId(otroClienteId)
                .fechaHora(LocalDate.now().plusDays(7).atTime(10, 0))
                .direccion("Calle 1 # 2 - 3")
                .barrio("Granada")
                .build();

        assertThrows(AccesoDenegadoException.class, () -> service.crearSolicitud(request, clienteAutenticadoId));
    }

    @Test
    void rechazaCreacionSiUsuarioNoTieneRolCliente() {
        String usuarioId = "prov-usuario-1";
        Usuario usuarioProveedor = Usuario.builder().id(usuarioId).rol(RolUsuario.PROVEEDOR).build();
        when(usuarioRepository.findById(usuarioId)).thenReturn(Optional.of(usuarioProveedor));

        SolicitudServicioRequestDTO request = SolicitudServicioRequestDTO.builder()
                .proveedorId("prov-1")
                .servicioId("serv-1")
                .fechaHora(LocalDate.now().plusDays(7).atTime(10, 0))
                .direccion("Calle 1 # 2 - 3")
                .barrio("Granada")
                .build();

        assertThrows(AccesoDenegadoException.class, () -> service.crearSolicitud(request, usuarioId));
    }

    @Test
    void validacionRechazaInformacionObligatoriaIncompleta() {
        SolicitudServicioRequestDTO requestIncompleto = SolicitudServicioRequestDTO.builder().build();

        var violaciones = validator.validate(requestIncompleto);
        assertFalse(violaciones.isEmpty());
        assertTrue(violaciones.stream().anyMatch(v -> v.getPropertyPath().toString().equals("proveedorId")));
        assertTrue(violaciones.stream().anyMatch(v -> v.getPropertyPath().toString().equals("servicioId")));
        assertTrue(violaciones.stream().anyMatch(v -> v.getPropertyPath().toString().equals("fechaHora")));
        assertTrue(violaciones.stream().anyMatch(v -> v.getPropertyPath().toString().equals("direccion")));
        assertTrue(violaciones.stream().anyMatch(v -> v.getPropertyPath().toString().equals("barrio")));
    }

    @Test
    void rechazaSiServicioNoPerteneceAlProveedor() {
        String clienteId = "cliente-1";
        Usuario cliente = Usuario.builder().id(clienteId).rol(RolUsuario.CLIENTE).build();
        when(usuarioRepository.findById(clienteId)).thenReturn(Optional.of(cliente));

        Proveedor prov1 = Proveedor.builder().id("prov-1").build();
        when(proveedorRepository.findById("prov-1")).thenReturn(Optional.of(prov1));

        Servicio servDeProv2 = Servicio.builder().id("serv-1").proveedorId("prov-2").estado("ACTIVO").build();
        when(servicioRepository.findById("serv-1")).thenReturn(Optional.of(servDeProv2));

        SolicitudServicioRequestDTO request = SolicitudServicioRequestDTO.builder()
                .proveedorId("prov-1")
                .servicioId("serv-1")
                .fechaHora(LocalDate.now().plusDays(7).atTime(10, 0))
                .direccion("Calle 1 # 2 - 3")
                .barrio("Granada")
                .build();

        assertThrows(IllegalArgumentException.class, () -> service.crearSolicitud(request, clienteId));
    }

    @Test
    void conservacionDeCondicionesPermaneceInmutableTrasModificacionPosteriorEnCatalogo() {
        String clienteId = "cliente-uuid-1";
        String proveedorId = "proveedor-uuid-1";
        String servicioId = "servicio-uuid-1";

        Usuario clienteUsuario = Usuario.builder().id(clienteId).rol(RolUsuario.CLIENTE).build();
        when(usuarioRepository.findById(clienteId)).thenReturn(Optional.of(clienteUsuario));
        Proveedor proveedor = Proveedor.builder().id(proveedorId).build();
        when(proveedorRepository.findById(proveedorId)).thenReturn(Optional.of(proveedor));

        Servicio servicio = Servicio.builder()
                .id(servicioId)
                .proveedorId(proveedorId)
                .nombre("Drenaje Linfático")
                .categoria("Masajes Corporales")
                .duracionMinutos(50)
                .precio(new BigDecimal("110000.00"))
                .estado("ACTIVO")
                .build();
        when(servicioRepository.findById(servicioId)).thenReturn(Optional.of(servicio));

        LocalDateTime fechaHora = LocalDate.now().plusDays(7).atTime(11, 0);
        String diaCodigo = obtenerCodigoDiaSemana(fechaHora.getDayOfWeek().getValue());

        when(disponibilidadRepository.existsByProveedorIdAndTipoAndFechaInicioLessThanEqualAndFechaFinGreaterThanEqual(
                eq(proveedorId), eq("N"), any(LocalDate.class), any(LocalDate.class))).thenReturn(false);

        Disponibilidad franja = Disponibilidad.builder()
                .id("disp-1")
                .proveedorId(proveedorId)
                .diaSemana(diaCodigo)
                .horaInicio(LocalTime.of(8, 0))
                .horaFin(LocalTime.of(18, 0))
                .tipo("D")
                .build();
        when(disponibilidadRepository.findByProveedorIdAndTipoAndDiaSemana(proveedorId, "D", diaCodigo))
                .thenReturn(List.of(franja));

        when(solicitudServicioRepository.saveAndFlush(any(SolicitudServicio.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        SolicitudServicioRequestDTO request = SolicitudServicioRequestDTO.builder()
                .proveedorId(proveedorId)
                .servicioId(servicioId)
                .fechaHora(fechaHora)
                .direccion("Avenida 6N # 22 - 04")
                .barrio("Santa Mónica Residencial")
                .build();

        SolicitudServicioResponseDTO respuestaInicial = service.crearSolicitud(request, clienteId);

        assertEquals("Drenaje Linfático", respuestaInicial.getServicioNombre());
        assertEquals(new BigDecimal("110000.00"), respuestaInicial.getServicioPrecio());
        assertEquals(50, respuestaInicial.getServicioDuracionMinutos());

        servicio.setNombre("Drenaje Linfático Avanzado");
        servicio.setPrecio(new BigDecimal("160000.00"));
        servicio.setDuracionMinutos(75);

        assertEquals("Drenaje Linfático", respuestaInicial.getServicioNombre());
        assertEquals(new BigDecimal("110000.00"), respuestaInicial.getServicioPrecio());
        assertEquals(50, respuestaInicial.getServicioDuracionMinutos());
    }

    @Test
    void crearSolicitudIncluyeZonasAtencionDelProveedor() {
        String clienteId = "cliente-uuid-hu5";
        String proveedorId = "proveedor-uuid-hu5";
        String servicioId = "servicio-uuid-hu5";

        Usuario clienteUsuario = Usuario.builder()
                .id(clienteId)
                .correo("clientehu5@aura.com")
                .rol(RolUsuario.CLIENTE)
                .nombre("Andrea")
                .apellido("Muñoz")
                .build();
        when(usuarioRepository.findById(clienteId)).thenReturn(Optional.of(clienteUsuario));

        Proveedor proveedor = Proveedor.builder()
                .id(proveedorId)
                .usuarioId(proveedorId)
                .build();
        when(proveedorRepository.findById(proveedorId)).thenReturn(Optional.of(proveedor));

        Servicio servicio = Servicio.builder()
                .id(servicioId)
                .proveedorId(proveedorId)
                .nombre("Masaje Descontracturante")
                .categoria("Corporal")
                .duracionMinutos(60)
                .precio(new BigDecimal("85000.00"))
                .estado("ACTIVO")
                .build();
        when(servicioRepository.findById(servicioId)).thenReturn(Optional.of(servicio));

        PerfilProveedor perfil = PerfilProveedor.builder()
                .proveedorId(proveedorId)
                .descripcionProfesional("Especialista en masajes")
                .zonasAtencion(java.util.Set.of(
                        new ZonaAtencion("z1", "Granada"),
                        new ZonaAtencion("z2", "Tequendama")
                ))
                .build();
        when(perfilProveedorRepository.findById(proveedorId)).thenReturn(Optional.of(perfil));

        LocalDateTime fechaHora = LocalDate.now().plusDays(7).atTime(10, 0);
        String diaCodigo = obtenerCodigoDiaSemana(fechaHora.getDayOfWeek().getValue());

        when(disponibilidadRepository.existsByProveedorIdAndTipoAndFechaInicioLessThanEqualAndFechaFinGreaterThanEqual(
                eq(proveedorId), eq("N"), any(LocalDate.class), any(LocalDate.class))).thenReturn(false);

        Disponibilidad franja = Disponibilidad.builder()
                .id("disp-hu5")
                .proveedorId(proveedorId)
                .diaSemana(diaCodigo)
                .horaInicio(LocalTime.of(8, 0))
                .horaFin(LocalTime.of(18, 0))
                .tipo("D")
                .build();
        when(disponibilidadRepository.findByProveedorIdAndTipoAndDiaSemana(proveedorId, "D", diaCodigo))
                .thenReturn(List.of(franja));

        when(solicitudServicioRepository.saveAndFlush(any(SolicitudServicio.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        SolicitudServicioRequestDTO request = SolicitudServicioRequestDTO.builder()
                .proveedorId(proveedorId)
                .servicioId(servicioId)
                .fechaHora(fechaHora)
                .direccion("Avenida 9N # 15 - 20")
                .barrio("Granada")
                .build();

        SolicitudServicioResponseDTO respuesta = service.crearSolicitud(request, clienteId);

        assertNotNull(respuesta);
        assertEquals("Granada", respuesta.getBarrio());
        assertNotNull(respuesta.getZonasAtencionProveedor());
        assertTrue(respuesta.getZonasAtencionProveedor().contains("Granada"));
        assertTrue(respuesta.getZonasAtencionProveedor().contains("Tequendama"));
        assertNotNull(respuesta.getNotaOrientativaZona());
        assertTrue(respuesta.getNotaOrientativaZona().contains("orientativo"));
    }

    @Test
    void rechazaCreacionSiExisteReservaSolapadaEnEstadoPendienteOAceptada() {
        String clienteId = "cliente-1";
        String proveedorId = "prov-1";
        String servicioId = "serv-1";

        when(usuarioRepository.findById(clienteId)).thenReturn(Optional.of(Usuario.builder().id(clienteId).rol(RolUsuario.CLIENTE).build()));
        when(proveedorRepository.findById(proveedorId)).thenReturn(Optional.of(Proveedor.builder().id(proveedorId).build()));
        when(servicioRepository.findById(servicioId)).thenReturn(Optional.of(
                Servicio.builder().id(servicioId).proveedorId(proveedorId).duracionMinutos(60).precio(new BigDecimal("90000.00")).estado("ACTIVO").build()
        ));

        LocalDateTime fechaHora = LocalDate.now().plusDays(7).atTime(10, 0);
        String diaCodigo = obtenerCodigoDiaSemana(fechaHora.getDayOfWeek().getValue());

        when(disponibilidadRepository.existsByProveedorIdAndTipoAndFechaInicioLessThanEqualAndFechaFinGreaterThanEqual(
                eq(proveedorId), eq("N"), any(LocalDate.class), any(LocalDate.class))).thenReturn(false);
        when(disponibilidadRepository.findByProveedorIdAndTipoAndDiaSemana(proveedorId, "D", diaCodigo))
                .thenReturn(List.of(Disponibilidad.builder().id("d1").proveedorId(proveedorId).diaSemana(diaCodigo)
                        .horaInicio(LocalTime.of(8, 0)).horaFin(LocalTime.of(18, 0)).tipo("D").build()));

        when(solicitudServicioRepository.existsByProveedorIdAndEstadoInAndFechaHoraInicioLessThanAndFechaHoraFinGreaterThan(
                eq(proveedorId), any(), eq(fechaHora.plusMinutes(60)), eq(fechaHora))).thenReturn(true);

        SolicitudServicioRequestDTO request = SolicitudServicioRequestDTO.builder()
                .proveedorId(proveedorId)
                .servicioId(servicioId)
                .fechaHora(fechaHora)
                .direccion("Calle 5 # 38 - 25")
                .barrio("Tequendama")
                .build();

        assertThrows(HorarioNoDisponibleException.class, () -> service.crearSolicitud(request, clienteId));
    }

    @Test
    void rechazaCreacionSiFechaHoraEsPasadaEnDTOYEnServicio() {
        String clienteId = "cliente-1";
        String proveedorId = "prov-1";
        String servicioId = "serv-1";

        when(usuarioRepository.findById(clienteId)).thenReturn(Optional.of(Usuario.builder().id(clienteId).rol(RolUsuario.CLIENTE).build()));
        when(proveedorRepository.findById(proveedorId)).thenReturn(Optional.of(Proveedor.builder().id(proveedorId).build()));
        when(servicioRepository.findById(servicioId)).thenReturn(Optional.of(
                Servicio.builder().id(servicioId).proveedorId(proveedorId).duracionMinutos(60).precio(new BigDecimal("90000.00")).estado("ACTIVO").build()
        ));

        SolicitudServicioRequestDTO requestPasado = SolicitudServicioRequestDTO.builder()
                .proveedorId(proveedorId)
                .servicioId(servicioId)
                .fechaHora(LocalDateTime.now().minusDays(1))
                .direccion("Calle 5 # 38 - 25")
                .barrio("Tequendama")
                .build();

        var violaciones = validator.validate(requestPasado);
        assertTrue(violaciones.stream().anyMatch(v -> v.getPropertyPath().toString().equals("fechaHora")
                && "La fecha de la cita debe ser futura".equals(v.getMessage())));

        assertThrows(IllegalArgumentException.class, () -> service.crearSolicitud(requestPasado, clienteId));
    }

    @Test
    void rechazaCreacionSiServicioCruzaMedianoche() {
        String clienteId = "cliente-1";
        String proveedorId = "prov-1";
        String servicioId = "serv-1";

        when(usuarioRepository.findById(clienteId)).thenReturn(Optional.of(Usuario.builder().id(clienteId).rol(RolUsuario.CLIENTE).build()));
        when(proveedorRepository.findById(proveedorId)).thenReturn(Optional.of(Proveedor.builder().id(proveedorId).build()));
        when(servicioRepository.findById(servicioId)).thenReturn(Optional.of(
                Servicio.builder().id(servicioId).proveedorId(proveedorId).duracionMinutos(60).precio(new BigDecimal("90000.00")).estado("ACTIVO").build()
        ));

        LocalDateTime fechaHoraNocturna = LocalDate.now().plusDays(7).atTime(23, 30);
        String diaCodigo = obtenerCodigoDiaSemana(fechaHoraNocturna.getDayOfWeek().getValue());

        when(disponibilidadRepository.existsByProveedorIdAndTipoAndFechaInicioLessThanEqualAndFechaFinGreaterThanEqual(
                eq(proveedorId), eq("N"), any(LocalDate.class), any(LocalDate.class))).thenReturn(false);
        when(disponibilidadRepository.findByProveedorIdAndTipoAndDiaSemana(proveedorId, "D", diaCodigo))
                .thenReturn(List.of(Disponibilidad.builder().id("d1").proveedorId(proveedorId).diaSemana(diaCodigo)
                        .horaInicio(LocalTime.of(0, 0)).horaFin(LocalTime.of(23, 59)).tipo("D").build()));

        SolicitudServicioRequestDTO request = SolicitudServicioRequestDTO.builder()
                .proveedorId(proveedorId)
                .servicioId(servicioId)
                .fechaHora(fechaHoraNocturna)
                .direccion("Calle 5 # 38 - 25")
                .barrio("Tequendama")
                .build();

        assertThrows(HorarioNoDisponibleException.class, () -> service.crearSolicitud(request, clienteId));
    }

    @Test
    void permiteCreacionCuandoBarrioNoPerteneceAZonasOrientativasDelProveedor() {
        String clienteId = "cliente-1";
        String proveedorId = "prov-1";
        String servicioId = "serv-1";

        when(usuarioRepository.findById(clienteId)).thenReturn(Optional.of(Usuario.builder().id(clienteId).rol(RolUsuario.CLIENTE).build()));
        when(proveedorRepository.findById(proveedorId)).thenReturn(Optional.of(Proveedor.builder().id(proveedorId).build()));
        when(servicioRepository.findById(servicioId)).thenReturn(Optional.of(
                Servicio.builder().id(servicioId).proveedorId(proveedorId).duracionMinutos(60).precio(new BigDecimal("90000.00")).estado("ACTIVO").build()
        ));

        PerfilProveedor perfil = PerfilProveedor.builder()
                .proveedorId(proveedorId)
                .zonasAtencion(java.util.Set.of(
                        new ZonaAtencion("z1", "Granada"),
                        new ZonaAtencion("z2", "Tequendama")
                ))
                .build();
        when(perfilProveedorRepository.findById(proveedorId)).thenReturn(Optional.of(perfil));

        LocalDateTime fechaHora = LocalDate.now().plusDays(7).atTime(10, 0);
        String diaCodigo = obtenerCodigoDiaSemana(fechaHora.getDayOfWeek().getValue());

        when(disponibilidadRepository.existsByProveedorIdAndTipoAndFechaInicioLessThanEqualAndFechaFinGreaterThanEqual(
                eq(proveedorId), eq("N"), any(LocalDate.class), any(LocalDate.class))).thenReturn(false);
        when(disponibilidadRepository.findByProveedorIdAndTipoAndDiaSemana(proveedorId, "D", diaCodigo))
                .thenReturn(List.of(Disponibilidad.builder().id("d1").proveedorId(proveedorId).diaSemana(diaCodigo)
                        .horaInicio(LocalTime.of(8, 0)).horaFin(LocalTime.of(18, 0)).tipo("D").build()));
        when(solicitudServicioRepository.saveAndFlush(any(SolicitudServicio.class))).thenAnswer(i -> i.getArgument(0));

        SolicitudServicioRequestDTO requestFueraDeZona = SolicitudServicioRequestDTO.builder()
                .proveedorId(proveedorId)
                .servicioId(servicioId)
                .fechaHora(fechaHora)
                .direccion("Carrera 100 # 16 - 20")
                .barrio("Ciudad Jardín")
                .build();

        SolicitudServicioResponseDTO respuesta = service.crearSolicitud(requestFueraDeZona, clienteId);
        assertNotNull(respuesta);
        assertEquals("Ciudad Jardín", respuesta.getBarrio());
        assertEquals("Pendiente", respuesta.getEstado());
        assertNotNull(respuesta.getZonasAtencionProveedor());
        assertTrue(respuesta.getNotaOrientativaZona().contains("orientativo"));
    }

    @Test
    void listarProveedoresDisponiblesIncluyeZonasOrientativasDesdePerfilProveedor() {
        String proveedorId = "prov-zonas-1";
        Proveedor proveedor = Proveedor.builder()
                .id(proveedorId)
                .usuarioId(proveedorId)
                .nombreCompleto("Carlos Gómez")
                .build();

        Servicio servicio = Servicio.builder()
                .id("serv-1")
                .proveedorId(proveedorId)
                .nombre("Limpieza Facial")
                .categoria("Facial")
                .duracionMinutos(45)
                .precio(new BigDecimal("70000.00"))
                .estado("ACTIVO")
                .build();

        PerfilProveedor perfil = PerfilProveedor.builder()
                .proveedorId(proveedorId)
                .descripcionProfesional("Descripción actualizada en el perfil")
                .zonasAtencion(java.util.Set.of(
                        new ZonaAtencion("z1", "Granada"),
                        new ZonaAtencion("z2", "San Fernando")
                ))
                .build();

        when(servicioRepository.buscarActivos(null, null)).thenReturn(List.of(servicio));
        when(proveedorRepository.findAllById(any())).thenReturn(List.of(proveedor));
        when(perfilProveedorRepository.findAllById(any())).thenReturn(List.of(perfil));
        when(disponibilidadRepository.proveedoresConHorario(any())).thenReturn(List.of(proveedorId));

        List<ProveedorResumenDTO> lista = service.listarProveedoresDisponibles();

        assertNotNull(lista);
        assertEquals(1, lista.size());
        ProveedorResumenDTO resumen = lista.get(0);
        assertNotNull(resumen.getZonasAtencion());
        assertEquals(2, resumen.getZonasAtencion().size());
        assertTrue(resumen.getZonasAtencion().contains("Granada"));
        assertTrue(resumen.getZonasAtencion().contains("San Fernando"));
        assertEquals("Descripción actualizada en el perfil", resumen.getDescripcionPerfil());
    }

    private void simularUsuario(String id, RolUsuario rol) {
        when(usuarioRepository.findById(id)).thenReturn(Optional.of(Usuario.builder().id(id).rol(rol).build()));
    }

    private SolicitudServicio solicitudDe(String id, String clienteId, String estado) {
        LocalDateTime ahora = LocalDateTime.of(2026, 10, 20, 9, 0);
        return SolicitudServicio.builder()
                .id(id)
                .clienteId(clienteId)
                .proveedorId("prov-1")
                .servicioId("serv-1")
                .servicioNombre("Masaje")
                .servicioPrecio(new BigDecimal("90000.00"))
                .servicioDuracionMinutos(60)
                .fechaHoraInicio(ahora.plusDays(3))
                .fechaHoraFin(ahora.plusDays(3).plusHours(1))
                .direccionAtencion("Calle 5 # 38 - 25")
                .barrio("Tequendama")
                .estado(estado)
                .fechaCreacion(ahora)
                .fechaUltimaActualizacion(ahora.plusHours(2))
                .build();
    }

    @Test
    void consultaDeSolicitudesRetornaSoloLasDelClienteConEstadoYOrdenPorDefecto() {
        simularUsuario("cli-1", RolUsuario.CLIENTE);
        Page<SolicitudServicio> pagina = new PageImpl<>(
                List.of(solicitudDe("s1", "cli-1", "Pendiente"), solicitudDe("s2", "cli-1", "Aceptada")),
                PageRequest.of(0, 10), 2);
        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        when(solicitudServicioRepository.findByClienteId(eq("cli-1"), captor.capture())).thenReturn(pagina);

        PaginaResponseDTO<SolicitudServicioResponseDTO> resultado =
                service.consultarSolicitudesCliente("cli-1", new FiltroSolicitudClienteDTO());

        assertEquals(2, resultado.getContenido().size());
        assertEquals("Pendiente", resultado.getContenido().get(0).getEstado());
        assertEquals("cli-1", resultado.getContenido().get(1).getClienteId());
        assertEquals(2, resultado.getTotalElementos());
        assertEquals(1, resultado.getTotalPaginas());
        Pageable usado = captor.getValue();
        assertEquals(10, usado.getPageSize());
        assertEquals("DESC", usado.getSort().getOrderFor("fechaCreacion").getDirection().name());
    }

    @Test
    void consultaDeSolicitudesAplicaFiltroDeEstadoPaginacionYOrden() {
        simularUsuario("cli-1", RolUsuario.CLIENTE);
        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        when(solicitudServicioRepository.findByClienteIdAndEstado(eq("cli-1"), eq("Rechazada"), captor.capture()))
                .thenReturn(new PageImpl<>(List.of(solicitudDe("s1", "cli-1", "Rechazada")), PageRequest.of(2, 5), 11));

        FiltroSolicitudClienteDTO filtro = FiltroSolicitudClienteDTO.builder()
                .estado("Rechazada").pagina(2).tamano(5).orden("fechaHoraInicio").direccion("asc").build();
        PaginaResponseDTO<SolicitudServicioResponseDTO> resultado = service.consultarSolicitudesCliente("cli-1", filtro);

        assertEquals(1, resultado.getContenido().size());
        assertEquals(2, resultado.getPagina());
        assertEquals(5, resultado.getTamano());
        assertEquals(3, resultado.getTotalPaginas());
        assertEquals("ASC", captor.getValue().getSort().getOrderFor("fechaHoraInicio").getDirection().name());
    }

    @Test
    void consultaDeSolicitudesRechazaEstadoOrdenYTamanoInvalidos() {
        simularUsuario("cli-1", RolUsuario.CLIENTE);

        assertThrows(IllegalArgumentException.class, () -> service.consultarSolicitudesCliente("cli-1",
                FiltroSolicitudClienteDTO.builder().estado("Inexistente").build()));
        assertThrows(IllegalArgumentException.class, () -> service.consultarSolicitudesCliente("cli-1",
                FiltroSolicitudClienteDTO.builder().orden("clienteId").build()));
        assertThrows(IllegalArgumentException.class, () -> service.consultarSolicitudesCliente("cli-1",
                FiltroSolicitudClienteDTO.builder().tamano(51).build()));
    }

    @Test
    void consultaDeSolicitudesSinRegistrosRetornaPaginaVacia() {
        simularUsuario("cli-1", RolUsuario.CLIENTE);
        when(solicitudServicioRepository.findByClienteId(eq("cli-1"), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 10), 0));

        PaginaResponseDTO<SolicitudServicioResponseDTO> resultado =
                service.consultarSolicitudesCliente("cli-1", new FiltroSolicitudClienteDTO());

        assertTrue(resultado.getContenido().isEmpty());
        assertEquals(0, resultado.getTotalElementos());
    }

    @Test
    void consultaDeSolicitudesDeProveedorEsDenegada() {
        simularUsuario("prov-1", RolUsuario.PROVEEDOR);

        assertThrows(AccesoDenegadoException.class,
                () -> service.consultarSolicitudesCliente("prov-1", new FiltroSolicitudClienteDTO()));
    }

    @Test
    void detalleDeSolicitudPropiaIncluyeEstadoYFechas() {
        simularUsuario("cli-1", RolUsuario.CLIENTE);
        when(solicitudServicioRepository.findById("s1")).thenReturn(Optional.of(solicitudDe("s1", "cli-1", "Pendiente")));

        SolicitudServicioResponseDTO dto = service.consultarDetalleSolicitud("s1", "cli-1");

        assertEquals("Pendiente", dto.getEstado());
        assertNotNull(dto.getFechaCreacion());
        assertNotNull(dto.getFechaUltimaActualizacion());
    }

    @Test
    void detalleDeSolicitudRechazadaExponeMotivoDeRechazo() {
        simularUsuario("cli-1", RolUsuario.CLIENTE);
        SolicitudServicio s = solicitudDe("s1", "cli-1", "Rechazada");
        s.setMotivoRechazo("Sin disponibilidad");
        when(solicitudServicioRepository.findById("s1")).thenReturn(Optional.of(s));

        SolicitudServicioResponseDTO dto = service.consultarDetalleSolicitud("s1", "cli-1");

        assertEquals("Sin disponibilidad", dto.getMotivoRechazo());
        assertEquals(null, dto.getMotivoCancelacion());
    }

    @Test
    void detalleDeSolicitudCanceladaExponeMotivoDeCancelacion() {
        simularUsuario("cli-1", RolUsuario.CLIENTE);
        SolicitudServicio s = solicitudDe("s1", "cli-1", "Cancelada");
        s.setMotivoCancelacion("Cambio de planes");
        when(solicitudServicioRepository.findById("s1")).thenReturn(Optional.of(s));

        SolicitudServicioResponseDTO dto = service.consultarDetalleSolicitud("s1", "cli-1");

        assertEquals("Cambio de planes", dto.getMotivoCancelacion());
        assertEquals(null, dto.getMotivoRechazo());
    }

    @Test
    void detalleDeSolicitudAjenaEsDenegado() {
        simularUsuario("cli-2", RolUsuario.CLIENTE);
        when(solicitudServicioRepository.findById("s1")).thenReturn(Optional.of(solicitudDe("s1", "cli-1", "Pendiente")));

        assertThrows(AccesoDenegadoException.class, () -> service.consultarDetalleSolicitud("s1", "cli-2"));
    }

    @Test
    void detalleDeSolicitudInexistenteLanzaNoEncontrado() {
        simularUsuario("cli-1", RolUsuario.CLIENTE);
        when(solicitudServicioRepository.findById("nope")).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> service.consultarDetalleSolicitud("nope", "cli-1"));
    }

    @Test
    void rechazaCreacionSiHoraInicioNoEstaEnBloquesDe30MinutosComoLas1050() {
        String clienteId = "cliente-1";
        String proveedorId = "prov-1";
        String servicioId = "serv-1";

        when(usuarioRepository.findById(clienteId)).thenReturn(Optional.of(Usuario.builder().id(clienteId).rol(RolUsuario.CLIENTE).build()));
        when(proveedorRepository.findById(proveedorId)).thenReturn(Optional.of(Proveedor.builder().id(proveedorId).build()));
        when(servicioRepository.findById(servicioId)).thenReturn(Optional.of(
                Servicio.builder().id(servicioId).proveedorId(proveedorId).duracionMinutos(60).precio(new BigDecimal("90000.00")).estado("ACTIVO").build()
        ));

        LocalDateTime fechaHoraFragmentada = LocalDate.now().plusDays(7).atTime(10, 50);

        SolicitudServicioRequestDTO request = SolicitudServicioRequestDTO.builder()
                .proveedorId(proveedorId)
                .servicioId(servicioId)
                .fechaHora(fechaHoraFragmentada)
                .direccion("Calle 5 # 38 - 25")
                .barrio("Tequendama")
                .build();

        assertThrows(HorarioNoDisponibleException.class, () -> service.crearSolicitud(request, clienteId));
    }

    @Test
    void consultarSlotsDisponiblesRespetaMargenDe30MinutosAntesYDespuesDeCitasExistentes() {
        String proveedorId = "prov-slots-1";
        String servicioId = "serv-slots-1";
        LocalDate fecha = LocalDate.now().plusDays(7);
        String diaCodigo = obtenerCodigoDiaSemana(fecha.getDayOfWeek().getValue());

        when(proveedorRepository.findById(proveedorId)).thenReturn(Optional.of(Proveedor.builder().id(proveedorId).build()));
        when(servicioRepository.findById(servicioId)).thenReturn(Optional.of(
                Servicio.builder().id(servicioId).proveedorId(proveedorId).duracionMinutos(60).estado("ACTIVO").build()
        ));

        when(disponibilidadRepository.existsByProveedorIdAndTipoAndFechaInicioLessThanEqualAndFechaFinGreaterThanEqual(
                proveedorId, "N", fecha, fecha)).thenReturn(false);

        Disponibilidad franja = Disponibilidad.builder()
                .id("disp-slots")
                .proveedorId(proveedorId)
                .diaSemana(diaCodigo)
                .horaInicio(LocalTime.of(8, 0))
                .horaFin(LocalTime.of(13, 0))
                .tipo("D")
                .build();
        when(disponibilidadRepository.findByProveedorIdAndTipoAndDiaSemana(proveedorId, "D", diaCodigo))
                .thenReturn(List.of(franja));

        SolicitudServicio citaDiezAM = SolicitudServicio.builder()
                .id("cita-10")
                .proveedorId(proveedorId)
                .servicioId(servicioId)
                .fechaHoraInicio(fecha.atTime(10, 0))
                .fechaHoraFin(fecha.atTime(11, 0))
                .estado("Aceptada")
                .build();
        when(solicitudServicioRepository.findByProveedorIdAndEstadoInAndFechaHoraInicioBetween(
                eq(proveedorId), any(), eq(fecha.atStartOfDay().minusHours(24)), eq(fecha.atTime(23, 59, 59))))
                .thenReturn(List.of(citaDiezAM));

        var slots = service.consultarSlotsDisponibles(proveedorId, servicioId, fecha);
        List<String> horasInicio = slots.stream().map(com.bienestar.backend.dto.SlotHorarioDTO::getHoraInicio).toList();

        assertEquals(List.of("08:00", "08:30", "11:30", "12:00"), horasInicio);
        assertFalse(horasInicio.contains("09:00"));
        assertFalse(horasInicio.contains("09:30"));
        assertFalse(horasInicio.contains("10:00"));
        assertFalse(horasInicio.contains("10:30"));
        assertFalse(horasInicio.contains("11:00"));
    }

    @Test
    void consultarSlotsContrapropuestaUsaDuracionConservadaYExcluyeLaSolicitudActual() {
        String proveedorId = "prov-propuesta-1";
        String solicitudId = "sol-propuesta-1";
        LocalDate fecha = LocalDate.now().plusDays(7);
        String diaCodigo = obtenerCodigoDiaSemana(fecha.getDayOfWeek().getValue());
        SolicitudServicio solicitud = SolicitudServicio.builder()
                .id(solicitudId)
                .proveedorId(proveedorId)
                .servicioId("serv-propuesta-1")
                .servicioNombre("Servicio con duración conservada")
                .servicioDuracionMinutos(50)
                .fechaHoraInicio(fecha.atTime(9, 0))
                .fechaHoraFin(fecha.atTime(9, 50))
                .estado("Pendiente")
                .build();

        when(solicitudServicioRepository.findById(solicitudId)).thenReturn(Optional.of(solicitud));
        when(disponibilidadRepository.existsByProveedorIdAndTipoAndFechaInicioLessThanEqualAndFechaFinGreaterThanEqual(
                proveedorId, "N", fecha, fecha)).thenReturn(false);
        when(disponibilidadRepository.findByProveedorIdAndTipoAndDiaSemana(proveedorId, "D", diaCodigo))
                .thenReturn(List.of(Disponibilidad.builder()
                        .proveedorId(proveedorId)
                        .diaSemana(diaCodigo)
                        .horaInicio(LocalTime.of(8, 0))
                        .horaFin(LocalTime.of(10, 30))
                        .tipo("D")
                        .build()));
        when(solicitudServicioRepository.findByProveedorIdAndEstadoInAndFechaHoraInicioBetween(
                eq(proveedorId), eq(Set.of("Aceptada")), eq(fecha.atStartOfDay().minusHours(24)), eq(fecha.atTime(23, 59, 59))))
                .thenReturn(List.of(solicitud));

        List<com.bienestar.backend.dto.SlotHorarioDTO> slots =
                service.consultarSlotsContrapropuesta(solicitudId, proveedorId, fecha);

        assertTrue(slots.stream().anyMatch(slot -> slot.getHoraInicio().equals("08:30") && slot.getHoraFin().equals("09:20")));
        assertTrue(slots.stream().noneMatch(slot -> slot.getHoraInicio().equals("09:00")));
        assertTrue(slots.stream().allMatch(slot -> slot.getHoraInicio().endsWith(":00") || slot.getHoraInicio().endsWith(":30")));
        verify(solicitudServicioRepository).findByProveedorIdAndEstadoInAndFechaHoraInicioBetween(
                eq(proveedorId), eq(Set.of("Aceptada")), eq(fecha.atStartOfDay().minusHours(24)), eq(fecha.atTime(23, 59, 59)));

        LocalDate otraFecha = fecha.plusDays(1);
        when(disponibilidadRepository.findByProveedorIdAndTipoAndDiaSemana(
                proveedorId, "D", obtenerCodigoDiaSemana(otraFecha.getDayOfWeek().getValue())))
                .thenReturn(List.of(Disponibilidad.builder()
                        .horaInicio(LocalTime.of(8, 0))
                        .horaFin(LocalTime.of(10, 30))
                        .tipo("D")
                        .build()));

        List<com.bienestar.backend.dto.SlotHorarioDTO> slotsOtroDia =
                service.consultarSlotsContrapropuesta(solicitudId, proveedorId, otraFecha);
        assertTrue(slotsOtroDia.stream().anyMatch(slot -> slot.getHoraInicio().equals("09:00") && slot.getHoraFin().equals("09:50")));

        when(disponibilidadRepository.findByProveedorIdAndTipoAndDiaSemana(proveedorId, "D", diaCodigo))
                .thenReturn(List.of(Disponibilidad.builder()
                        .horaInicio(LocalTime.of(9, 0))
                        .horaFin(LocalTime.of(9, 50))
                        .tipo("D")
                        .build()));
        assertTrue(service.consultarSlotsContrapropuesta(solicitudId, proveedorId, fecha).isEmpty());
        assertTrue(service.consultarFechasDisponiblesContrapropuesta(solicitudId, proveedorId, fecha, fecha).isEmpty());
    }

    @Test
    void consultarSlotsContrapropuestaDeniegaAUnProveedorDistinto() {
        SolicitudServicio solicitud = SolicitudServicio.builder()
                .id("sol-propuesta-ajena")
                .proveedorId("prov-propietario")
                .estado("Pendiente")
                .build();
        when(solicitudServicioRepository.findById("sol-propuesta-ajena")).thenReturn(Optional.of(solicitud));

        assertThrows(AccesoDenegadoException.class,
                () -> service.consultarSlotsContrapropuesta(
                        "sol-propuesta-ajena",
                        "prov-ajeno",
                        LocalDate.now().plusDays(1)
                ));
    }

    @Test
    void consultarFechasDisponiblesContrapropuestaDevuelveSoloDiasConBloquesValidos() {
        String proveedorId = "prov-fechas-propuesta";
        String solicitudId = "sol-fechas-propuesta";
        LocalDate desde = LocalDate.now().plusDays(10);
        LocalDate fechaBloqueada = desde.plusDays(1);
        LocalDate hasta = desde.plusDays(2);
        SolicitudServicio solicitud = SolicitudServicio.builder()
                .id(solicitudId)
                .proveedorId(proveedorId)
                .servicioDuracionMinutos(50)
                .estado("Pendiente")
                .build();
        Disponibilidad franja = Disponibilidad.builder()
                .proveedorId(proveedorId)
                .horaInicio(LocalTime.of(8, 0))
                .horaFin(LocalTime.of(10, 30))
                .tipo("D")
                .build();

        when(solicitudServicioRepository.findById(solicitudId)).thenReturn(Optional.of(solicitud));
        when(disponibilidadRepository.existsByProveedorIdAndTipoAndFechaInicioLessThanEqualAndFechaFinGreaterThanEqual(
                eq(proveedorId), eq("N"), any(LocalDate.class), any(LocalDate.class)))
                .thenAnswer(invocacion -> invocacion.getArgument(2, LocalDate.class).equals(fechaBloqueada));
        when(disponibilidadRepository.findByProveedorIdAndTipoAndDiaSemana(eq(proveedorId), eq("D"), any()))
                .thenReturn(List.of(franja));
        when(solicitudServicioRepository.findByProveedorIdAndEstadoInAndFechaHoraInicioBetween(
                eq(proveedorId), eq(Set.of("Aceptada")), any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenReturn(List.of());

        List<LocalDate> fechas = service.consultarFechasDisponiblesContrapropuesta(
                solicitudId,
                proveedorId,
                desde,
                hasta
        );

        assertEquals(List.of(desde, hasta), fechas);
    }

    @Test
    void consultarFechasDisponiblesContrapropuestaRechazaRangosMayoresA31Dias() {
        LocalDate desde = LocalDate.now().plusDays(1);

        assertThrows(IllegalArgumentException.class,
                () -> service.consultarFechasDisponiblesContrapropuesta(
                        "sol-fechas-rango",
                        "prov-fechas-rango",
                        desde,
                        desde.plusDays(31)
                ));
    }

    private SolicitudServicioRequestDTO prepararReglasDeAgenda(LocalDateTime fechaHora) {
        Usuario cliente = Usuario.builder().id("cliente-reglas").rol(RolUsuario.CLIENTE).nombre("Ana").apellido("Prueba").build();
        when(usuarioRepository.findById("cliente-reglas")).thenReturn(Optional.of(cliente));
        when(proveedorRepository.findById("prov-reglas")).thenReturn(Optional.of(Proveedor.builder().id("prov-reglas").build()));
        when(servicioRepository.findById("serv-reglas")).thenReturn(Optional.of(
                Servicio.builder().id("serv-reglas").proveedorId("prov-reglas").nombre("Masaje").duracionMinutos(60)
                        .precio(new BigDecimal("80000")).estado("ACTIVO").build()));
        return SolicitudServicioRequestDTO.builder()
                .proveedorId("prov-reglas").servicioId("serv-reglas").fechaHora(fechaHora)
                .direccion("Calle 5 # 10-20").barrio("San Fernando").build();
    }

    @Test
    void exigeAnticipacionMinimaYHorizonteMaximoDeReserva() {
        IllegalArgumentException pronto = assertThrows(IllegalArgumentException.class, () -> service.crearSolicitud(
                prepararReglasDeAgenda(LocalDateTime.now().plusMinutes(30)), "cliente-reglas"));
        assertTrue(pronto.getMessage().contains("anticipación"));

        IllegalArgumentException lejana = assertThrows(IllegalArgumentException.class, () -> service.crearSolicitud(
                prepararReglasDeAgenda(LocalDate.now().plusDays(120).atTime(10, 0)), "cliente-reglas"));
        assertTrue(lejana.getMessage().contains("90 días"));
    }

    @Test
    void impideCitasPropiasSolapadasYAcaparamientoDePendientes() {
        LocalDateTime inicio = LocalDate.now().plusDays(3).atTime(10, 0);
        SolicitudServicio propia = SolicitudServicio.builder().id("propia").clienteId("cliente-reglas").estado("Aceptada")
                .fechaHoraInicio(inicio.plusMinutes(30)).fechaHoraFin(inicio.plusMinutes(90)).build();
        when(solicitudServicioRepository.findByClienteId("cliente-reglas")).thenReturn(List.of(propia));
        IllegalArgumentException solapada = assertThrows(IllegalArgumentException.class, () -> service.crearSolicitud(
                prepararReglasDeAgenda(inicio), "cliente-reglas"));
        assertTrue(solapada.getMessage().contains("se cruza"));

        List<SolicitudServicio> pendientes = java.util.stream.IntStream.range(0, 3)
                .mapToObj(i -> SolicitudServicio.builder().id("p" + i).clienteId("cliente-reglas").estado("Pendiente")
                        .fechaHoraInicio(inicio.plusDays(i + 1)).fechaHoraFin(inicio.plusDays(i + 1).plusHours(1)).build())
                .toList();
        when(solicitudServicioRepository.findByClienteId("cliente-reglas")).thenReturn(pendientes);
        IllegalArgumentException acaparamiento = assertThrows(IllegalArgumentException.class, () -> service.crearSolicitud(
                prepararReglasDeAgenda(inicio), "cliente-reglas"));
        assertTrue(acaparamiento.getMessage().contains("máximo 3"));
        verify(usuarioRepository, org.mockito.Mockito.atLeastOnce()).findByIdForUpdate("prov-reglas");
    }

    @Test
    void bloqueaClienteYProveedorEnOrdenFijoAntesDeValidarLaAgenda() {
        LocalDateTime inicio = LocalDate.now().plusDays(3).atTime(10, 0);
        when(solicitudServicioRepository.findByClienteId("cliente-reglas")).thenReturn(List.of());
        try {
            service.crearSolicitud(prepararReglasDeAgenda(inicio), "cliente-reglas");
        } catch (RuntimeException ignorada) {
            assertNotNull(ignorada.getMessage());
        }
        org.mockito.InOrder orden = org.mockito.Mockito.inOrder(usuarioRepository, solicitudServicioRepository);
        orden.verify(usuarioRepository).findByIdForUpdate("cliente-reglas");
        orden.verify(usuarioRepository).findByIdForUpdate("prov-reglas");
        orden.verify(solicitudServicioRepository).findByClienteId("cliente-reglas");
    }
}
