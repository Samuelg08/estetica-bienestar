package com.bienestar.backend.services.impl;

import com.bienestar.backend.dto.PerfilProveedorRequestDTO;
import com.bienestar.backend.dto.PerfilProveedorResponseDTO;
import com.bienestar.backend.entities.PerfilProveedor;
import com.bienestar.backend.entities.Proveedor;
import com.bienestar.backend.entities.RolUsuario;
import com.bienestar.backend.entities.Usuario;
import com.bienestar.backend.entities.ZonaAtencion;
import com.bienestar.backend.repositories.PerfilProveedorRepository;
import com.bienestar.backend.repositories.ProveedorRepository;
import com.bienestar.backend.repositories.ZonaAtencionRepository;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PerfilProveedorServiceTests {

    private static final String PROVEEDOR_ID = "11111111-1111-1111-1111-111111111111";
    private static final String ZONA_ID = "22222222-2222-2222-2222-222222222222";

    @Mock
    private PerfilProveedorRepository perfilRepository;

    @Mock
    private ZonaAtencionRepository zonaRepository;

    @Mock
    private ProveedorRepository proveedorRepository;

    private PerfilProveedorServiceImpl service;
    private Validator validator;

    @BeforeEach
    void setUp() {
        service = new PerfilProveedorServiceImpl(perfilRepository, zonaRepository, proveedorRepository);
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    @Test
    void actualizaNombresYTelefonoEnLaCuentaYGuardaLaDescripcionEnElPerfil() {
        Usuario usuario = new Usuario(PROVEEDOR_ID, "luis@example.com", "hash", RolUsuario.PROVEEDOR);
        Proveedor proveedor = Proveedor.builder().usuarioId(PROVEEDOR_ID).usuario(usuario).build();
        ZonaAtencion zona = new ZonaAtencion(ZONA_ID, ZonaAtencionSeeder.zonasPredeterminadas().get(0));
        when(proveedorRepository.findById(PROVEEDOR_ID)).thenReturn(Optional.of(proveedor));
        when(perfilRepository.findById(PROVEEDOR_ID)).thenReturn(Optional.empty());
        when(zonaRepository.findAllById(any())).thenReturn(List.of(zona));

        PerfilProveedorRequestDTO request = solicitudValida();
        request.setDescripcionProfesional("D".repeat(900));
        PerfilProveedorResponseDTO response = service.actualizar(PROVEEDOR_ID, request);

        assertEquals("Luis Alberto", usuario.getNombre());
        assertEquals("Pérez Gómez", usuario.getApellido());
        assertEquals("3001234567", usuario.getTelefono());
        assertEquals("Luis Alberto Pérez Gómez", proveedor.getNombreCompleto());
        assertEquals("luis@example.com", response.getCorreo());
        assertEquals("Luis Alberto", response.getNombres());
        assertEquals("Pérez Gómez", response.getApellidos());
        assertEquals("3001234567", response.getTelefono());
        assertEquals("D".repeat(900), response.getDescripcionProfesional());
    }

    @Test
    void consultaDevuelveLosDatosDeLaCuenta() {
        Usuario usuario = new Usuario(PROVEEDOR_ID, "luis@example.com", "hash", RolUsuario.PROVEEDOR);
        usuario.setNombre("Luis");
        usuario.setApellido("Pérez");
        Proveedor proveedor = Proveedor.builder().usuarioId(PROVEEDOR_ID).usuario(usuario).telefono("3001234567").build();
        when(proveedorRepository.findById(PROVEEDOR_ID)).thenReturn(Optional.of(proveedor));
        when(perfilRepository.findById(PROVEEDOR_ID)).thenReturn(Optional.of(PerfilProveedor.builder().proveedorId(PROVEEDOR_ID).build()));

        PerfilProveedorResponseDTO response = service.consultar(PROVEEDOR_ID);

        assertEquals("luis@example.com", response.getCorreo());
        assertEquals("Luis", response.getNombres());
        assertEquals("Pérez", response.getApellidos());
        assertEquals("3001234567", response.getTelefono());
        assertNull(response.getEspecialidades());
    }

    @Test
    void aceptaUnaSolicitudValida() {
        assertTrue(validator.validate(solicitudValida()).isEmpty());
    }

    @Test
    void rechazaZonasVaciasTituloEnBlancoYExperienciaIrreal() {
        PerfilProveedorRequestDTO request = solicitudValida();
        request.setZonasAtencionIds(List.of());
        request.setTituloProfesional("   ");
        request.setAniosExperiencia(51);
        request.setNombres(" ");
        request.setApellidos("A".repeat(51));
        request.setTelefono("abc");

        Set<String> campos = validator.validate(request).stream()
                .map(ConstraintViolation::getPropertyPath)
                .map(Object::toString)
                .collect(Collectors.toSet());

        assertEquals(Set.of("zonasAtencionIds", "tituloProfesional", "aniosExperiencia", "nombres", "apellidos", "telefono"), campos);
    }

    private static PerfilProveedorRequestDTO solicitudValida() {
        PerfilProveedorRequestDTO request = new PerfilProveedorRequestDTO();
        request.setNombres(" Luis Alberto ");
        request.setApellidos(" Pérez Gómez ");
        request.setTelefono(" 3001234567 ");
        request.setTituloProfesional(" Masajista ");
        request.setAniosExperiencia(5);
        request.setZonasAtencionIds(List.of(ZONA_ID));
        return request;
    }
}
