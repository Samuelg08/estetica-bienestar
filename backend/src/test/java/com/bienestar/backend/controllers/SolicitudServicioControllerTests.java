package com.bienestar.backend.controllers;

import com.bienestar.backend.dto.SolicitudServicioRequestDTO;
import com.bienestar.backend.dto.SolicitudServicioResponseDTO;
import com.bienestar.backend.exceptions.HorarioNoDisponibleException;
import com.bienestar.backend.services.ISolicitudServicioService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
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
                .setControllerAdvice(new RegistroExceptionHandler())
                .build();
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
        SolicitudServicioRequestDTO request = SolicitudServicioRequestDTO.builder()
                .proveedorId("prov-1")
                .servicioId("serv-1")
                .fechaHora(LocalDateTime.of(2026, 10, 26, 10, 0))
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
                .fechaHoraInicio(LocalDateTime.of(2026, 10, 26, 10, 0))
                .fechaHoraFin(LocalDateTime.of(2026, 10, 26, 11, 0))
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
        RegistroExceptionHandler handler = new RegistroExceptionHandler();
        HorarioNoDisponibleException ex = new HorarioNoDisponibleException("El horario solicitado no se encuentra disponible");

        var response = handler.manejarHorarioNoDisponible(ex);

        assertEquals(400, response.getStatusCode().value());
        assertEquals(400, response.getBody().status());
        assertEquals("El horario solicitado no se encuentra disponible", response.getBody().message());
    }

    @Test
    void manejadorExcepcionesRetorna403CuandoAccesoEsDenegado() {
        RegistroExceptionHandler handler = new RegistroExceptionHandler();
        com.bienestar.backend.exceptions.AccesoDenegadoException ex =
                new com.bienestar.backend.exceptions.AccesoDenegadoException("No está autorizado para crear solicitudes en nombre de otro cliente");

        var response = handler.manejarAccesoDenegado(ex);

        assertEquals(403, response.getStatusCode().value());
        assertEquals(403, response.getBody().status());
        assertEquals("No está autorizado para crear solicitudes en nombre de otro cliente", response.getBody().message());
    }
}
