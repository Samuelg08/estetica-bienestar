package com.bienestar.backend.controllers;

import com.bienestar.backend.dto.DiaSemanaDTO;
import com.bienestar.backend.dto.DisponibilidadRequestDTO;
import com.bienestar.backend.dto.DisponibilidadResponseDTO;
import com.bienestar.backend.dto.TipoDisponibilidadDTO;
import com.bienestar.backend.entities.RolUsuario;
import com.bienestar.backend.entities.Usuario;
import com.bienestar.backend.repositories.UsuarioRepository;
import com.bienestar.backend.services.IDisponibilidadService;
import jakarta.servlet.Filter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.time.Instant;
import java.time.LocalTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:disponibilidadtestdb;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.sql.init.mode=never",
        "app.jwt.secret=test-only-secret-value-not-used-in-production-1234567890",
        "app.jwt.expiration-seconds=1800"
})
@ActiveProfiles("test")
class DisponibilidadControllerTests {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    @Qualifier("springSecurityFilterChain")
    private Filter springSecurityFilterChain;

    @Autowired
    private JwtEncoder jwtEncoder;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @MockitoBean
    private IDisponibilidadService disponibilidadService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .addFilters(springSecurityFilterChain)
                .build();
    }

    @Test
    void proveedorConsultaSuDisponibilidadYClienteOAnonimoNoPueden() throws Exception {
        String tokenProveedor = generarToken("proveedor-disp@test.com", RolUsuario.PROVEEDOR);
        String tokenCliente = generarToken("cliente-disp@test.com", RolUsuario.CLIENTE);
        when(disponibilidadService.consultar(anyString())).thenReturn(List.of(new DisponibilidadResponseDTO(
                "disp-1", TipoDisponibilidadDTO.DISPONIBLE, DiaSemanaDTO.LUNES, LocalTime.of(8, 0), LocalTime.of(12, 0), null, null)));

        mockMvc.perform(get("/api/providers/availability").header("Authorization", "Bearer " + tokenProveedor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].diaSemana").value("LUNES"));
        mockMvc.perform(get("/api/providers/availability").header("Authorization", "Bearer " + tokenCliente))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/providers/availability"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void reglaDeNegocioInvalidaRespondeBadRequestConMensaje() throws Exception {
        String tokenProveedor = generarToken("proveedor-disp2@test.com", RolUsuario.PROVEEDOR);
        when(disponibilidadService.crear(anyString(), any(DisponibilidadRequestDTO.class)))
                .thenThrow(new IllegalArgumentException("Las horas deben estar en bloques de 30 minutos (por ejemplo 08:00 u 08:30)"));

        mockMvc.perform(post("/api/providers/availability")
                        .header("Authorization", "Bearer " + tokenProveedor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tipo\":\"DISPONIBLE\",\"diaSemana\":\"LUNES\",\"horaInicio\":\"08:07\",\"horaFin\":\"11:53\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Las horas deben estar en bloques de 30 minutos (por ejemplo 08:00 u 08:30)"));
    }

    private String generarToken(String correo, RolUsuario rol) {
        Usuario existente = usuarioRepository.findByCorreo(correo).orElseGet(() ->
                usuarioRepository.saveAndFlush(Usuario.builder()
                        .correo(correo)
                        .passwordHash("hash-test")
                        .nombre("Usuario")
                        .apellido("Prueba")
                        .rol(rol)
                        .build())
        );
        Instant ahora = Instant.now();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(existente.getId())
                .issuedAt(ahora)
                .expiresAt(ahora.plusSeconds(1800))
                .claim("rol", rol.name())
                .claim("versionSesion", existente.getVersionSesion())
                .build();
        return jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }
}
