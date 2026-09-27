package com.bienestar.backend;

import com.bienestar.backend.dto.ServicioRequestDTO;
import com.bienestar.backend.services.IServicioService;
import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;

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

        assertThrows(ConstraintViolationException.class,
                () -> servicioService.registrarServicio(request, "proveedor-001"));
    }

}
