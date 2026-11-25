package com.bienestar.backend.controllers;

import com.bienestar.backend.dto.DetalleProveedorPublicoDTO;
import com.bienestar.backend.dto.DetalleServicioPublicoDTO;
import com.bienestar.backend.dto.SolicitudServicioResponseDTO;
import com.bienestar.backend.dto.InsumoResponseDTO;
import com.bienestar.backend.dto.MultimediaResponseDTO;
import com.bienestar.backend.dto.ServicioExploracionResponseDTO;
import com.bienestar.backend.entities.RolUsuario;
import com.bienestar.backend.entities.Usuario;
import com.bienestar.backend.repositories.UsuarioRepository;
import com.bienestar.backend.services.IExploracionService;
import com.bienestar.backend.services.ISolicitudServicioService;
import jakarta.persistence.EntityNotFoundException;
import jakarta.servlet.Filter;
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
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:exploraciontestdb;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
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
class ExploracionControllerTests {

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
    private IExploracionService exploracionService;

    @MockitoBean
    private ISolicitudServicioService solicitudServicioService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .addFilters(springSecurityFilterChain)
                .build();
    }

    private String generarToken(String correo, RolUsuario rol) {
        Usuario existente = usuarioRepository.findByCorreo(correo).orElseGet(() ->
                usuarioRepository.saveAndFlush(Usuario.builder()
                        .correo(correo)
                        .passwordHash("hash-test")
                        .nombre("Cliente")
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

    @Test
    void sinSesionDeniegaAccesoCon401EnPerfilCatalogoYDetalle() throws Exception {
        mockMvc.perform(get("/api/catalog/providers/prov-1"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        mockMvc.perform(get("/api/providers/prov-1"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        mockMvc.perform(get("/api/catalog/services/serv-1"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        mockMvc.perform(get("/api/providers"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/catalog/providers"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/services"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/catalog/services"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void clienteAutenticadoConsultaPerfilProveedorExistente() throws Exception {
        String tokenCliente = generarToken("cliente@test.com", RolUsuario.CLIENTE);
        DetalleProveedorPublicoDTO dto = new DetalleProveedorPublicoDTO(
                "prov-1",
                "prov-1",
                "Proveedor QA",
                "Especialista",
                5,
                "3001112233",
                "Descripción profesional",
                "Masajes",
                List.of("Granada"),
                List.of(new ServicioExploracionResponseDTO(
                        "serv-1",
                        "Masaje relajante",
                        "Masajes Corporales",
                        "Sesión completa",
                        60,
                        new BigDecimal("95000.00"),
                        "prov-1",
                        "Proveedor QA",
                        "Especialista",
                        5,
                        null,
                        List.of("Granada")
                ))
        );

        when(exploracionService.obtenerPerfilProveedor(org.mockito.ArgumentMatchers.eq("prov-1"), org.mockito.ArgumentMatchers.any())).thenReturn(dto);

        mockMvc.perform(get("/api/catalog/providers/prov-1")
                        .header("Authorization", "Bearer " + tokenCliente))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.proveedorId").value("prov-1"))
                .andExpect(jsonPath("$.nombreCompleto").value("Proveedor QA"))
                .andExpect(jsonPath("$.zonasCobertura[0]").value("Granada"))
                .andExpect(jsonPath("$.catalogoDisponible[0].id").value("serv-1"));

        mockMvc.perform(get("/api/providers/prov-1")
                        .header("Authorization", "Bearer " + tokenCliente))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.proveedorId").value("prov-1"));
    }

    @Test
    void clienteAutenticadoRecibe404EnProveedorInexistente() throws Exception {
        String tokenCliente = generarToken("cliente@test.com", RolUsuario.CLIENTE);
        when(exploracionService.obtenerPerfilProveedor(org.mockito.ArgumentMatchers.eq("id-inexistente"), org.mockito.ArgumentMatchers.any()))
                .thenThrow(new EntityNotFoundException("El proveedor solicitado no fue encontrado."));

        mockMvc.perform(get("/api/catalog/providers/id-inexistente")
                        .header("Authorization", "Bearer " + tokenCliente))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("El proveedor solicitado no fue encontrado."));
    }

    @Test
    void clienteAutenticadoConsultaDetalleServicioConMultimediaEInsumosY404SiNoExiste() throws Exception {
        String tokenCliente = generarToken("cliente@test.com", RolUsuario.CLIENTE);
        DetalleServicioPublicoDTO detalle = new DetalleServicioPublicoDTO(
                "serv-e4",
                "serv-e4",
                "QA E4 Masaje",
                "Masajes Corporales",
                "Con multimedia e insumos",
                60,
                new BigDecimal("95000.00"),
                "prov-1",
                "Samuel Gallego",
                "Ingeniero en masajes",
                10,
                "312321",
                "Ingeniero",
                null,
                List.of("El Peñón"),
                List.of(new MultimediaResponseDTO("m1", "Aceite", "https://ejemplo.com/foto.jpg", "F")),
                List.of(new InsumoResponseDTO("i1", "Aceite 3"))
        );

        when(exploracionService.obtenerDetalleServicio(org.mockito.ArgumentMatchers.eq("serv-e4"), org.mockito.ArgumentMatchers.any())).thenReturn(detalle);
        when(exploracionService.obtenerDetalleServicio(org.mockito.ArgumentMatchers.eq("id-inexistente"), org.mockito.ArgumentMatchers.any()))
                .thenThrow(new EntityNotFoundException("El servicio solicitado no fue encontrado."));

        mockMvc.perform(get("/api/catalog/services/serv-e4")
                        .header("Authorization", "Bearer " + tokenCliente))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.servicioId").value("serv-e4"))
                .andExpect(jsonPath("$.multimedia[0].nombre").value("Aceite"))
                .andExpect(jsonPath("$.insumos[0].nombre").value("Aceite 3"));

        mockMvc.perform(get("/api/catalog/services/id-inexistente")
                        .header("Authorization", "Bearer " + tokenCliente))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("El servicio solicitado no fue encontrado."));
    }

    @Test
    void proveedorNoPuedeConsultarElCatalogoExclusivoDeClientes() throws Exception {
        String tokenProveedor = generarToken("proveedor-catalogo@test.com", RolUsuario.PROVEEDOR);

        for (String ruta : java.util.List.of("/api/providers", "/api/services", "/api/catalog/providers", "/api/catalog/services/serv-1")) {
            mockMvc.perform(get(ruta).header("Authorization", "Bearer " + tokenProveedor))
                    .andExpect(status().isForbidden());
        }
    }

    @Test
    void clienteNoPuedeAccederAPerfilPropioODisponibilidadDeProveedor() throws Exception {
        String tokenCliente = generarToken("cliente@test.com", RolUsuario.CLIENTE);

        mockMvc.perform(get("/api/providers/profile")
                        .header("Authorization", "Bearer " + tokenCliente))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/providers/availability")
                        .header("Authorization", "Bearer " + tokenCliente))
                .andExpect(status().isForbidden());
    }

    @Test
    void proveedorPuedeUsarRutasPatchDeRespuestaYClienteNoPuedeProponerContrapropuesta() throws Exception {
        String tokenProveedor = generarToken("proveedor@prueba.com", RolUsuario.PROVEEDOR);
        String tokenCliente = generarToken("cliente-contrapropuesta@prueba.com", RolUsuario.CLIENTE);
        when(solicitudServicioService.aceptarSolicitud(org.mockito.ArgumentMatchers.eq("sol-1"), org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.any()))
                .thenReturn(SolicitudServicioResponseDTO.builder().id("sol-1").estado("Aceptada").build());
        when(solicitudServicioService.rechazarSolicitud(org.mockito.ArgumentMatchers.eq("sol-1"), org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.any()))
                .thenReturn(SolicitudServicioResponseDTO.builder().id("sol-1").estado("Rechazada").build());
        when(solicitudServicioService.proponerContrapropuesta(org.mockito.ArgumentMatchers.eq("sol-1"), org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.any()))
                .thenReturn(SolicitudServicioResponseDTO.builder().id("sol-1").estado("Sugerida").build());

        mockMvc.perform(patch("/api/solicitudes/sol-1/aceptar")
                        .header("Authorization", "Bearer " + tokenProveedor))
                .andExpect(status().isOk());
        mockMvc.perform(patch("/api/solicitudes/sol-1/rechazar")
                        .header("Authorization", "Bearer " + tokenProveedor)
                        .contentType("application/json")
                        .content("{\"motivoRechazo\":\"No disponible\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(patch("/api/solicitudes/sol-1/contrapropuesta")
                        .header("Authorization", "Bearer " + tokenProveedor)
                        .contentType("application/json")
                        .content("{\"nuevaFechaHora\":\"2030-01-02T10:00:00\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(patch("/api/solicitudes/sol-1/contrapropuesta")
                        .header("Authorization", "Bearer " + tokenCliente)
                        .contentType("application/json")
                        .content("{\"nuevaFechaHora\":\"2030-01-02T10:00:00\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(patch("/api/solicitudes/sol-1/aceptar"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void proveedorPuedeConsultarBloquesDeContrapropuestaYClienteNoPuede() throws Exception {
        String tokenProveedor = generarToken("proveedor-slots@prueba.com", RolUsuario.PROVEEDOR);
        String tokenCliente = generarToken("cliente-slots@prueba.com", RolUsuario.CLIENTE);
        LocalDate fecha = LocalDate.now().plusDays(5);
        when(solicitudServicioService.consultarSlotsContrapropuesta(
                org.mockito.ArgumentMatchers.eq("sol-slots"),
                org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.eq(fecha)
        )).thenReturn(List.of());
        when(solicitudServicioService.consultarSlotsDisponibles(
                org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.eq(fecha)
        )).thenReturn(List.of());
        when(solicitudServicioService.consultarDisponibilidadProveedor(org.mockito.ArgumentMatchers.anyString()))
                .thenReturn(List.of());

        mockMvc.perform(get("/api/solicitudes/sol-slots/slots-contrapropuesta")
                        .param("fecha", fecha.toString())
                        .header("Authorization", "Bearer " + tokenProveedor))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/solicitudes/sol-slots/slots-contrapropuesta")
                        .param("fecha", fecha.toString())
                        .header("Authorization", "Bearer " + tokenCliente))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/solicitudes/sol-slots/slots-contrapropuesta")
                        .param("fecha", fecha.toString()))
                .andExpect(status().isUnauthorized());

        when(solicitudServicioService.consultarFechasDisponiblesContrapropuesta(
                org.mockito.ArgumentMatchers.eq("sol-slots"),
                org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.any(LocalDate.class),
                org.mockito.ArgumentMatchers.any(LocalDate.class)
        )).thenReturn(List.of(fecha));

        mockMvc.perform(get("/api/solicitudes/sol-slots/fechas-disponibles-contrapropuesta")
                        .param("desde", fecha.toString())
                        .param("hasta", fecha.toString())
                        .header("Authorization", "Bearer " + tokenProveedor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fechasDisponibles[0]").value(fecha.toString()));

        mockMvc.perform(get("/api/solicitudes/sol-slots/fechas-disponibles-contrapropuesta")
                        .param("desde", fecha.toString())
                        .param("hasta", fecha.toString())
                        .header("Authorization", "Bearer " + tokenCliente))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/solicitudes/sol-slots/fechas-disponibles-contrapropuesta")
                        .param("desde", fecha.toString())
                        .param("hasta", fecha.toString()))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/solicitudes/slots-disponibles")
                        .param("proveedorId", "prov-slots")
                        .param("servicioId", "serv-slots")
                        .param("fecha", fecha.toString())
                        .header("Authorization", "Bearer " + tokenProveedor))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/solicitudes/proveedores/prov-slots/disponibilidad")
                        .header("Authorization", "Bearer " + tokenProveedor))
                .andExpect(status().isOk());
    }
}
