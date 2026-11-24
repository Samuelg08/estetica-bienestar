package com.bienestar.backend;

import com.bienestar.backend.entities.Disponibilidad;
import com.bienestar.backend.entities.RolUsuario;
import com.bienestar.backend.entities.SolicitudServicio;
import com.bienestar.backend.entities.Usuario;
import com.bienestar.backend.exceptions.HorarioNoDisponibleException;
import com.bienestar.backend.repositories.DisponibilidadRepository;
import com.bienestar.backend.repositories.SolicitudServicioRepository;
import com.bienestar.backend.repositories.UsuarioRepository;
import com.bienestar.backend.services.ISolicitudServicioService;
import jakarta.servlet.Filter;
import org.junit.jupiter.api.AfterEach;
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
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.reset;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:contrapropuestatestdb;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE;LOCK_TIMEOUT=10000",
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
class RespuestaContrapropuestaIntegrationTests {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    @Qualifier("springSecurityFilterChain")
    private Filter springSecurityFilterChain;

    @Autowired
    private JwtEncoder jwtEncoder;

    @Autowired
    private ISolicitudServicioService solicitudServicioService;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private DisponibilidadRepository disponibilidadRepository;

    @MockitoSpyBean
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
        reset(solicitudServicioRepository);
        solicitudServicioRepository.deleteAll();
        disponibilidadRepository.deleteAll();
        usuarioRepository.deleteAll();
    }

    @Test
    void respuestaSinAutenticacionYRolIncorrectoYOtroClienteSonDenegadosSinModificarSolicitud() throws Exception {
        Usuario proveedor = crearUsuario("prov-sec@test.com", RolUsuario.PROVEEDOR);
        Usuario propietario = crearUsuario("cli-prop@test.com", RolUsuario.CLIENTE);
        Usuario otroCliente = crearUsuario("cli-otro@test.com", RolUsuario.CLIENTE);
        LocalDateTime fechaSugerida = LocalDate.now().plusDays(5).atTime(10, 0);
        SolicitudServicio solicitud = crearSolicitudSugerida(propietario.getId(), proveedor.getId(), fechaSugerida);

        mockMvc.perform(patch("/api/solicitudes/" + solicitud.getId() + "/contrapropuesta/aceptar"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        mockMvc.perform(patch("/api/solicitudes/" + solicitud.getId() + "/contrapropuesta/rechazar"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        String tokenProveedor = generarToken(proveedor);
        mockMvc.perform(patch("/api/solicitudes/" + solicitud.getId() + "/contrapropuesta/aceptar")
                        .header("Authorization", "Bearer " + tokenProveedor))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        String tokenOtroCliente = generarToken(otroCliente);
        mockMvc.perform(patch("/api/solicitudes/" + solicitud.getId() + "/contrapropuesta/aceptar")
                        .header("Authorization", "Bearer " + tokenOtroCliente))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        mockMvc.perform(patch("/api/solicitudes/" + solicitud.getId() + "/contrapropuesta/rechazar")
                        .header("Authorization", "Bearer " + tokenOtroCliente))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        SolicitudServicio persistida = solicitudServicioRepository.findById(solicitud.getId()).orElseThrow();
        assertEquals("Sugerida", persistida.getEstado());
    }

    @Test
    void proveedorPuedeEnviarContrapropuestaDeHorarioPorHttp() throws Exception {
        Usuario proveedor = crearUsuario("prov-propuesta@test.com", RolUsuario.PROVEEDOR);
        Usuario cliente = crearUsuario("cli-propuesta@test.com", RolUsuario.CLIENTE);
        LocalDate fecha = LocalDate.now().plusDays(5);
        LocalDateTime fechaOriginal = fecha.atTime(9, 0);
        LocalDateTime fechaPropuesta = fecha.atTime(11, 0);
        disponibilidadRepository.saveAndFlush(Disponibilidad.builder()
                .proveedorId(proveedor.getId())
                .diaSemana(codigoDia(fecha))
                .horaInicio(LocalTime.of(8, 0))
                .horaFin(LocalTime.of(18, 0))
                .tipo("D")
                .build());
        SolicitudServicio solicitud = solicitudServicioRepository.saveAndFlush(SolicitudServicio.builder()
                .clienteId(cliente.getId())
                .proveedorId(proveedor.getId())
                .servicioId("serv-propuesta-1")
                .servicioNombre("Masaje Integral")
                .servicioPrecio(new BigDecimal("110000.00"))
                .servicioDuracionMinutos(60)
                .fechaHoraInicio(fechaOriginal)
                .fechaHoraFin(fechaOriginal.plusMinutes(60))
                .direccionAtencion("Calle 5 # 38 - 25")
                .barrio("Tequendama")
                .estado("Pendiente")
                .fechaCreacion(LocalDateTime.now().minusHours(1))
                .fechaUltimaActualizacion(LocalDateTime.now().minusHours(1))
                .build());

        mockMvc.perform(patch("/api/solicitudes/" + solicitud.getId() + "/contrapropuesta")
                        .header("Authorization", "Bearer " + generarToken(proveedor))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nuevaFechaHora": "%s",
                                  "nota": "Horario alternativo disponible"
                                }
                                """.formatted(fechaPropuesta)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("Sugerida"))
                .andExpect(jsonPath("$.fechaContrapropuestaInicio").value(fechaPropuesta + ":00"))
                .andExpect(jsonPath("$.notaContrapropuesta").value("Horario alternativo disponible"));

        SolicitudServicio persistida = solicitudServicioRepository.findById(solicitud.getId()).orElseThrow();
        assertEquals("Sugerida", persistida.getEstado());
        assertEquals(fechaPropuesta, persistida.getFechaContrapropuestaInicio());
    }

    @Test
    void aceptacionesConcurrentesDeContrapropuestasSuperpuestasConfirmanComoMaximoUna() throws Exception {
        Usuario proveedor = crearUsuario("prov-conc@test.com", RolUsuario.PROVEEDOR);
        Usuario cliente1 = crearUsuario("cli-conc-1@test.com", RolUsuario.CLIENTE);
        Usuario cliente2 = crearUsuario("cli-conc-2@test.com", RolUsuario.CLIENTE);

        LocalDate fecha = LocalDate.now().plusDays(6);
        disponibilidadRepository.saveAndFlush(Disponibilidad.builder()
                .proveedorId(proveedor.getId())
                .diaSemana(codigoDia(fecha))
                .horaInicio(LocalTime.of(8, 0))
                .horaFin(LocalTime.of(18, 0))
                .tipo("D")
                .build());

        SolicitudServicio sol1 = crearSolicitudSugerida(cliente1.getId(), proveedor.getId(), fecha.atTime(10, 0));
        SolicitudServicio sol2 = crearSolicitudSugerida(cliente2.getId(), proveedor.getId(), fecha.atTime(10, 30));

        CountDownLatch listos = new CountDownLatch(2);
        CountDownLatch iniciar = new CountDownLatch(1);
        List<Throwable> errores = new CopyOnWriteArrayList<>();

        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<?> tarea1 = pool.submit(() -> {
                listos.countDown();
                iniciar.await();
                try {
                    solicitudServicioService.aceptarContrapropuesta(sol1.getId(), cliente1.getId());
                } catch (Throwable ex) {
                    errores.add(ex);
                }
                return null;
            });
            Future<?> tarea2 = pool.submit(() -> {
                listos.countDown();
                iniciar.await();
                try {
                    solicitudServicioService.aceptarContrapropuesta(sol2.getId(), cliente2.getId());
                } catch (Throwable ex) {
                    errores.add(ex);
                }
                return null;
            });

            assertTrue(listos.await(5, TimeUnit.SECONDS));
            iniciar.countDown();
            tarea1.get(15, TimeUnit.SECONDS);
            tarea2.get(15, TimeUnit.SECONDS);
        } finally {
            pool.shutdownNow();
        }

        SolicitudServicio final1 = solicitudServicioRepository.findById(sol1.getId()).orElseThrow();
        SolicitudServicio final2 = solicitudServicioRepository.findById(sol2.getId()).orElseThrow();

        long aceptadas = List.of(final1, final2).stream().filter(s -> "Aceptada".equals(s.getEstado())).count();
        long sugeridas = List.of(final1, final2).stream().filter(s -> "Sugerida".equals(s.getEstado())).count();

        assertEquals(1, aceptadas);
        assertEquals(1, sugeridas);
        assertEquals(1, errores.size());
        assertTrue(errores.get(0) instanceof HorarioNoDisponibleException);
        assertTrue(errores.get(0).getMessage().contains("conflicto con otra reserva aceptada"));
    }

    @Test
    void falloDuranteConfirmacionRevierteTransaccionYConservaEstadoSugerida() {
        Usuario proveedor = crearUsuario("prov-tx@test.com", RolUsuario.PROVEEDOR);
        Usuario cliente = crearUsuario("cli-tx@test.com", RolUsuario.CLIENTE);

        LocalDate fecha = LocalDate.now().plusDays(7);
        disponibilidadRepository.saveAndFlush(Disponibilidad.builder()
                .proveedorId(proveedor.getId())
                .diaSemana(codigoDia(fecha))
                .horaInicio(LocalTime.of(8, 0))
                .horaFin(LocalTime.of(18, 0))
                .tipo("D")
                .build());

        LocalDateTime inicioOriginal = fecha.atTime(9, 0);
        LocalDateTime fechaSugerida = fecha.atTime(15, 0);
        SolicitudServicio solicitud = crearSolicitudSugerida(cliente.getId(), proveedor.getId(), fechaSugerida, inicioOriginal);

        AtomicBoolean provocarFallo = new AtomicBoolean(true);
        doAnswer(invocation -> {
            if (provocarFallo.get()) {
                throw new IllegalStateException("Fallo simulado al confirmar reserva");
            }
            return invocation.callRealMethod();
        }).when(solicitudServicioRepository).saveAndFlush(any(SolicitudServicio.class));

        try {
            RuntimeException ex = assertThrows(
                    RuntimeException.class,
                    () -> solicitudServicioService.aceptarContrapropuesta(solicitud.getId(), cliente.getId())
            );
            assertTrue(ex.getMessage().contains("Fallo simulado al confirmar reserva"));
        } finally {
            provocarFallo.set(false);
        }

        SolicitudServicio persistida = solicitudServicioRepository.findById(solicitud.getId()).orElseThrow();
        assertEquals("Sugerida", persistida.getEstado());
        assertEquals(inicioOriginal, persistida.getFechaHoraInicio());
        assertEquals(inicioOriginal.plusMinutes(60), persistida.getFechaHoraFin());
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

    private SolicitudServicio crearSolicitudSugerida(String clienteId, String proveedorId, LocalDateTime fechaSugerida) {
        return crearSolicitudSugerida(clienteId, proveedorId, fechaSugerida, fechaSugerida.toLocalDate().atTime(9, 0));
    }

    private SolicitudServicio crearSolicitudSugerida(
            String clienteId,
            String proveedorId,
            LocalDateTime fechaSugerida,
            LocalDateTime inicioOriginal
    ) {
        LocalDateTime creacion = LocalDateTime.now().minusHours(1);
        return solicitudServicioRepository.saveAndFlush(SolicitudServicio.builder()
                .clienteId(clienteId)
                .proveedorId(proveedorId)
                .servicioId("serv-int-1")
                .servicioNombre("Masaje Integral")
                .servicioPrecio(new BigDecimal("110000.00"))
                .servicioDuracionMinutos(60)
                .fechaHoraInicio(inicioOriginal)
                .fechaHoraFin(inicioOriginal.plusMinutes(60))
                .fechaContrapropuestaInicio(fechaSugerida)
                .fechaContrapropuestaFin(fechaSugerida.plusMinutes(60))
                .direccionAtencion("Calle 5 # 38 - 25")
                .barrio("Tequendama")
                .estado("Sugerida")
                .fechaCreacion(creacion)
                .fechaUltimaActualizacion(creacion)
                .build());
    }

    private static String codigoDia(LocalDate fecha) {
        return switch (fecha.getDayOfWeek().getValue()) {
            case 1 -> "L";
            case 2 -> "M";
            case 3 -> "W";
            case 4 -> "J";
            case 5 -> "V";
            case 6 -> "S";
            case 7 -> "D";
            default -> throw new IllegalArgumentException();
        };
    }
}
