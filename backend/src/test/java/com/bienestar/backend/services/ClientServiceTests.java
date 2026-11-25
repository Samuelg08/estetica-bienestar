package com.bienestar.backend.services;

import com.bienestar.backend.dto.ClientProfileRequestDTO;
import com.bienestar.backend.dto.ClientProfileResponseDTO;
import com.bienestar.backend.entities.Cliente;
import com.bienestar.backend.entities.RolUsuario;
import com.bienestar.backend.entities.Usuario;
import com.bienestar.backend.repositories.ClienteRepository;
import com.bienestar.backend.repositories.UsuarioRepository;
import com.bienestar.backend.services.impl.ClientServiceImpl;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClientServiceTests {

    private static final String CLIENTE_ID = "cliente-001";
    private static final String CORREO = "cliente@example.com";

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private ClienteRepository clienteRepository;

    private IClientService clientService;
    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @BeforeEach
    void setUp() {
        clientService = new ClientServiceImpl(usuarioRepository, clienteRepository);
    }

    @Test
    void consultaPerfilVacioConElCorreoCuandoElClienteAunNoLoCompleta() {
        when(usuarioRepository.findById(CLIENTE_ID)).thenReturn(Optional.of(usuario(RolUsuario.CLIENTE)));
        when(clienteRepository.findById(CLIENTE_ID)).thenReturn(Optional.empty());

        ClientProfileResponseDTO response = clientService.consultarPerfil(CLIENTE_ID);

        assertEquals(CORREO, response.correo());
        assertNull(response.nombres());
        assertNull(response.apellidos());
        assertNull(response.telefono());
        assertNull(response.direccionAtencion());
        assertNull(response.barrioComuna());
    }

    @Test
    void consultaPerfilGuardadoJuntoAlCorreoDeLaCuenta() {
        Usuario usuarioMock = usuario(RolUsuario.CLIENTE);
        usuarioMock.setNombre("Laura");
        usuarioMock.setApellido("Gómez");
        when(usuarioRepository.findById(CLIENTE_ID)).thenReturn(Optional.of(usuarioMock));
        when(clienteRepository.findById(CLIENTE_ID)).thenReturn(Optional.of(
                new Cliente(CLIENTE_ID, "Laura Gómez", "3001234567", "Calle 5 # 38-20", "Comuna 17")));

        ClientProfileResponseDTO response = clientService.consultarPerfil(CLIENTE_ID);

        assertEquals(CORREO, response.correo());
        assertEquals("Laura", response.nombres());
        assertEquals("Gómez", response.apellidos());
        assertEquals("3001234567", response.telefono());
        assertEquals("Calle 5 # 38-20", response.direccionAtencion());
        assertEquals("Comuna 17", response.barrioComuna());
    }

    @Test
    void actualizaPerfilConElIdDeLaSesionYSinEspaciosSobrantesYSincronizaUsuario() {
        Usuario usuarioMock = usuario(RolUsuario.CLIENTE);
        when(usuarioRepository.findById(CLIENTE_ID)).thenReturn(Optional.of(usuarioMock));
        when(clienteRepository.save(any(Cliente.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ClientProfileResponseDTO response = clientService.actualizarPerfil(CLIENTE_ID,
                new ClientProfileRequestDTO("  María José ", " Gómez Restrepo ", " 3001234567 ", " Calle 5 # 38-20 ", " Comuna 17 "));

        ArgumentCaptor<Cliente> captorCliente = ArgumentCaptor.forClass(Cliente.class);
        verify(clienteRepository).save(captorCliente.capture());
        Cliente guardado = captorCliente.getValue();
        assertEquals(CLIENTE_ID, guardado.getUsuarioId());
        assertEquals("María José Gómez Restrepo", guardado.getNombreCompleto());
        assertEquals("3001234567", guardado.getTelefono());
        assertEquals("Calle 5 # 38-20", guardado.getDireccionAtencion());
        assertEquals("Comuna 17", guardado.getBarrioComuna());

        ArgumentCaptor<Usuario> captorUsuario = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(captorUsuario.capture());
        Usuario usuarioGuardado = captorUsuario.getValue();
        assertEquals("María José", usuarioGuardado.getNombre());
        assertEquals("Gómez Restrepo", usuarioGuardado.getApellido());
        assertEquals("3001234567", usuarioGuardado.getTelefono());

        assertEquals(CORREO, response.correo());
        assertEquals("María José", response.nombres());
        assertEquals("Gómez Restrepo", response.apellidos());
    }

    @Test
    void rechazaActualizarElPerfilDeUnProveedor() {
        when(usuarioRepository.findById(CLIENTE_ID)).thenReturn(Optional.of(usuario(RolUsuario.PROVEEDOR)));

        assertThrows(EntityNotFoundException.class, () -> clientService.actualizarPerfil(CLIENTE_ID, perfilValido()));

        verify(clienteRepository, never()).save(any(Cliente.class));
    }

    @Test
    void rechazaConsultarElPerfilDeUnUsuarioInexistente() {
        when(usuarioRepository.findById(CLIENTE_ID)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> clientService.consultarPerfil(CLIENTE_ID));

        verify(clienteRepository, never()).findById(any(String.class));
    }

    @Test
    void aceptaUnPerfilValido() {
        assertTrue(validator.validate(perfilValido()).isEmpty());
    }

    @Test
    void rechazaCamposVaciosYTelefonoConFormatoInvalido() {
        Set<ConstraintViolation<ClientProfileRequestDTO>> violaciones = validator.validate(
                new ClientProfileRequestDTO(" ", " ", "abc", "", " "));

        Set<String> campos = violaciones.stream()
                .map(violacion -> violacion.getPropertyPath().toString())
                .collect(Collectors.toSet());
        assertEquals(Set.of("nombres", "apellidos", "telefono", "direccionAtencion", "barrioComuna"), campos);
    }

    @Test
    void rechazaCamposQueSuperanLasLongitudesDeLaSolicitud() {
        Set<ConstraintViolation<ClientProfileRequestDTO>> violaciones = validator.validate(
                new ClientProfileRequestDTO("N".repeat(51), "A".repeat(51), "3001234567", "D".repeat(101), "B".repeat(51)));

        Set<String> campos = violaciones.stream()
                .map(violacion -> violacion.getPropertyPath().toString())
                .collect(Collectors.toSet());
        assertEquals(Set.of("nombres", "apellidos", "direccionAtencion", "barrioComuna"), campos);
    }

    private static ClientProfileRequestDTO perfilValido() {
        return new ClientProfileRequestDTO("Laura", "Gómez", "+57 300 123 4567", "Calle 5 # 38-20", "Comuna 17");
    }

    private static Usuario usuario(RolUsuario rol) {
        return new Usuario(CLIENTE_ID, CORREO, "hash", rol);
    }
}
