package com.bienestar.backend.services;

import com.bienestar.backend.dto.CambioEstadoServicioRequestDTO;
import com.bienestar.backend.dto.ServicioRequestDTO;
import com.bienestar.backend.dto.ServicioResponseDTO;
import com.bienestar.backend.entities.Servicio;
import com.bienestar.backend.exceptions.ServicioAjenoException;
import com.bienestar.backend.repositories.ProveedorRepository;
import com.bienestar.backend.repositories.ServicioRepository;
import com.bienestar.backend.services.impl.ServicioServiceImpl;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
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
    void rechazaRegistrarServicioParaOtroProveedorSinGuardar() {
        ServicioRepository repository = mock(ServicioRepository.class);
        ProveedorRepository proveedorRepository = mock(ProveedorRepository.class);
        ServicioRequestDTO request = requestValido();
        request.setProveedorId("proveedor-002");
        IServicioService service = new ServicioServiceImpl(repository, proveedorRepository);

        assertThrows(ServicioAjenoException.class,
                () -> service.registrarServicio(request, "proveedor-001"));

        verify(repository, never()).save(any(Servicio.class));
        verify(proveedorRepository, never()).existsById("proveedor-001");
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

    @Test
    void consultaServicioPropioYListaCatalogoDelProveedor() {
        ServicioRepository repository = mock(ServicioRepository.class);
        ProveedorRepository proveedorRepository = mock(ProveedorRepository.class);
        Servicio existente = servicioExistente("servicio-001", "proveedor-001", "ACTIVO");
        Servicio inactivo = servicioExistente("servicio-002", "proveedor-001", "INACTIVO");
        inactivo.setNombre("Aromaterapia integral");

        when(proveedorRepository.existsById("proveedor-001")).thenReturn(true);
        when(repository.findById("servicio-001")).thenReturn(Optional.of(existente));
        when(repository.findByProveedorId("proveedor-001")).thenReturn(List.of(existente, inactivo));

        IServicioService service = new ServicioServiceImpl(repository, proveedorRepository);

        ServicioResponseDTO consultado = service.consultarServicioPropio("servicio-001", "proveedor-001");
        assertEquals("servicio-001", consultado.getId());
        assertEquals("Masaje relajante", consultado.getNombre());
        assertEquals("ACTIVO", consultado.getEstado());

        List<ServicioResponseDTO> catalogo = service.listarServiciosPorProveedor("proveedor-001");
        assertEquals(2, catalogo.size());
        assertEquals("Aromaterapia integral", catalogo.get(0).getNombre());
        assertEquals("Masaje relajante", catalogo.get(1).getNombre());
    }

    @Test
    void actualizaInformacionDeServicioPropioSatisfactoriamente() {
        ServicioRepository repository = mock(ServicioRepository.class);
        ProveedorRepository proveedorRepository = mock(ProveedorRepository.class);
        Servicio existente = servicioExistente("servicio-001", "proveedor-001", "ACTIVO");

        when(repository.findById("servicio-001")).thenReturn(Optional.of(existente));
        when(repository.save(any(Servicio.class))).thenAnswer(invocation -> invocation.getArgument(0));

        IServicioService service = new ServicioServiceImpl(repository, proveedorRepository);
        ServicioRequestDTO actualizacion = ServicioRequestDTO.builder()
                .nombre("  Facial Hidratante  ")
                .categoria("Cuidado Facial")
                .descripcion("   ")
                .duracionMinutos(75)
                .precio(new BigDecimal("120000.00"))
                .estado("INACTIVO")
                .build();

        ServicioResponseDTO actualizado = service.actualizarServicio("servicio-001", actualizacion, "proveedor-001");

        assertEquals("servicio-001", actualizado.getId());
        assertEquals("Facial Hidratante", actualizado.getNombre());
        assertEquals("Cuidado Facial", actualizado.getCategoria());
        assertNull(actualizado.getDescripcion());
        assertEquals(75, actualizado.getDuracionMinutos());
        assertEquals(new BigDecimal("120000.00"), actualizado.getPrecio());
        assertEquals("INACTIVO", actualizado.getEstado());
        assertEquals("proveedor-001", actualizado.getProveedorId());
    }

    @Test
    void desactivaYReactivaServicioPropioConservandoNuevoEstado() {
        ServicioRepository repository = mock(ServicioRepository.class);
        ProveedorRepository proveedorRepository = mock(ProveedorRepository.class);
        Servicio existente = servicioExistente("servicio-001", "proveedor-001", "ACTIVO");

        when(repository.findById("servicio-001")).thenReturn(Optional.of(existente));
        when(repository.save(any(Servicio.class))).thenAnswer(invocation -> invocation.getArgument(0));

        IServicioService service = new ServicioServiceImpl(repository, proveedorRepository);

        ServicioResponseDTO desactivado = service.cambiarEstadoServicio(
                "servicio-001",
                CambioEstadoServicioRequestDTO.builder().estado("INACTIVO").build(),
                "proveedor-001"
        );
        assertEquals("INACTIVO", desactivado.getEstado());
        assertEquals("INACTIVO", existente.getEstado());

        ServicioResponseDTO reactivado = service.cambiarEstadoServicio(
                "servicio-001",
                CambioEstadoServicioRequestDTO.builder().estado("ACTIVO").build(),
                "proveedor-001"
        );
        assertEquals("ACTIVO", reactivado.getEstado());
        assertEquals("ACTIVO", existente.getEstado());
    }

    @Test
    void deniegaConsultaActualizacionYCambioDeEstadoEnServicioAjeno() {
        ServicioRepository repository = mock(ServicioRepository.class);
        ProveedorRepository proveedorRepository = mock(ProveedorRepository.class);
        Servicio ajeno = servicioExistente("servicio-ajeno", "proveedor-002", "ACTIVO");

        when(repository.findById("servicio-ajeno")).thenReturn(Optional.of(ajeno));

        IServicioService service = new ServicioServiceImpl(repository, proveedorRepository);
        ServicioRequestDTO intentoEdicion = ServicioRequestDTO.builder()
                .nombre("Servicio Modificado")
                .categoria("Depilación")
                .descripcion("Intento no autorizado")
                .duracionMinutos(45)
                .precio(new BigDecimal("50000.00"))
                .estado("INACTIVO")
                .build();

        assertThrows(ServicioAjenoException.class,
                () -> service.consultarServicioPropio("servicio-ajeno", "proveedor-001"));
        assertThrows(ServicioAjenoException.class,
                () -> service.actualizarServicio("servicio-ajeno", intentoEdicion, "proveedor-001"));
        assertThrows(ServicioAjenoException.class,
                () -> service.cambiarEstadoServicio(
                        "servicio-ajeno",
                        CambioEstadoServicioRequestDTO.builder().estado("INACTIVO").build(),
                        "proveedor-001"
                ));

        verify(repository, never()).save(any(Servicio.class));
        assertEquals("Masaje relajante", ajeno.getNombre());
        assertEquals("ACTIVO", ajeno.getEstado());
    }

    @Test
    void deniegaRegistroDeServicioCuandoProveedorIdEnPayloadPerteneceAOtroProveedor() {
        ServicioRepository repository = mock(ServicioRepository.class);
        ProveedorRepository proveedorRepository = mock(ProveedorRepository.class);
        IServicioService service = new ServicioServiceImpl(repository, proveedorRepository);

        ServicioRequestDTO request = requestValido();
        request.setNombre("Prueba E4");
        request.setProveedorId("proveedor-ajeno");

        assertThrows(ServicioAjenoException.class,
                () -> service.registrarServicio(request, "proveedor-001"));

        verify(repository, never()).save(any(Servicio.class));
    }

    @Test
    void permiteRegistroDeServicioCuandoProveedorIdEnPayloadCoincideConAutenticado() {
        ServicioRepository repository = mock(ServicioRepository.class);
        ProveedorRepository proveedorRepository = mock(ProveedorRepository.class);
        when(proveedorRepository.existsById("proveedor-001")).thenReturn(true);
        when(repository.save(any(Servicio.class))).thenAnswer(invocation -> invocation.getArgument(0));

        IServicioService service = new ServicioServiceImpl(repository, proveedorRepository);
        ServicioRequestDTO request = requestValido();
        request.setProveedorId("proveedor-001");

        ServicioResponseDTO response = service.registrarServicio(request, "proveedor-001");

        assertEquals("proveedor-001", response.getProveedorId());
        verify(repository).save(any(Servicio.class));
    }

    @Test
    void deniegaActualizacionDeServicioCuandoProveedorIdEnPayloadPerteneceAOtroProveedor() {
        ServicioRepository repository = mock(ServicioRepository.class);
        ProveedorRepository proveedorRepository = mock(ProveedorRepository.class);
        IServicioService service = new ServicioServiceImpl(repository, proveedorRepository);

        ServicioRequestDTO actualizacion = requestValido();
        actualizacion.setProveedorId("proveedor-ajeno");

        assertThrows(ServicioAjenoException.class,
                () -> service.actualizarServicio("servicio-001", actualizacion, "proveedor-001"));

        verify(repository, never()).save(any(Servicio.class));
    }

    @Test
    void deniegaCambioDeEstadoCuandoProveedorIdEnPayloadPerteneceAOtroProveedor() {
        ServicioRepository repository = mock(ServicioRepository.class);
        ProveedorRepository proveedorRepository = mock(ProveedorRepository.class);
        IServicioService service = new ServicioServiceImpl(repository, proveedorRepository);

        CambioEstadoServicioRequestDTO cambio = CambioEstadoServicioRequestDTO.builder()
                .estado("INACTIVO")
                .proveedorId("proveedor-ajeno")
                .build();

        assertThrows(ServicioAjenoException.class,
                () -> service.cambiarEstadoServicio("servicio-001", cambio, "proveedor-001"));

        verify(repository, never()).save(any(Servicio.class));
    }

    @Test
    void lanzaExcepcionCuandoElServicioNoExiste() {
        ServicioRepository repository = mock(ServicioRepository.class);
        ProveedorRepository proveedorRepository = mock(ProveedorRepository.class);
        when(repository.findById("inexistente")).thenReturn(Optional.empty());

        IServicioService service = new ServicioServiceImpl(repository, proveedorRepository);

        assertThrows(EntityNotFoundException.class,
                () -> service.consultarServicioPropio("inexistente", "proveedor-001"));
        assertThrows(EntityNotFoundException.class,
                () -> service.actualizarServicio("inexistente", requestValido(), "proveedor-001"));
        assertThrows(EntityNotFoundException.class,
                () -> service.cambiarEstadoServicio(
                        "inexistente",
                        CambioEstadoServicioRequestDTO.builder().estado("INACTIVO").build(),
                        "proveedor-001"
                ));
    }

    @Test
    void validaRestriccionesDeCambioEstadoRequest() {
        Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

        assertTrue(validator.validate(CambioEstadoServicioRequestDTO.builder().estado("ACTIVO").build()).isEmpty());
        assertTrue(validator.validate(CambioEstadoServicioRequestDTO.builder().estado("INACTIVO").build()).isEmpty());
        assertFalse(validator.validate(CambioEstadoServicioRequestDTO.builder().estado("").build()).isEmpty());
        assertFalse(validator.validate(CambioEstadoServicioRequestDTO.builder().estado("PAUSADO").build()).isEmpty());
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

    private Servicio servicioExistente(String id, String proveedorId, String estado) {
        return Servicio.builder()
                .id(id)
                .nombre("Masaje relajante")
                .categoria("Masajes Corporales")
                .descripcion("Sesión de relajación")
                .duracionMinutos(60)
                .precio(new BigDecimal("95000.00"))
                .estado(estado)
                .proveedorId(proveedorId)
                .build();
    }
}
