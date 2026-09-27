package com.bienestar.backend;

import com.bienestar.backend.controllers.RegistroExceptionHandler;
import com.bienestar.backend.dto.ServicioRequestDTO;
import com.bienestar.backend.services.IServicioService;
import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
class BackendApplicationTests {

    @Autowired
    private IServicioService servicioService;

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

        ResponseEntity<Map<String, Object>> response = new RegistroExceptionHandler()
                .manejarInvariantesServicio(exception);

        assertEquals(400, response.getStatusCode().value());
        assertTrue(response.getBody().keySet().containsAll(Set.of(
                "timestamp", "status", "error", "message", "errors")));
        assertEquals(400, response.getBody().get("status"));
        assertEquals("Bad Request", response.getBody().get("error"));
    }

}