package com.bienestar.backend.services;

import com.bienestar.backend.dto.RegistroUsuarioRequestDTO;
import com.bienestar.backend.dto.RegistroUsuarioResponseDTO;
import com.bienestar.backend.entities.Proveedor;
import com.bienestar.backend.entities.RolUsuario;
import com.bienestar.backend.entities.Usuario;
import com.bienestar.backend.repositories.ProveedorRepository;
import com.bienestar.backend.repositories.UsuarioRepository;
import com.bienestar.backend.services.UsuarioServiceExceptions.CorreoDuplicadoException;
import com.bienestar.backend.services.UsuarioServiceExceptions.DatosRegistroInvalidosException;
import com.bienestar.backend.services.impl.UsuarioServiceImpl;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceTests {

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private ProveedorRepository proveedorRepository;

    private IUsuarioService usuarioService;

    @BeforeEach
    void setUp() {
        PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
        usuarioService = new UsuarioServiceImpl(usuarioRepository, proveedorRepository, passwordEncoder);
    }

    @Test
    void registraClienteConContrasenaHasheadaYNoCreaPerfilProveedor() {
        when(usuarioRepository.existsByCorreo("cliente@example.com")).thenReturn(false);
        when(usuarioRepository.saveAndFlush(any(Usuario.class))).thenAnswer(invocation -> invocation.getArgument(0));

        RegistroUsuarioResponseDTO response = usuarioService.registrar(request(RolUsuario.CLIENTE));

        ArgumentCaptor<Usuario> usuarioCaptor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).saveAndFlush(usuarioCaptor.capture());
        Usuario guardado = usuarioCaptor.getValue();
        assertEquals(RolUsuario.CLIENTE, response.rol());
        assertEquals("cliente@example.com", response.correo());
        assertNotEquals("ClaveSegura1", guardado.getPasswordHash());
        assertTrue(new BCryptPasswordEncoder().matches("ClaveSegura1", guardado.getPasswordHash()));
        verify(proveedorRepository, never()).saveAndFlush(any(Proveedor.class));
    }

    @Test
    void registraProveedorYGuardaSuPerfilConElMismoId() {
        when(usuarioRepository.existsByCorreo("cliente@example.com")).thenReturn(false);
        when(usuarioRepository.saveAndFlush(any(Usuario.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(proveedorRepository.saveAndFlush(any(Proveedor.class))).thenAnswer(invocation -> invocation.getArgument(0));

        RegistroUsuarioRequestDTO request = request(RolUsuario.PROVEEDOR);
        request.setNombreCompleto("Ana Proveedora");
        request.setTituloProfesional("Esteticista");
        request.setAniosExperiencia(0);
        request.setTelefono("3001234567");

        RegistroUsuarioResponseDTO response = usuarioService.registrar(request);

        ArgumentCaptor<Proveedor> proveedorCaptor = ArgumentCaptor.forClass(Proveedor.class);
        verify(proveedorRepository).saveAndFlush(proveedorCaptor.capture());
        assertEquals(response.id(), proveedorCaptor.getValue().getUsuarioId());
        assertEquals("Ana Proveedora", proveedorCaptor.getValue().getNombreCompleto());
        assertEquals(RolUsuario.PROVEEDOR, response.rol());
    }

    @Test
    void noPermiteCorreoDuplicado() {
        when(usuarioRepository.existsByCorreo("cliente@example.com")).thenReturn(true);

        assertThrows(CorreoDuplicadoException.class,
                () -> usuarioService.registrar(request(RolUsuario.CLIENTE)));
        verify(usuarioRepository, never()).saveAndFlush(any(Usuario.class));
    }

    @Test
    void exigeDatosProfesionalesCuandoElRolEsProveedor() {
        RegistroUsuarioRequestDTO request = request(RolUsuario.PROVEEDOR);

        DatosRegistroInvalidosException exception = assertThrows(
                DatosRegistroInvalidosException.class,
                () -> usuarioService.registrar(request)
        );

        assertTrue(exception.getErrores().containsKey("nombreCompleto"));
        assertTrue(exception.getErrores().containsKey("tituloProfesional"));
        assertTrue(exception.getErrores().containsKey("aniosExperiencia"));
        assertTrue(exception.getErrores().containsKey("telefono"));
        verify(usuarioRepository, never()).saveAndFlush(any(Usuario.class));
    }

    @Test
    void validaCorreoConFormatoYContrasenaConLetraYNumero() {
        RegistroUsuarioRequestDTO request = request(RolUsuario.CLIENTE);
        request.setCorreo("correo-invalido");
        request.setContrasena("sin-numero");

        Validator validator = Validation.buildDefaultValidatorFactory().getValidator();
        var violations = validator.validate(request);

        assertTrue(violations.stream().anyMatch(v -> v.getPropertyPath().toString().equals("correo")));
        assertTrue(violations.stream().anyMatch(v -> v.getPropertyPath().toString().equals("contrasena")));
    }

    private RegistroUsuarioRequestDTO request(RolUsuario rol) {
        RegistroUsuarioRequestDTO request = new RegistroUsuarioRequestDTO();
        request.setCorreo("  Cliente@Example.com ");
        request.setContrasena("ClaveSegura1");
        request.setRol(rol);
        return request;
    }
}
