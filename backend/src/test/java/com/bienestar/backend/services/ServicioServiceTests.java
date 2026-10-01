package com.bienestar.backend.services;

import com.bienestar.backend.dto.ServicioRequestDTO;
import com.bienestar.backend.dto.ServicioResponseDTO;
import com.bienestar.backend.entities.Servicio;
import com.bienestar.backend.repositories.ProveedorRepository;
import com.bienestar.backend.repositories.ServicioRepository;
import com.bienestar.backend.services.impl.ServicioServiceImpl;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ServicioServiceTests {

    @Test
    void registraServicioConPropietarioAutenticadoYDevuelveDatosGuardados() {
        ServicioRepository repository = mock(ServicioRepository.class);
        ProveedorRepository proveedorRepository = mock(ProveedorRepository.class);
        when(proveedorRepository.existsById("proveedor-001")).thenReturn(true);
        when(repository.save(any(Servicio.class))).thenAnswer(invocation -> invocation.getArgument(0));
        IServicioService service = new ServicioServiceImpl(repository, proveedorRepository);
        ServicioRequestDTO request = requestValido();

        ServicioResponseDTO response = service.registrarServicio(request, "proveedor-001");

        ArgumentCaptor<Servicio> captor = ArgumentCaptor.forClass(Servicio.class);
        verify(repository).save(captor.capture());
        Servicio saved = captor.getValue();
        assertEquals("proveedor-001", saved.getProveedorId());
        assertEquals("ACTIVO", saved.getEstado());
        assertEquals(request.getNombre(), response.getNombre());
        assertEquals(request.getCategoria(), response.getCategoria());
        assertEquals(request.getDescripcion(), response.getDescripcion());
        assertEquals(request.getDuracionMinutos(), response.getDuracionMinutos());
        assertEquals(request.getPrecio(), response.getPrecio());
        assertEquals(request.getEstado(), response.getEstado());
    }

    @Test
    void rechazaCategoriasNoPermitidasEstadosInvalidosYPreciosConMasDeDosDecimales() {
        Validator validator = Validation.buildDefaultValidatorFactory().getValidator();
        ServicioRequestDTO request = requestValido();

        assertFalse(validator.validate(request).stream()
                .anyMatch(violation -> violation.getPropertyPath().toString().equals("categoria")));

        request.setCategoria("Cirugía estética");
        assertTrue(validator.validate(request).stream()
                .anyMatch(violation -> violation.getPropertyPath().toString().equals("categoria")));

        request.setCategoria("Cuidado Facial");
        request.setEstado("A");
        assertTrue(validator.validate(request).stream()
                .anyMatch(violation -> violation.getPropertyPath().toString().equals("estado")));

        request.setEstado("ACTIVO");
        request.setPrecio(new BigDecimal("95000.001"));
        assertTrue(validator.validate(request).stream()
                .anyMatch(violation -> violation.getPropertyPath().toString().equals("precio")));
    }

    private ServicioRequestDTO requestValido() {
        return ServicioRequestDTO.builder()
                .nombre("Masaje relajante")
                .categoria("Masajes Corporales")
                .descripcion("Sesión de relajación")
                .duracionMinutos(60)
                .precio(new BigDecimal("95000.00"))
                .estado("ACTIVO")
                .build();
    }
}
