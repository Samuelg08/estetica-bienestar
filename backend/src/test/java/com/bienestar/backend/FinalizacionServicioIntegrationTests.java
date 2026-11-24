package com.bienestar.backend;

import com.bienestar.backend.entities.RolUsuario;
import com.bienestar.backend.entities.SolicitudServicio;
import com.bienestar.backend.entities.Usuario;
import com.bienestar.backend.repositories.SolicitudServicioRepository;
import com.bienestar.backend.repositories.UsuarioRepository;
import jakarta.servlet.Filter;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:finalizaciontestdb;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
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
class FinalizacionServicioIntegrationTests {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    @Qualifier("springSecurityFilterChain")
    private Filter springSecurityFilterChain;

    @Autowired
    private JwtEncoder jwtEncoder;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private SolicitudServicioRepository solicitudServicioRepository;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .addFilters(springSecurityFilterChain)
                .build();
    }

    @AfterEach
    void tearDown() {
        solicitudServicioRepository.deleteAll();
        usuarioRepository.deleteAll();
    }

    @Test
    void completarSinAutenticacionYPorClienteYPorProveedorAjenoSonDenegadosSinModificarReserva() throws Exception {
        Usuario proveedorAsignado = crearUsuario("prov-fin-1@test.com", RolUsuario.PROVEEDOR);
        Usuario otroProveedor = crearUsuario("prov-fin-2@test.com", RolUsuario.PROVEEDOR);
        Usuario clientePropietario = crearUsuario("cli-fin-1@test.com", RolUsuario.CLIENTE);
        SolicitudServicio reserva = crearReserva(clientePropietario.getId(), proveedorAsignado.getId(), "Aceptada");

        mockMvc.perform(patch("/api/solicitudes/" + reserva.getId() + "/completar"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        String tokenCliente = generarToken(clientePropietario);
        mockMvc.perform(patch("/api/solicitudes/" + reserva.getId() + "/completar")
                        .header("Authorization", "Bearer " + tokenCliente))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        String tokenOtroProveedor = generarToken(otroProveedor);
        mockMvc.perform(patch("/api/solicitudes/" + reserva.getId() + "/completar")
                        .header("Authorization", "Bearer " + tokenOtroProveedor))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        SolicitudServicio persistida = solicitudServicioRepository.findById(reserva.getId()).orElseThrow();
        assertEquals("Aceptada", persistida.getEstado());
    }

    @Test
    void proveedorPuedeRechazarSolicitudPendientePeroClienteNo() throws Exception {
        Usuario proveedor = crearUsuario("prov-rechazo@test.com", RolUsuario.PROVEEDOR);
        Usuario cliente = crearUsuario("cli-rechazo@test.com", RolUsuario.CLIENTE);
        SolicitudServicio solicitud = crearReserva(cliente.getId(), proveedor.getId(), "Pendiente");
        String ruta = "/api/solicitudes/" + solicitud.getId() + "/rechazar";
        String motivo = "{\"motivoRechazo\":\"No tengo disponibilidad en esa fecha\"}";

        mockMvc.perform(patch(ruta)
                        .header("Authorization", "Bearer " + generarToken(cliente))
                        .contentType("application/json")
                        .content(motivo))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        mockMvc.perform(patch(ruta)
                        .header("Authorization", "Bearer " + generarToken(proveedor))
                        .contentType("application/json")
                        .content(motivo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("Rechazada"))
                .andExpect(jsonPath("$.motivoRechazo").value("No tengo disponibilidad en esa fecha"));

        SolicitudServicio persistida = solicitudServicioRepository.findById(solicitud.getId()).orElseThrow();
        assertEquals("Rechazada", persistida.getEstado());
    }

    @Test
    void completarReservaEnEstadoNoAceptadaRetorna409YConservaEstado() throws Exception {
        Usuario proveedor = crearUsuario("prov-fin-est@test.com", RolUsuario.PROVEEDOR);
        Usuario cliente = crearUsuario("cli-fin-est@test.com", RolUsuario.CLIENTE);
        SolicitudServicio pendiente = crearReserva(cliente.getId(), proveedor.getId(), "Pendiente");

        String tokenProveedor = generarToken(proveedor);
        mockMvc.perform(patch("/api/solicitudes/" + pendiente.getId() + "/completar")
                        .header("Authorization", "Bearer " + tokenProveedor))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        SolicitudServicio persistida = solicitudServicioRepository.findById(pendiente.getId()).orElseThrow();
        assertEquals("Pendiente", persistida.getEstado());
    }

    @Test
    void proveedorCompletaReservaAceptadaYSeConsultaPosteriormenteYNoPermiteRepetir() throws Exception {
        Usuario proveedor = crearUsuario("prov-fin-ok@test.com", RolUsuario.PROVEEDOR);
        Usuario cliente = crearUsuario("cli-fin-ok@test.com", RolUsuario.CLIENTE);
        SolicitudServicio reserva = crearReserva(cliente.getId(), proveedor.getId(), "Aceptada");

        String tokenProveedor = generarToken(proveedor);
        String tokenCliente = generarToken(cliente);

        mockMvc.perform(patch("/api/solicitudes/" + reserva.getId() + "/completar")
                        .header("Authorization", "Bearer " + tokenProveedor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(reserva.getId()))
                .andExpect(jsonPath("$.estado").value("Completada"))
                .andExpect(jsonPath("$.fechaCompletada").isNotEmpty())
                .andExpect(jsonPath("$.fechaUltimaActualizacion").isNotEmpty());

        SolicitudServicio persistida = solicitudServicioRepository.findById(reserva.getId()).orElseThrow();
        assertEquals("Completada", persistida.getEstado());
        assertNotNull(persistida.getFechaCompletada());

        mockMvc.perform(get("/api/proveedor/solicitudes/" + reserva.getId())
                        .header("Authorization", "Bearer " + tokenProveedor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("Completada"))
                .andExpect(jsonPath("$.fechaCreacion").isNotEmpty())
                .andExpect(jsonPath("$.fechaUltimaActualizacion").isNotEmpty())
                .andExpect(jsonPath("$.fechaCompletada").isNotEmpty());

        mockMvc.perform(get("/api/solicitudes/" + reserva.getId())
                        .header("Authorization", "Bearer " + tokenCliente))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("Completada"))
                .andExpect(jsonPath("$.fechaCreacion").isNotEmpty())
                .andExpect(jsonPath("$.fechaUltimaActualizacion").isNotEmpty())
                .andExpect(jsonPath("$.fechaCompletada").isNotEmpty());

        mockMvc.perform(patch("/api/solicitudes/" + reserva.getId() + "/completar")
                        .header("Authorization", "Bearer " + tokenProveedor))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    private Usuario crearUsuario(String correo, RolUsuario rol) {
        return usuarioRepository.saveAndFlush(Usuario.builder()
                .correo(correo)
                .passwordHash("hash-test")
                .nombre("Nombre")
                .apellido("Prueba")
                .rol(rol)
                .versionSesion(0L)
                .build());
    }

    private String generarToken(Usuario usuario) {
        Instant ahora = Instant.now();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(usuario.getId())
                .issuedAt(ahora)
                .expiresAt(ahora.plusSeconds(1800))
                .claim("rol", usuario.getRol().name())
                .claim("versionSesion", usuario.getVersionSesion())
                .build();
        return jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    private SolicitudServicio crearReserva(String clienteId, String proveedorId, String estado) {
        LocalDateTime creacion = LocalDateTime.now().minusDays(1);
        LocalDateTime inicio = LocalDateTime.now().plusDays(2).withHour(10).withMinute(0).withSecond(0).withNano(0);
        return solicitudServicioRepository.saveAndFlush(SolicitudServicio.builder()
                .clienteId(clienteId)
                .proveedorId(proveedorId)
                .servicioId("serv-fin-1")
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
                .build());
    }
}
