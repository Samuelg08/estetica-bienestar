package com.bienestar.backend.services;

import com.bienestar.backend.dto.SolicitudServicioResponseDTO;
import com.bienestar.backend.entities.Disponibilidad;
import com.bienestar.backend.entities.RolUsuario;
import com.bienestar.backend.entities.SolicitudServicio;
import com.bienestar.backend.entities.Usuario;
import com.bienestar.backend.exceptions.HorarioNoDisponibleException;
import com.bienestar.backend.repositories.DisponibilidadRepository;
import com.bienestar.backend.repositories.SolicitudServicioRepository;
import com.bienestar.backend.repositories.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:hu15integrationdb;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE;LOCK_TIMEOUT=10000",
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
class SolicitudServicioTransicionesIntegracionTests {

    private String proveedorId;
    private String clienteUnoId;
    private String clienteDosId;

    @Autowired
    private ISolicitudServicioService solicitudServicioService;

    @Autowired
    private SolicitudServicioRepository solicitudServicioRepository;

    @Autowired
    private DisponibilidadRepository disponibilidadRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void prepararDatos() {
        solicitudServicioRepository.deleteAll();
        disponibilidadRepository.deleteAll();
        usuarioRepository.deleteAll();
        proveedorId = usuarioRepository.saveAndFlush(usuario("proveedor", RolUsuario.PROVEEDOR)).getId();
        clienteUnoId = usuarioRepository.saveAndFlush(usuario("cliente-uno", RolUsuario.CLIENTE)).getId();
        clienteDosId = usuarioRepository.saveAndFlush(usuario("cliente-dos", RolUsuario.CLIENTE)).getId();
        LocalDate fecha = fechaFutura();
        disponibilidadRepository.saveAndFlush(Disponibilidad.builder()
                .proveedorId(proveedorId)
                .tipo("D")
                .diaSemana(codigoDia(fecha))
                .horaInicio(LocalTime.MIDNIGHT)
                .horaFin(LocalTime.of(23, 59))
                .build());
    }

    @Test
    void aceptacionesConcurrentesSolapadasSoloPermitenUnaReserva() throws Exception {
        LocalDateTime hora = fechaFutura().atTime(10, 0);
        SolicitudServicio primera = solicitudServicioRepository.saveAndFlush(solicitud(clienteUnoId, hora));
        SolicitudServicio segunda = solicitudServicioRepository.saveAndFlush(solicitud(clienteDosId, hora));

        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            List<Callable<Boolean>> acciones = List.of(
                    () -> aceptar(primera.getId()),
                    () -> aceptar(segunda.getId())
            );
            List<Future<Boolean>> resultados = executor.invokeAll(acciones);
            AtomicInteger aceptadas = new AtomicInteger();
            AtomicInteger rechazadasPorConflicto = new AtomicInteger();
            for (Future<Boolean> resultado : resultados) {
                if (resultado.get(15, TimeUnit.SECONDS)) {
                    aceptadas.incrementAndGet();
                } else {
                    rechazadasPorConflicto.incrementAndGet();
                }
            }
            assertEquals(1, aceptadas.get());
            assertEquals(1, rechazadasPorConflicto.get());
            assertEquals(1, solicitudServicioRepository.findByProveedorId(proveedorId).stream()
                    .filter(solicitud -> "Aceptada".equals(solicitud.getEstado())).count());
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void errorAlGuardarAceptacionRevierteElEstado() {
        SolicitudServicio solicitud = solicitudServicioRepository.saveAndFlush(solicitud(
                clienteUnoId,
                fechaFutura().atTime(11, 0)
        ));
        jdbcTemplate.execute("ALTER TABLE SOLICITUDES_SERVICIO ADD CONSTRAINT hu15_reject_accept CHECK (estado <> 'Aceptada')");
        try {
            assertThrows(RuntimeException.class,
                    () -> solicitudServicioService.aceptarSolicitud(solicitud.getId(), proveedorId, null));
        } finally {
            jdbcTemplate.execute("ALTER TABLE SOLICITUDES_SERVICIO DROP CONSTRAINT hu15_reject_accept");
        }
        assertEquals("Pendiente", solicitudServicioRepository.findById(solicitud.getId()).orElseThrow().getEstado());
    }

    private boolean aceptar(String solicitudId) {
        try {
            SolicitudServicioResponseDTO respuesta = solicitudServicioService.aceptarSolicitud(solicitudId, proveedorId, null);
            return "Aceptada".equals(respuesta.getEstado());
        } catch (HorarioNoDisponibleException exception) {
            return false;
        }
    }

    private static Usuario usuario(String identificador, RolUsuario rol) {
        return Usuario.builder()
                .correo(identificador + "@prueba.test")
                .passwordHash("hash-de-prueba")
                .nombre("Usuario")
                .apellido("Prueba")
                .rol(rol)
                .versionSesion(0)
                .build();
    }

    private SolicitudServicio solicitud(String clienteId, LocalDateTime inicio) {
        return SolicitudServicio.builder()
                .clienteId(clienteId)
                .proveedorId(proveedorId)
                .servicioId("hu15-service")
                .servicioNombre("Servicio de prueba")
                .servicioPrecio(new BigDecimal("50000.00"))
                .servicioDuracionMinutos(60)
                .fechaHoraInicio(inicio)
                .fechaHoraFin(inicio.plusMinutes(60))
                .direccionAtencion("Calle de prueba")
                .barrio("Granada")
                .estado("Pendiente")
                .fechaCreacion(LocalDateTime.now())
                .fechaUltimaActualizacion(LocalDateTime.now())
                .version(0L)
                .build();
    }

    private static LocalDate fechaFutura() {
        return LocalDate.now().plusWeeks(2);
    }

    private static String codigoDia(LocalDate fecha) {
        return switch (fecha.getDayOfWeek().getValue()) {
            case 1 -> "L";
            case 2 -> "M";
            case 3 -> "W";
            case 4 -> "J";
            case 5 -> "V";
            case 6 -> "S";
            default -> "D";
        };
    }
}
