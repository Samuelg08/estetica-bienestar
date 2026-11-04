package com.bienestar.backend.services;

import com.bienestar.backend.dto.RegistroUsuarioRequestDTO;
import com.bienestar.backend.dto.RegistroUsuarioResponseDTO;
import com.bienestar.backend.entities.Proveedor;
import com.bienestar.backend.entities.RolUsuario;
import com.bienestar.backend.entities.Usuario;
import com.bienestar.backend.repositories.ProveedorRepository;
import com.bienestar.backend.repositories.PerfilProveedorRepository;
import com.bienestar.backend.repositories.ZonaAtencionRepository;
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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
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

    @Mock
    private PerfilProveedorRepository perfilProveedorRepository;

    @Mock
    private ZonaAtencionRepository zonaAtencionRepository;

    private IUsuarioService usuarioService;

    @BeforeEach
    void setUp() {
        PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
        usuarioService = new UsuarioServiceImpl(usuarioRepository, proveedorRepository, passwordEncoder,
                perfilProveedorRepository, zonaAtencionRepository);
    }

    @Test
    void registraClienteConContrasenaHasheadaYNoCreaPerfilProveedor() {
        when(usuarioRepository.existsByCorreo("cliente@example.com")).thenReturn(false);
        simularGuardadoDeUsuarioConId();

        RegistroUsuarioResponseDTO response = usuarioService.registrar(requestCliente());

        ArgumentCaptor<Usuario> usuarioCaptor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).saveAndFlush(usuarioCaptor.capture());
        Usuario guardado = usuarioCaptor.getValue();
        assertEquals(RolUsuario.CLIENTE, response.rol());
        assertEquals("cliente@example.com", response.correo());
        assertEquals("usuario-123", response.id());
        assertEquals("Ana", guardado.getNombre());
        assertEquals("Perez", guardado.getApellido());
        assertNotEquals("ClaveSegura1", guardado.getPasswordHash());
        assertTrue(new BCryptPasswordEncoder().matches("ClaveSegura1", guardado.getPasswordHash()));
        // El perfil de cliente se guarda en cascada junto con el usuario
        assertNotNull(guardado.getCliente());
        assertEquals("Calle 10 # 5-20", guardado.getCliente().getDireccionPrincipal());
        verify(proveedorRepository, never()).saveAndFlush(any(Proveedor.class));
    }

    @Test
    void registraProveedorYVinculaSuPerfilAlUsuarioGuardado() {
        when(usuarioRepository.existsByCorreo("cliente@example.com")).thenReturn(false);
        simularGuardadoDeUsuarioConId();
        when(proveedorRepository.saveAndFlush(any(Proveedor.class))).thenAnswer(invocation -> invocation.getArgument(0));

        RegistroUsuarioRequestDTO request = request(RolUsuario.PROVEEDOR);
        request.setTelefono("3001234567");
        request.setZonaAtencion("Cali norte");
        request.setDescripcionPerfil("Esteticista con experiencia en tratamientos faciales");

        RegistroUsuarioResponseDTO response = usuarioService.registrar(request);

        ArgumentCaptor<Proveedor> proveedorCaptor = ArgumentCaptor.forClass(Proveedor.class);
        verify(proveedorRepository).saveAndFlush(proveedorCaptor.capture());
        Proveedor proveedor = proveedorCaptor.getValue();
        // El id del proveedor lo deriva Hibernate (@MapsId) a partir de su usuario;
        // en un test con mocks se comprueba a través de la relación.
        assertEquals(response.id(), proveedor.getUsuario().getId());
        assertEquals("Cali norte", proveedor.getZonaAtencion());
        assertEquals("3001234567", proveedor.getUsuario().getTelefono());
        assertEquals(RolUsuario.PROVEEDOR, response.rol());
    }

    @Test
    void noPermiteCorreoDuplicado() {
        when(usuarioRepository.existsByCorreo("cliente@example.com")).thenReturn(true);

        assertThrows(CorreoDuplicadoException.class,
                () -> usuarioService.registrar(requestCliente()));
        verify(usuarioRepository, never()).saveAndFlush(any(Usuario.class));
    }

    @Test
    void exigeDatosDelPerfilCuandoElRolEsProveedor() {
        RegistroUsuarioRequestDTO request = request(RolUsuario.PROVEEDOR);

        DatosRegistroInvalidosException exception = assertThrows(
                DatosRegistroInvalidosException.class,
                () -> usuarioService.registrar(request)
        );

        assertTrue(exception.getErrores().containsKey("telefono"));
        assertTrue(exception.getErrores().containsKey("zonaAtencion"));
        // La descripción del perfil es opcional
        assertFalse(exception.getErrores().containsKey("descripcionPerfil"));
        verify(usuarioRepository, never()).saveAndFlush(any(Usuario.class));
    }

    @Test
    void exigeDireccionPrincipalCuandoElRolEsCliente() {
        RegistroUsuarioRequestDTO request = request(RolUsuario.CLIENTE);

        DatosRegistroInvalidosException exception = assertThrows(
                DatosRegistroInvalidosException.class,
                () -> usuarioService.registrar(request)
        );

        assertTrue(exception.getErrores().containsKey("direccionPrincipal"));
        verify(usuarioRepository, never()).saveAndFlush(any(Usuario.class));
    }

    @Test
    void exigeNombreYApellidoEnTodosLosRoles() {
        RegistroUsuarioRequestDTO request = requestCliente();
        request.setNombre(" ");
        request.setApellido(null);

        DatosRegistroInvalidosException exception = assertThrows(
                DatosRegistroInvalidosException.class,
                () -> usuarioService.registrar(request)
        );

        assertTrue(exception.getErrores().containsKey("nombre"));
        assertTrue(exception.getErrores().containsKey("apellido"));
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

    /** Simula el guardado de JPA: devuelve el mismo usuario con el id ya generado. */
    private void simularGuardadoDeUsuarioConId() {
        when(usuarioRepository.saveAndFlush(any(Usuario.class))).thenAnswer(invocation -> {
            Usuario usuario = invocation.getArgument(0);
            usuario.setId("usuario-123");
            return usuario;
        });
    }

    /** Datos comunes a todos los roles. */
    private RegistroUsuarioRequestDTO request(RolUsuario rol) {
        RegistroUsuarioRequestDTO request = new RegistroUsuarioRequestDTO();
        request.setCorreo("  Cliente@Example.com ");
        request.setContrasena("ClaveSegura1");
        request.setRol(rol);
        request.setNombre("Ana");
        request.setApellido("Perez");
        return request;
    }

    /** Datos completos de un cliente. */
    private RegistroUsuarioRequestDTO requestCliente() {
        RegistroUsuarioRequestDTO request = request(RolUsuario.CLIENTE);
        request.setDireccionPrincipal("Calle 10 # 5-20");
        return request;
    }
}
