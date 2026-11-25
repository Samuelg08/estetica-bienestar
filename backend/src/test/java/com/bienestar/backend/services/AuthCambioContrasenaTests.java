package com.bienestar.backend.services;

import com.bienestar.backend.dto.AuthResponseDTO;
import com.bienestar.backend.dto.CambiarContrasenaRequestDTO;
import com.bienestar.backend.entities.RolUsuario;
import com.bienestar.backend.entities.Usuario;
import com.bienestar.backend.exceptions.CambioContrasenaInvalidoException;
import com.bienestar.backend.repositories.UsuarioRepository;
import com.bienestar.backend.services.impl.AuthServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuthCambioContrasenaTests {

    private final UsuarioRepository usuarioRepository = mock(UsuarioRepository.class);
    private final JwtEncoder jwtEncoder = mock(JwtEncoder.class);
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private AuthServiceImpl service;
    private Usuario usuario;

    @BeforeEach
    void setUp() {
        service = new AuthServiceImpl(usuarioRepository, passwordEncoder, jwtEncoder, 1800);
        usuario = new Usuario("usuario-1", "ana@example.com", passwordEncoder.encode("ClaveActual1"), RolUsuario.CLIENTE);
        usuario.setNombre("Ana");
        usuario.setApellido("Pérez");
        when(usuarioRepository.findById("usuario-1")).thenReturn(Optional.of(usuario));
        when(jwtEncoder.encode(any(JwtEncoderParameters.class))).thenReturn(
                Jwt.withTokenValue("token-nuevo").header("alg", "HS256").claim("sub", "usuario-1").build());
    }

    @Test
    void rechazaContrasenaActualIncorrecta() {
        CambioContrasenaInvalidoException error = assertThrows(CambioContrasenaInvalidoException.class,
                () -> service.cambiarContrasena("usuario-1", new CambiarContrasenaRequestDTO("Equivocada1", "ClaveNueva2")));

        assertTrue(error.getErrores().containsKey("contrasenaActual"));
        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    @Test
    void rechazaNuevaContrasenaIgualALaActual() {
        CambioContrasenaInvalidoException error = assertThrows(CambioContrasenaInvalidoException.class,
                () -> service.cambiarContrasena("usuario-1", new CambiarContrasenaRequestDTO("ClaveActual1", "ClaveActual1")));

        assertTrue(error.getErrores().containsKey("nuevaContrasena"));
    }

    @Test
    void cambiaLaContrasenaInvalidaOtrasSesionesYEntregaTokenNuevo() {
        AuthResponseDTO respuesta = service.cambiarContrasena("usuario-1",
                new CambiarContrasenaRequestDTO("ClaveActual1", "ClaveNueva2"));

        assertTrue(passwordEncoder.matches("ClaveNueva2", usuario.getPasswordHash()));
        assertEquals(1, usuario.getVersionSesion());
        assertEquals("token-nuevo", respuesta.accessToken());
        assertEquals("Ana", respuesta.nombre());
        verify(usuarioRepository).save(usuario);
    }
}
