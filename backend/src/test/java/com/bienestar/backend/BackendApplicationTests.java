package com.bienestar.backend;

import com.bienestar.backend.controllers.RegistroExceptionHandler;
import com.bienestar.backend.dto.InsumoRequestDTO;
import com.bienestar.backend.dto.MultimediaRequestDTO;
import com.bienestar.backend.dto.ServicioRequestDTO;
import com.bienestar.backend.entities.Disponibilidad;
import com.bienestar.backend.exceptions.ErrorResponseDTO;
import com.bienestar.backend.repositories.DisponibilidadRepository;
import com.bienestar.backend.services.IContenidoServicioService;
import com.bienestar.backend.services.IServicioService;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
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
class BackendApplicationTests {

    @Autowired
    private IServicioService servicioService;

    @Autowired
    private DisponibilidadRepository disponibilidadRepository;

    @Autowired
    private IContenidoServicioService contenidoServicioService;

    @Test
    void disponibilidadNuevaSeInsertaConUuidGeneradoPorJpa() {
        Disponibilidad disponibilidad = new Disponibilidad();
        disponibilidad.setTipo("D");
        disponibilidad.setProveedorId("proveedor-prueba");

        Disponibilidad guardada = disponibilidadRepository.saveAndFlush(disponibilidad);

        assertNotNull(guardada.getId());
        assertEquals(guardada.getId(), disponibilidadRepository.findById(guardada.getId()).orElseThrow().getId());
        disponibilidadRepository.delete(guardada);
    }

    @Test
    void contextLoads() {
    }

    @Test
    void serviceRejectsInvalidServiceEvenWhenCalledOutsideController() {
        ServicioRequestDTO request = ServicioRequestDTO.builder()
                .nombre("Servicio de prueba")
                .categoria("Categoría no permitida")
                .descripcion("Prueba de validación")
                .duracionMinutos(60)
                .precio(new BigDecimal("95000.001"))
                .estado("ACTIVO")
                .build();

        ConstraintViolationException exception = assertThrows(ConstraintViolationException.class,
                () -> servicioService.registrarServicio(request, "proveedor-001"));

        ResponseEntity<ErrorResponseDTO> response = new RegistroExceptionHandler()
                .manejarInvariantesServicio(exception);

        assertEquals(400, response.getStatusCode().value());
        assertNotNull(response.getBody());
        assertEquals(400, response.getBody().status());
        assertEquals("Bad Request", response.getBody().error());
        assertNotNull(response.getBody().errors());
        assertNotNull(response.getBody().timestamp());
    }

    @Test
    void contenidoServicioValidaParametrosSinConflictoDeHerencia() {
        assertThrows(ConstraintViolationException.class,
                () -> contenidoServicioService.listarInsumos("  ", "prov-1"));

        assertThrows(ConstraintViolationException.class,
                () -> contenidoServicioService.listarInsumos("serv-1", "  "));

        assertThrows(ConstraintViolationException.class,
                () -> contenidoServicioService.agregarInsumo("serv-1", null, "prov-1"));

        assertThrows(ConstraintViolationException.class,
                () -> contenidoServicioService.agregarInsumo("serv-1", new InsumoRequestDTO("   "), "prov-1"));

        assertThrows(ConstraintViolationException.class,
                () -> contenidoServicioService.eliminarInsumo("  ", "ins-1", "prov-1"));

        assertThrows(ConstraintViolationException.class,
                () -> contenidoServicioService.eliminarInsumo("serv-1", "  ", "prov-1"));

        assertThrows(ConstraintViolationException.class,
                () -> contenidoServicioService.eliminarInsumo("serv-1", "ins-1", "  "));

        assertThrows(ConstraintViolationException.class,
                () -> contenidoServicioService.listarMultimedia("  ", "prov-1"));

        assertThrows(ConstraintViolationException.class,
                () -> contenidoServicioService.listarMultimedia("serv-1", "  "));

        assertThrows(ConstraintViolationException.class,
                () -> contenidoServicioService.agregarMultimedia("serv-1", null, "prov-1"));

        assertThrows(ConstraintViolationException.class,
                () -> contenidoServicioService.agregarMultimedia("serv-1", new MultimediaRequestDTO("   ", "https://ejemplo.com", "F"), "prov-1"));

        assertThrows(ConstraintViolationException.class,
                () -> contenidoServicioService.agregarMultimedia("serv-1", new MultimediaRequestDTO("Foto", "   ", "F"), "prov-1"));

        assertThrows(ConstraintViolationException.class,
                () -> contenidoServicioService.agregarMultimedia("serv-1", new MultimediaRequestDTO("Foto", "https://ejemplo.com", "X"), "prov-1"));

        assertThrows(ConstraintViolationException.class,
                () -> contenidoServicioService.eliminarMultimedia("  ", "med-1", "prov-1"));

        assertThrows(ConstraintViolationException.class,
                () -> contenidoServicioService.eliminarMultimedia("serv-1", "  ", "prov-1"));

        assertThrows(ConstraintViolationException.class,
                () -> contenidoServicioService.eliminarMultimedia("serv-1", "med-1", "  "));

        assertThrows(EntityNotFoundException.class,
                () -> contenidoServicioService.listarInsumos("serv-no-existe", "prov-1"));

        assertThrows(EntityNotFoundException.class,
                () -> contenidoServicioService.listarMultimedia("serv-no-existe", "prov-1"));
    }
}
