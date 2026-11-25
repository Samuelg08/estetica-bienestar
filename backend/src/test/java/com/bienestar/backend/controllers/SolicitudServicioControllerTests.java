package com.bienestar.backend.controllers;

import com.bienestar.backend.exceptions.GlobalExceptionHandler;
import com.bienestar.backend.dto.FiltroSolicitudClienteDTO;
import com.bienestar.backend.dto.PaginaResponseDTO;
import com.bienestar.backend.dto.SolicitudServicioRequestDTO;
import com.bienestar.backend.dto.SolicitudServicioResponseDTO;
import com.bienestar.backend.exceptions.HorarioNoDisponibleException;
import com.bienestar.backend.services.ISolicitudServicioService;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class SolicitudServicioControllerTests {

    private MockMvc mockMvc;
    private ISolicitudServicioService solicitudServicioService;
    private ObjectMapper objectMapper;
    private SolicitudServicioController controller;

    @BeforeEach
    void setUp() {
        solicitudServicioService = mock(ISolicitudServicioService.class);
        controller = new SolicitudServicioController(solicitudServicioService);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
                .build();
        Jwt jwt = new Jwt("token-value", Instant.now(), Instant.now().plusSeconds(3600),
                Map.of("alg", "none"), Map.of("sub", "cliente-1", "rol", "CLIENTE"));
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt));
        objectMapper = new ObjectMapper();
        objectMapper.findAndRegisterModules();
    }

    @Test
    void creacionSolicitudRetorna400CuandoFaltanDatosObligatorios() throws Exception {
        String jsonIncompleto = "{}";

        mockMvc.perform(post("/api/solicitudes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonIncompleto))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.proveedorId").exists())
                .andExpect(jsonPath("$.errors.servicioId").exists())
                .andExpect(jsonPath("$.errors.fechaHora").exists())
                .andExpect(jsonPath("$.errors.direccion").exists())
                .andExpect(jsonPath("$.errors.barrio").exists());
    }

    @Test
    void creacionSolicitudDirectaRetorna201YDatosDeSolicitud() {
        LocalDateTime fechaFutura = LocalDateTime.now().plusDays(7).withHour(10).withMinute(0).withSecond(0).withNano(0);
        SolicitudServicioRequestDTO request = SolicitudServicioRequestDTO.builder()
                .proveedorId("prov-1")
                .servicioId("serv-1")
                .fechaHora(fechaFutura)
                .direccion("Calle 5 # 38 - 25")
                .barrio("Tequendama")
                .build();

        SolicitudServicioResponseDTO responseMock = SolicitudServicioResponseDTO.builder()
                .id("sol-123")
                .clienteId("cliente-1")
                .proveedorId("prov-1")
                .servicioId("serv-1")
                .servicioNombre("Masaje Relajante")
                .servicioPrecio(new BigDecimal("90000.00"))
                .servicioDuracionMinutos(60)
                .fechaHoraInicio(fechaFutura)
                .fechaHoraFin(fechaFutura.plusHours(1))
                .direccionAtencion("Calle 5 # 38 - 25")
                .barrio("Tequendama")
                .estado("Pendiente")
                .fechaCreacion(LocalDateTime.now())
                .fechaUltimaActualizacion(LocalDateTime.now())
                .build();

        when(solicitudServicioService.crearSolicitud(any(SolicitudServicioRequestDTO.class), eq("cliente-1")))
                .thenReturn(responseMock);

        Jwt jwt = new Jwt("token-value", Instant.now(), Instant.now().plusSeconds(3600),
                Map.of("alg", "none"), Map.of("sub", "cliente-1", "rol", "CLIENTE"));

        ResponseEntity<SolicitudServicioResponseDTO> respuesta = controller.crearSolicitud(request, jwt);

        assertEquals(201, respuesta.getStatusCode().value());
        assertNotNull(respuesta.getBody());
        assertEquals("sol-123", respuesta.getBody().getId());
        assertEquals("Pendiente", respuesta.getBody().getEstado());
        assertEquals(new BigDecimal("90000.00"), respuesta.getBody().getServicioPrecio());
        assertEquals(60, respuesta.getBody().getServicioDuracionMinutos());
    }

    @Test
    void manejadorExcepcionesRetorna400CuandoHorarioNoEstaDisponible() {
        GlobalExceptionHandler handler = new GlobalExceptionHandler();
        HorarioNoDisponibleException ex = new HorarioNoDisponibleException("El horario solicitado no se encuentra disponible");

        var response = handler.manejarHorarioNoDisponible(ex);

        assertEquals(400, response.getStatusCode().value());
        assertEquals(400, response.getBody().status());
        assertEquals("El horario solicitado no se encuentra disponible", response.getBody().message());
    }

    @Test
    void manejadorExcepcionesRetorna403CuandoAccesoEsDenegado() {
        GlobalExceptionHandler handler = new GlobalExceptionHandler();
        com.bienestar.backend.exceptions.AccesoDenegadoException ex =
                new com.bienestar.backend.exceptions.AccesoDenegadoException("No está autorizado para crear solicitudes en nombre de otro cliente");

        var response = handler.manejarAccesoDenegado(ex);

        assertEquals(403, response.getStatusCode().value());
        assertEquals(403, response.getBody().status());
        assertEquals("No está autorizado para crear solicitudes en nombre de otro cliente", response.getBody().message());
    }

    @AfterEach
    void limpiarContexto() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void listadoRetornaPaginaConParametrosPorDefecto() throws Exception {
        PaginaResponseDTO<SolicitudServicioResponseDTO> pagina = PaginaResponseDTO.<SolicitudServicioResponseDTO>builder()
                .contenido(List.of(SolicitudServicioResponseDTO.builder().id("s1").estado("Pendiente").build()))
                .pagina(0).tamano(10).totalElementos(1).totalPaginas(1).build();
        when(solicitudServicioService.consultarSolicitudesCliente(eq("cliente-1"), argThat(f ->
                f.getTamano() == 10 && f.getPagina() == 0 && "fechaCreacion".equals(f.getOrden())
                        && "desc".equals(f.getDireccion()) && f.getEstado() == null)))
                .thenReturn(pagina);

        mockMvc.perform(get("/api/solicitudes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.contenido[0].id").value("s1"))
                .andExpect(jsonPath("$.totalElementos").value(1))
                .andExpect(jsonPath("$.totalPaginas").value(1));
    }

    @Test
    void listadoRetorna400CuandoTamanoSuperaElMaximo() throws Exception {
        mockMvc.perform(get("/api/solicitudes").param("tamano", "51"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void listadoRetorna400CuandoTamanoNoEsNumerico() throws Exception {
        mockMvc.perform(get("/api/solicitudes").param("tamano", "abc"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void listadoRetorna400CuandoPaginaEsNegativa() throws Exception {
        mockMvc.perform(get("/api/solicitudes").param("pagina", "-1"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void listadoRetorna400CuandoElEstadoNoEsValido() throws Exception {
        when(solicitudServicioService.consultarSolicitudesCliente(eq("cliente-1"), any(FiltroSolicitudClienteDTO.class)))
                .thenThrow(new IllegalArgumentException("El estado de filtro no es válido"));

        mockMvc.perform(get("/api/solicitudes").param("estado", "Xyz"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void detalleRetorna200ConEstadoYFechas() throws Exception {
        when(solicitudServicioService.consultarDetalleSolicitud("s1", "cliente-1")).thenReturn(
                SolicitudServicioResponseDTO.builder().id("s1").estado("Rechazada").motivoRechazo("Sin cupo")
                        .fechaCreacion(LocalDateTime.of(2026, 10, 20, 9, 0))
                        .fechaUltimaActualizacion(LocalDateTime.of(2026, 10, 20, 10, 0)).build());

        mockMvc.perform(get("/api/solicitudes/s1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("Rechazada"))
                .andExpect(jsonPath("$.motivoRechazo").value("Sin cupo"))
                .andExpect(jsonPath("$.fechaCreacion").exists())
                .andExpect(jsonPath("$.fechaUltimaActualizacion").exists());
    }

    @Test
    void detalleDeSolicitudAjenaRetorna403SinDatos() throws Exception {
        when(solicitudServicioService.consultarDetalleSolicitud("s9", "cliente-1"))
                .thenThrow(new com.bienestar.backend.exceptions.AccesoDenegadoException("No tiene acceso a esta solicitud"));

        mockMvc.perform(get("/api/solicitudes/s9"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.id").doesNotExist())
                .andExpect(jsonPath("$.servicioNombre").doesNotExist());
    }

    @Test
    void detalleInexistenteRetorna404() throws Exception {
        when(solicitudServicioService.consultarDetalleSolicitud("nope", "cliente-1"))
                .thenThrow(new EntityNotFoundException("La solicitud especificada no existe"));

        mockMvc.perform(get("/api/solicitudes/nope"))
                .andExpect(status().isNotFound());
    }

    @Test
    void rutaDeProveedoresSigueResolviendoseFrenteAlDetalle() throws Exception {
        when(solicitudServicioService.listarProveedoresDisponibles()).thenReturn(List.of());

        mockMvc.perform(get("/api/solicitudes/proveedores"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    void consultarSlotsDisponiblesRetorna200ConListaDeSlots() throws Exception {
        when(solicitudServicioService.consultarSlotsDisponibles(
                eq("prov-1"),
                eq("serv-1"),
                eq(java.time.LocalDate.of(2026, 11, 20))
        )).thenReturn(List.of(
                com.bienestar.backend.dto.SlotHorarioDTO.builder().horaInicio("08:30").horaFin("09:30").build(),
                com.bienestar.backend.dto.SlotHorarioDTO.builder().horaInicio("10:00").horaFin("11:00").build()
        ));

        mockMvc.perform(get("/api/solicitudes/slots-disponibles")
                        .param("proveedorId", "prov-1")
                        .param("servicioId", "serv-1")
                        .param("fecha", "2026-11-20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].horaInicio").value("08:30"))
                .andExpect(jsonPath("$[0].horaFin").value("09:30"))
                .andExpect(jsonPath("$[1].horaInicio").value("10:00"))
                .andExpect(jsonPath("$[1].horaFin").value("11:00"));
    }
}