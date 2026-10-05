package com.bienestar.backend;

import com.bienestar.backend.controllers.RegistroExceptionHandler;
import com.bienestar.backend.dto.ServicioRequestDTO;
import com.bienestar.backend.exceptions.ErrorResponseDTO;
import com.bienestar.backend.services.IServicioService;
import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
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

        ResponseEntity<ErrorResponseDTO> response = new RegistroExceptionHandler()
                .manejarInvariantesServicio(exception);

        assertEquals(400, response.getStatusCode().value());
        assertNotNull(response.getBody());
        assertEquals(400, response.getBody().status());
        assertEquals("Bad Request", response.getBody().error());
        assertNotNull(response.getBody().errors());
        assertNotNull(response.getBody().timestamp());
    }

}
