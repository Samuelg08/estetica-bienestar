package com.bienestar.backend.services;

import com.bienestar.backend.dto.RegistroUsuarioRequestDTO;
import com.bienestar.backend.dto.RegistroUsuarioResponseDTO;
import com.bienestar.backend.entities.PerfilProveedor;
import com.bienestar.backend.entities.Proveedor;
import com.bienestar.backend.entities.RolUsuario;
import com.bienestar.backend.entities.Usuario;
import com.bienestar.backend.entities.ZonaAtencion;
import com.bienestar.backend.repositories.PerfilProveedorRepository;
import com.bienestar.backend.repositories.ProveedorRepository;
import com.bienestar.backend.repositories.UsuarioRepository;
import com.bienestar.backend.repositories.ZonaAtencionRepository;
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

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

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
        usuarioService = new UsuarioServiceImpl(
                usuarioRepository,
                proveedorRepository,
                passwordEncoder,
                perfilProveedorRepository,
                zonaAtencionRepository
        );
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
        assertNotNull(guardado.getCliente());
        assertEquals("Calle 10 # 5-20", guardado.getCliente().getDireccionPrincipal());
        verify(proveedorRepository, never()).saveAndFlush(any(Proveedor.class));
        verify(perfilProveedorRepository, never()).save(any(PerfilProveedor.class));
    }

    @Test
    void registraProveedorYVinculaSuPerfilAlUsuarioGuardado() {
        when(usuarioRepository.existsByCorreo("cliente@example.com")).thenReturn(false);
        simularGuardadoDeUsuarioConId();
        when(proveedorRepository.saveAndFlush(any(Proveedor.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ZonaAtencion zona = new ZonaAtencion("zona-1", "Comuna 1 - San Antonio");
        when(zonaAtencionRepository.findAllById(Set.of("zona-1"))).thenReturn(List.of(zona));

        RegistroUsuarioRequestDTO request = request(RolUsuario.PROVEEDOR);
        request.setTelefono("3001234567");
        request.setZonaAtencion("Comuna 1 - San Antonio");
        request.setZonasAtencionIds(List.of("zona-1"));
        request.setDescripcionPerfil("Esteticista con experiencia en tratamientos faciales");

        RegistroUsuarioResponseDTO response = usuarioService.registrar(request);

        ArgumentCaptor<Proveedor> proveedorCaptor = ArgumentCaptor.forClass(Proveedor.class);
        verify(proveedorRepository).saveAndFlush(proveedorCaptor.capture());
        Proveedor proveedor = proveedorCaptor.getValue();
        assertEquals(response.id(), proveedor.getUsuario().getId());
        assertEquals("Comuna 1 - San Antonio", proveedor.getZonaAtencion());
        assertEquals("3001234567", proveedor.getUsuario().getTelefono());
        assertEquals(RolUsuario.PROVEEDOR, response.rol());

        ArgumentCaptor<PerfilProveedor> perfilCaptor = ArgumentCaptor.forClass(PerfilProveedor.class);
        verify(perfilProveedorRepository).save(perfilCaptor.capture());
        PerfilProveedor perfil = perfilCaptor.getValue();
        assertEquals(response.id(), perfil.getProveedorId());
        assertEquals("Esteticista con experiencia en tratamientos faciales", perfil.getDescripcionProfesional());
        assertEquals(1, perfil.getZonasAtencion().size());
        assertTrue(perfil.getZonasAtencion().contains(zona));
    }

    @Test
    void registraProveedorTruncandoZonaAtencionSiExcedeCienCaracteres() {
        when(usuarioRepository.existsByCorreo("cliente@example.com")).thenReturn(false);
        simularGuardadoDeUsuarioConId();
        when(proveedorRepository.saveAndFlush(any(Proveedor.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ZonaAtencion zona1 = new ZonaAtencion("zona-1", "Comuna 1 - San Antonio de Padua y los Cerros Orientales de Cali");
        ZonaAtencion zona2 = new ZonaAtencion("zona-2", "Comuna 2 - Santa Rita y Santa Teresita del Valle de Santiago de Cali");
        when(zonaAtencionRepository.findAllById(Set.of("zona-1", "zona-2"))).thenReturn(List.of(zona1, zona2));

        RegistroUsuarioRequestDTO request = request(RolUsuario.PROVEEDOR);
        request.setTelefono("3001234567");
        String textoLargo = "Comuna 1 - San Antonio de Padua y los Cerros Orientales de Cali, Comuna 2 - Santa Rita y Santa Teresita del Valle de Santiago de Cali";
        request.setZonaAtencion(textoLargo);
        request.setZonasAtencionIds(List.of("zona-1", "zona-2"));

        RegistroUsuarioResponseDTO response = usuarioService.registrar(request);

        ArgumentCaptor<Proveedor> proveedorCaptor = ArgumentCaptor.forClass(Proveedor.class);
        verify(proveedorRepository).saveAndFlush(proveedorCaptor.capture());
        Proveedor proveedor = proveedorCaptor.getValue();
        assertTrue(proveedor.getZonaAtencion().length() <= 100);
        assertTrue(proveedor.getZonaAtencion().endsWith("..."));
    }

    @Test
    void registraProveedorDerivandoZonaAtencionSiNoSeEnviaTextoExplicito() {
        when(usuarioRepository.existsByCorreo("cliente@example.com")).thenReturn(false);
        simularGuardadoDeUsuarioConId();
        when(proveedorRepository.saveAndFlush(any(Proveedor.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ZonaAtencion zona = new ZonaAtencion("zona-1", "Comuna 1 - San Antonio");
        when(zonaAtencionRepository.findAllById(Set.of("zona-1"))).thenReturn(List.of(zona));

        RegistroUsuarioRequestDTO request = request(RolUsuario.PROVEEDOR);
        request.setTelefono("3001234567");
        request.setZonasAtencionIds(List.of("zona-1"));

        RegistroUsuarioResponseDTO response = usuarioService.registrar(request);

        ArgumentCaptor<Proveedor> proveedorCaptor = ArgumentCaptor.forClass(Proveedor.class);
        verify(proveedorRepository).saveAndFlush(proveedorCaptor.capture());
        Proveedor proveedor = proveedorCaptor.getValue();
        assertEquals("Comuna 1 - San Antonio", proveedor.getZonaAtencion());
    }

    @Test
    void rechazaProveedorConZonasAtencionDuplicadas() {
        RegistroUsuarioRequestDTO request = request(RolUsuario.PROVEEDOR);
        request.setTelefono("3001234567");
        request.setZonasAtencionIds(List.of("zona-1", "zona-1"));

        DatosRegistroInvalidosException exception = assertThrows(
                DatosRegistroInvalidosException.class,
                () -> usuarioService.registrar(request)
        );

        assertTrue(exception.getErrores().containsKey("zonasAtencionIds"));
        verify(usuarioRepository, never()).saveAndFlush(any(Usuario.class));
    }

    @Test
    void rechazaProveedorConMasDeTreintaYSieteZonas() {
        List<String> muchasZonas = new ArrayList<>();
        for (int i = 1; i <= 38; i++) {
            muchasZonas.add("zona-" + i);
        }

        RegistroUsuarioRequestDTO request = request(RolUsuario.PROVEEDOR);
        request.setTelefono("3001234567");
        request.setZonasAtencionIds(muchasZonas);

        DatosRegistroInvalidosException exception = assertThrows(
                DatosRegistroInvalidosException.class,
                () -> usuarioService.registrar(request)
        );

        assertTrue(exception.getErrores().containsKey("zonasAtencionIds"));
        verify(usuarioRepository, never()).saveAndFlush(any(Usuario.class));
    }

    @Test
    void rechazaProveedorConZonasInexistentes() {
        when(usuarioRepository.existsByCorreo("cliente@example.com")).thenReturn(false);
        when(zonaAtencionRepository.findAllById(Set.of("zona-inexistente"))).thenReturn(List.of());

        RegistroUsuarioRequestDTO request = request(RolUsuario.PROVEEDOR);
        request.setTelefono("3001234567");
        request.setZonasAtencionIds(List.of("zona-inexistente"));

        DatosRegistroInvalidosException exception = assertThrows(
                DatosRegistroInvalidosException.class,
                () -> usuarioService.registrar(request)
        );

        assertTrue(exception.getErrores().containsKey("zonasAtencionIds"));
        verify(usuarioRepository, never()).saveAndFlush(any(Usuario.class));
        verify(proveedorRepository, never()).saveAndFlush(any(Proveedor.class));
        verify(perfilProveedorRepository, never()).save(any(PerfilProveedor.class));
    }

    @Test
    void rechazaProveedorConIdsDeZonaInvalidos() {
        RegistroUsuarioRequestDTO request = request(RolUsuario.PROVEEDOR);
        request.setTelefono("3001234567");
        request.setZonasAtencionIds(List.of("   "));

        DatosRegistroInvalidosException exception = assertThrows(
                DatosRegistroInvalidosException.class,
                () -> usuarioService.registrar(request)
        );

        assertTrue(exception.getErrores().containsKey("zonasAtencionIds"));
        verify(usuarioRepository, never()).saveAndFlush(any(Usuario.class));
    }

    @Test
    void setterZonaAtencionTruncaEspaciosYTextoMayorACienCaracteres() {
        RegistroUsuarioRequestDTO request = new RegistroUsuarioRequestDTO();
        request.setZonaAtencion("  " + "A".repeat(110) + "  ");
        assertEquals(100, request.getZonaAtencion().length());
        assertTrue(request.getZonaAtencion().endsWith("..."));

        request.setZonaAtencion("  Comuna 1  ");
        assertEquals("Comuna 1", request.getZonaAtencion());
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
        assertTrue(exception.getErrores().containsKey("zonasAtencionIds"));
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

    private void simularGuardadoDeUsuarioConId() {
        when(usuarioRepository.saveAndFlush(any(Usuario.class))).thenAnswer(invocation -> {
            Usuario usuario = invocation.getArgument(0);
            usuario.setId("usuario-123");
            return usuario;
        });
    }

    private RegistroUsuarioRequestDTO request(RolUsuario rol) {
        RegistroUsuarioRequestDTO request = new RegistroUsuarioRequestDTO();
        request.setCorreo("  Cliente@Example.com ");
        request.setContrasena("ClaveSegura1");
        request.setRol(rol);
        request.setNombre("Ana");
        request.setApellido("Perez");
        return request;
    }

    private RegistroUsuarioRequestDTO requestCliente() {
        RegistroUsuarioRequestDTO request = request(RolUsuario.CLIENTE);
        request.setDireccionPrincipal("Calle 10 # 5-20");
        return request;
    }
}
