package com.bienestar.backend.controllers;

import com.bienestar.backend.exceptions.GlobalExceptionHandler;
import com.bienestar.backend.dto.AceptarSolicitudDTO;
import com.bienestar.backend.dto.CancelarSolicitudDTO;
import com.bienestar.backend.dto.CompletarSolicitudDTO;
import com.bienestar.backend.dto.ContrapropuestaSolicitudDTO;
import com.bienestar.backend.dto.RechazarSolicitudDTO;
import com.bienestar.backend.dto.SolicitudServicioResponseDTO;
import com.bienestar.backend.exceptions.EstadoSolicitudInvalidoException;
import com.bienestar.backend.services.ISolicitudServicioService;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.OptimisticLockException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class SolicitudServicioTransicionesControllerTests {

    private MockMvc mockMvc;
    private ISolicitudServicioService solicitudServicioService;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        solicitudServicioService = mock(ISolicitudServicioService.class);
        SolicitudServicioController controller = new SolicitudServicioController(solicitudServicioService);

        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
                .build();

        Jwt jwt = new Jwt("token-value", Instant.now(), Instant.now().plusSeconds(3600),
                Map.of("alg", "none"), Map.of("sub", "user-auth-1", "rol", "PROVEEDOR"));
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt));

        objectMapper = new ObjectMapper();
        objectMapper.findAndRegisterModules();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void aceptarSolicitudRetorna200() throws Exception {
        SolicitudServicioResponseDTO responseMock = SolicitudServicioResponseDTO.builder()
                .id("sol-1")
                .estado("Aceptada")
                .build();

        when(solicitudServicioService.aceptarSolicitud(eq("sol-1"), eq("user-auth-1"), any()))
                .thenReturn(responseMock);

        mockMvc.perform(patch("/api/solicitudes/sol-1/aceptar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"observaciones\":\"Listo\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("sol-1"))
                .andExpect(jsonPath("$.estado").value("Aceptada"));
    }

    @Test
    void rechazarSolicitudRetorna400CuandoMotivoEstaVacio() throws Exception {
        mockMvc.perform(patch("/api/solicitudes/sol-1/rechazar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivoRechazo\":\"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void rechazarSolicitudRetorna200CuandoMotivoEsValido() throws Exception {
        SolicitudServicioResponseDTO responseMock = SolicitudServicioResponseDTO.builder()
                .id("sol-1")
                .estado("Rechazada")
                .motivoRechazo("Sin disponibilidad")
                .build();

        when(solicitudServicioService.rechazarSolicitud(eq("sol-1"), eq("user-auth-1"), any(RechazarSolicitudDTO.class)))
                .thenReturn(responseMock);

        mockMvc.perform(patch("/api/solicitudes/sol-1/rechazar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivoRechazo\":\"Sin disponibilidad\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("Rechazada"))
                .andExpect(jsonPath("$.motivoRechazo").value("Sin disponibilidad"));
    }

    @Test
    void contrapropuestaRetorna200ConNuevaFecha() throws Exception {
        SolicitudServicioResponseDTO responseMock = SolicitudServicioResponseDTO.builder()
                .id("sol-1")
                .estado("Contrapropuesta")
                .build();

        when(solicitudServicioService.proponerContrapropuesta(eq("sol-1"), eq("user-auth-1"), any(ContrapropuestaSolicitudDTO.class)))
                .thenReturn(responseMock);

        String json = objectMapper.writeValueAsString(Map.of(
                "nuevaFechaHora", LocalDateTime.now().plusDays(2).toString(),
                "nota", "Propongo este nuevo horario"
        ));

        mockMvc.perform(patch("/api/solicitudes/sol-1/contrapropuesta")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("Contrapropuesta"));
    }

    @Test
    void fechaDeContrapropuestaMalformadaDevuelveMensajeDeFormatoNeutro() throws Exception {
        mockMvc.perform(patch("/api/solicitudes/sol-1/contrapropuesta")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nuevaFechaHora\":\"fecha-invalida\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(
                        "El cuerpo de la solicitud tiene un formato inválido o contiene datos con formato incorrecto"));
    }

    @Test
    void cancelarSolicitudRetorna200() throws Exception {
        SolicitudServicioResponseDTO responseMock = SolicitudServicioResponseDTO.builder()
                .id("sol-1")
                .estado("Cancelada")
                .motivoCancelacion("Inconveniente")
                .build();

        when(solicitudServicioService.cancelarSolicitud(eq("sol-1"), eq("user-auth-1"), any()))
                .thenReturn(responseMock);

        mockMvc.perform(patch("/api/solicitudes/sol-1/cancelar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\":\"Inconveniente\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("Cancelada"));
    }

    @Test
    void completarSolicitudRetorna200() throws Exception {
        SolicitudServicioResponseDTO responseMock = SolicitudServicioResponseDTO.builder()
                .id("sol-1")
                .estado("Completada")
                .build();

        when(solicitudServicioService.completarSolicitud(eq("sol-1"), eq("user-auth-1"), any()))
                .thenReturn(responseMock);

        mockMvc.perform(patch("/api/solicitudes/sol-1/completar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("Completada"));
    }

    @Test
    void transicionInvalidaRetorna409Conflict() throws Exception {
        when(solicitudServicioService.aceptarSolicitud(eq("sol-1"), eq("user-auth-1"), any()))
                .thenThrow(new EstadoSolicitudInvalidoException("Solo se pueden aceptar solicitudes en estado 'Pendiente' o 'Contrapropuesta'"));

        mockMvc.perform(patch("/api/solicitudes/sol-1/aceptar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("Solo se pueden aceptar solicitudes en estado 'Pendiente' o 'Contrapropuesta'"));
    }

    @Test
    void concurrenciaOptimistaRetorna409ConflictConMensajeDescriptivo() throws Exception {
        when(solicitudServicioService.aceptarSolicitud(eq("sol-1"), eq("user-auth-1"), any()))
                .thenThrow(new ObjectOptimisticLockingFailureException("SolicitudServicio", "sol-1"));

        mockMvc.perform(patch("/api/solicitudes/sol-1/aceptar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("La solicitud fue modificada por otro usuario o proceso simultáneamente. Por favor, recarga la información para ver el estado actual."));
    }

    @Test
    void optimiscticLockExceptionDirectaRetorna409Conflict() throws Exception {
        when(solicitudServicioService.cancelarSolicitud(eq("sol-1"), eq("user-auth-1"), any()))
                .thenThrow(new OptimisticLockException("Conflicto de versión"));

        mockMvc.perform(patch("/api/solicitudes/sol-1/cancelar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\":\"Conflicto de prueba\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("La solicitud fue modificada por otro usuario o proceso simultáneamente. Por favor, recarga la información para ver el estado actual."));
    }

    @Test
    void cancelarSolicitudSinMotivoRetorna400BadRequest() throws Exception {
        mockMvc.perform(patch("/api/solicitudes/sol-1/cancelar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("El motivo de cancelación es obligatorio"));
    }

    @Test
    void cancelarSolicitudConMotivoVacioRetorna400BadRequest() throws Exception {
        mockMvc.perform(patch("/api/solicitudes/sol-1/cancelar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("El motivo de cancelación es obligatorio"));
    }

    @Test
    void cancelarSolicitudConMotivoSoloEspaciosRetorna400BadRequest() throws Exception {
        mockMvc.perform(patch("/api/solicitudes/sol-1/cancelar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\":\"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("El motivo de cancelación es obligatorio"));
    }

    @Test
    void cancelarSolicitudConMotivoDemasiadoLargoRetorna400BadRequest() throws Exception {
        String motivoLargo = "A".repeat(256);
        mockMvc.perform(patch("/api/solicitudes/sol-1/cancelar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\":\"" + motivoLargo + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("El motivo de cancelación no puede superar los 255 caracteres"));
    }

    @Test
    void aceptarContrapropuestaRetorna200() throws Exception {
        SolicitudServicioResponseDTO responseMock = SolicitudServicioResponseDTO.builder()
                .id("sol-1")
                .estado("Aceptada")
                .build();

        when(solicitudServicioService.aceptarContrapropuesta("sol-1", "user-auth-1"))
                .thenReturn(responseMock);

        mockMvc.perform(patch("/api/solicitudes/sol-1/contrapropuesta/aceptar"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("sol-1"))
                .andExpect(jsonPath("$.estado").value("Aceptada"));
    }

    @Test
    void rechazarContrapropuestaSinBodyRetorna200Cancelada() throws Exception {
        SolicitudServicioResponseDTO responseMock = SolicitudServicioResponseDTO.builder()
                .id("sol-1")
                .estado("Cancelada")
                .build();

        when(solicitudServicioService.rechazarContrapropuesta(eq("sol-1"), eq("user-auth-1"), any()))
                .thenReturn(responseMock);

        mockMvc.perform(patch("/api/solicitudes/sol-1/contrapropuesta/rechazar"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("Cancelada"));
    }

    @Test
    void rechazarContrapropuestaConMotivoMuyLargoRetorna400() throws Exception {
        String motivoLargo = "A".repeat(256);
        mockMvc.perform(patch("/api/solicitudes/sol-1/contrapropuesta/rechazar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\":\"" + motivoLargo + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void aceptarContrapropuestaYaResueltaRetorna409() throws Exception {
        when(solicitudServicioService.aceptarContrapropuesta("sol-1", "user-auth-1"))
                .thenThrow(new EstadoSolicitudInvalidoException("La solicitud ya no se encuentra en estado Sugerida"));

        mockMvc.perform(patch("/api/solicitudes/sol-1/contrapropuesta/aceptar"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("La solicitud ya no se encuentra en estado Sugerida"));
    }
}
