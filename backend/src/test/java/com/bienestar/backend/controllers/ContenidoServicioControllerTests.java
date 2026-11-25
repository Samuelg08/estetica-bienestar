package com.bienestar.backend.controllers;

import com.bienestar.backend.exceptions.GlobalExceptionHandler;
import com.bienestar.backend.dto.InsumoRequestDTO;
import com.bienestar.backend.dto.InsumoResponseDTO;
import com.bienestar.backend.dto.MultimediaRequestDTO;
import com.bienestar.backend.dto.MultimediaResponseDTO;
import com.bienestar.backend.exceptions.ServicioAjenoException;
import com.bienestar.backend.services.IContenidoServicioService;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityNotFoundException;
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

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ContenidoServicioControllerTests {

    private MockMvc mockMvc;
    private IContenidoServicioService contenidoServicioService;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        contenidoServicioService = mock(IContenidoServicioService.class);
        ContenidoServicioController controller = new ContenidoServicioController(contenidoServicioService);

        Jwt jwtMock = new Jwt(
                "token-test",
                Instant.now(),
                Instant.now().plusSeconds(3600),
                Map.of("alg", "none"),
                Map.of("sub", "prov-1", "rol", "PROVEEDOR")
        );

        HandlerMethodArgumentResolver jwtResolver = new HandlerMethodArgumentResolver() {
            @Override
            public boolean supportsParameter(MethodParameter parameter) {
                return parameter.getParameterType().isAssignableFrom(Jwt.class);
            }

            @Override
            public Object resolveArgument(MethodParameter parameter, ModelAndViewContainer mavContainer,
                                          NativeWebRequest webRequest, WebDataBinderFactory binderFactory) {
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
    void listarInsumosRetorna200YLista() throws Exception {
        when(contenidoServicioService.listarInsumos("serv-1", "prov-1")).thenReturn(List.of(
                new InsumoResponseDTO("ins-1", "Aceite relajante"),
                new InsumoResponseDTO("ins-2", "Velas aromáticas")
        ));

        mockMvc.perform(get("/api/services/serv-1/insumos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value("ins-1"))
                .andExpect(jsonPath("$[0].nombre").value("Aceite relajante"));
    }

    @Test
    void agregarInsumoRetorna201CuandoDatosSonValidos() throws Exception {
        InsumoRequestDTO request = new InsumoRequestDTO("Aceite relajante");
        InsumoResponseDTO respuesta = new InsumoResponseDTO("ins-1", "Aceite relajante");

        when(contenidoServicioService.agregarInsumo(eq("serv-1"), any(InsumoRequestDTO.class), eq("prov-1")))
                .thenReturn(respuesta);

        mockMvc.perform(post("/api/services/serv-1/insumos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value("ins-1"))
                .andExpect(jsonPath("$.nombre").value("Aceite relajante"));
    }

    @Test
    void agregarInsumoRetorna400CuandoNombreExcedeLongitudPermitida() throws Exception {
        InsumoRequestDTO request = new InsumoRequestDTO("Nombre excesivamente largo que sobrepasa el limite de caracteres");

        mockMvc.perform(post("/api/services/serv-1/insumos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.nombre").exists());
    }

    @Test
    void agregarInsumoRetorna400CuandoNombreEstaVacio() throws Exception {
        InsumoRequestDTO request = new InsumoRequestDTO("    ");

        mockMvc.perform(post("/api/services/serv-1/insumos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.nombre").exists());
    }

    @Test
    void eliminarInsumoRetorna204() throws Exception {
        mockMvc.perform(delete("/api/services/serv-1/insumos/ins-1"))
                .andExpect(status().isNoContent());

        verify(contenidoServicioService).eliminarInsumo("serv-1", "ins-1", "prov-1");
    }

    @Test
    void listarMultimediaRetorna200YLista() throws Exception {
        when(contenidoServicioService.listarMultimedia("serv-1", "prov-1")).thenReturn(List.of(
                new MultimediaResponseDTO("med-1", "Foto cabina", "https://cdn.aura.com/cabina.jpg", "F")
        ));

        mockMvc.perform(get("/api/services/serv-1/multimedia"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value("med-1"))
                .andExpect(jsonPath("$[0].nombre").value("Foto cabina"))
                .andExpect(jsonPath("$[0].tipo").value("F"));
    }

    @Test
    void agregarMultimediaRetorna201CuandoDatosSonValidos() throws Exception {
        MultimediaRequestDTO request = new MultimediaRequestDTO("Video demostrativo", "https://video.aura.com/demo.mp4", "V");
        MultimediaResponseDTO respuesta = new MultimediaResponseDTO("med-2", "Video demostrativo", "https://video.aura.com/demo.mp4", "V");

        when(contenidoServicioService.agregarMultimedia(eq("serv-1"), any(MultimediaRequestDTO.class), eq("prov-1")))
                .thenReturn(respuesta);

        mockMvc.perform(post("/api/services/serv-1/multimedia")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value("med-2"))
                .andExpect(jsonPath("$.nombre").value("Video demostrativo"))
                .andExpect(jsonPath("$.tipo").value("V"));
    }

    @Test
    void agregarMultimediaRetorna400CuandoTipoEsInvalido() throws Exception {
        String jsonInvalido = "{\"nombre\":\"Foto\",\"url\":\"https://ejemplo.com/f.jpg\",\"tipo\":\"X\"}";

        mockMvc.perform(post("/api/services/serv-1/multimedia")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonInvalido))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.tipo").exists());
    }

    @Test
    void agregarMultimediaRetorna400CuandoUrlEstaVacia() throws Exception {
        MultimediaRequestDTO request = new MultimediaRequestDTO("Foto", "   ", "F");

        mockMvc.perform(post("/api/services/serv-1/multimedia")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.url").exists());
    }

    @Test
    void eliminarMultimediaRetorna204() throws Exception {
        mockMvc.perform(delete("/api/services/serv-1/multimedia/med-1"))
                .andExpect(status().isNoContent());

        verify(contenidoServicioService).eliminarMultimedia("serv-1", "med-1", "prov-1");
    }

    @Test
    void retorna403CuandoServicioEsAjeno() throws Exception {
        doThrow(new ServicioAjenoException())
                .when(contenidoServicioService).listarInsumos("serv-ajeno", "prov-1");

        mockMvc.perform(get("/api/services/serv-ajeno/insumos"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.message").value("No tienes permiso para gestionar un servicio que pertenece a otro proveedor"));
    }

    @Test
    void retorna404CuandoServicioOElementoNoExiste() throws Exception {
        doThrow(new EntityNotFoundException("El servicio solicitado no existe"))
                .when(contenidoServicioService).listarInsumos("serv-inexistente", "prov-1");

        mockMvc.perform(get("/api/services/serv-inexistente/insumos"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("El servicio solicitado no existe"));
    }

    @Test
    void agregarMultimediaRetorna400CuandoLaExtensionNoEsAdmitida() throws Exception {
        String jsonInvalido = "{\"nombre\":\"Foto\",\"url\":\"https://ejemplo.com/documento.pdf\",\"tipo\":\"F\"}";

        mockMvc.perform(post("/api/services/serv-1/multimedia")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonInvalido))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.url").exists());
    }
}
