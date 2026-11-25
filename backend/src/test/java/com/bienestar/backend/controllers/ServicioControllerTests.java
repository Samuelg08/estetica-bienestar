package com.bienestar.backend.controllers;

import com.bienestar.backend.exceptions.GlobalExceptionHandler;
import com.bienestar.backend.dto.CambioEstadoServicioRequestDTO;
import com.bienestar.backend.dto.ServicioRequestDTO;
import com.bienestar.backend.dto.ServicioResponseDTO;
import com.bienestar.backend.exceptions.ServicioAjenoException;
import com.bienestar.backend.services.IServicioService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ServicioControllerTests {

    private MockMvc mockMvc;
    private IServicioService servicioService;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        servicioService = mock(IServicioService.class);
        ServicioController controller = new ServicioController(servicioService);

        Jwt jwtMock = new Jwt(
                "token-test",
                Instant.now(),
                Instant.now().plusSeconds(3600),
                Map.of("alg", "none"),
                Map.of("sub", "proveedor-001", "rol", "PROVEEDOR")
        );

        HandlerMethodArgumentResolver jwtResolver = new HandlerMethodArgumentResolver() {
            @Override
            public boolean supportsParameter(MethodParameter parameter) {
                return parameter.getParameterType().equals(Jwt.class);
            }

            @Override
            public Object resolveArgument(MethodParameter parameter,
                                          ModelAndViewContainer mavContainer,
                                          NativeWebRequest webRequest,
                                          WebDataBinderFactory binderFactory) {
                return jwtMock;
            }
        };

        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(jwtResolver)
                .build();

        objectMapper = new ObjectMapper();
    }

    @Test
    void crearServicioRetorna201CuandoEsValidoYPropio() throws Exception {
        ServicioRequestDTO request = requestValido();
        ServicioResponseDTO response = responseValido("serv-1", "proveedor-001");

        when(servicioService.registrarServicio(any(ServicioRequestDTO.class), eq("proveedor-001")))
                .thenReturn(response);

        mockMvc.perform(post("/api/services")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value("serv-1"))
                .andExpect(jsonPath("$.proveedorId").value("proveedor-001"));

        verify(servicioService).registrarServicio(any(ServicioRequestDTO.class), eq("proveedor-001"));
    }

    @Test
    void crearServicioRetorna403CuandoProveedorEnBodyEsAjeno() throws Exception {
        ServicioRequestDTO request = requestValido();
        request.setNombre("Prueba E4");
        request.setProveedorId("proveedor-otro");

        mockMvc.perform(post("/api/services")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.error").value("Forbidden"))
                .andExpect(jsonPath("$.message").value("No tienes permiso para gestionar un servicio que pertenece a otro proveedor"));

        verify(servicioService, never()).registrarServicio(any(ServicioRequestDTO.class), any());
    }

    @Test
    void crearServicioRetorna403CuandoProveedorEnParamEsAjeno() throws Exception {
        ServicioRequestDTO request = requestValido();
        request.setNombre("Prueba E4");

        mockMvc.perform(post("/api/services")
                        .param("proveedorId", "proveedor-otro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        verify(servicioService, never()).registrarServicio(any(ServicioRequestDTO.class), any());
    }

    @Test
    void actualizarServicioRetorna403CuandoProveedorEnBodyEsAjeno() throws Exception {
        ServicioRequestDTO request = requestValido();
        request.setProveedorId("proveedor-otro");

        mockMvc.perform(put("/api/services/serv-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        verify(servicioService, never()).actualizarServicio(any(), any(), any());
    }

    @Test
    void cambiarEstadoRetorna403CuandoProveedorEnBodyEsAjeno() throws Exception {
        CambioEstadoServicioRequestDTO request = CambioEstadoServicioRequestDTO.builder()
                .estado("INACTIVO")
                .proveedorId("proveedor-otro")
                .build();

        mockMvc.perform(patch("/api/services/serv-1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        verify(servicioService, never()).cambiarEstadoServicio(any(), any(), any());
    }

    private ServicioRequestDTO requestValido() {
        return ServicioRequestDTO.builder()
                .nombre("Masaje relajante")
                .categoria("Masajes Corporales")
                .descripcion("Sesión de relajación")
                .duracionMinutos(60)
                .precio(new BigDecimal("95000.00"))
                .estado("ACTIVO")
                .build();
    }

    private ServicioResponseDTO responseValido(String id, String proveedorId) {
        return ServicioResponseDTO.builder()
                .id(id)
                .nombre("Masaje relajante")
                .categoria("Masajes Corporales")
                .descripcion("Sesión de relajación")
                .duracionMinutos(60)
                .precio(new BigDecimal("95000.00"))
                .estado("ACTIVO")
                .proveedorId(proveedorId)
                .build();
    }
}
