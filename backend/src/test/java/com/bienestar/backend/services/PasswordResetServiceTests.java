package com.bienestar.backend.services;

import com.bienestar.backend.dto.RestablecerPasswordDTO;
import com.bienestar.backend.dto.SolicitudRecuperacionDTO;
import com.bienestar.backend.entities.RolUsuario;
import com.bienestar.backend.entities.Usuario;
import com.bienestar.backend.repositories.UsuarioRepository;
import com.bienestar.backend.services.security.JwtPasswordResetUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PasswordResetServiceTests {

    private static final String CORREO = "ana@example.com";

    private final UsuarioRepository usuarioRepository = mock(UsuarioRepository.class);
    private final EmailService emailService = mock(EmailService.class);
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private final List<String> enlaces = new ArrayList<>();
    private PasswordResetServiceImpl service;
    private Usuario usuario;

    @BeforeEach
    void setUp() {
        JwtPasswordResetUtil jwtUtil = new JwtPasswordResetUtil();
        ReflectionTestUtils.setField(jwtUtil, "secretMaster", "secreto-de-prueba-con-mas-de-32-bytes-utf8");
        ReflectionTestUtils.invokeMethod(jwtUtil, "validarYPrepararClave");

        service = new PasswordResetServiceImpl();
        ReflectionTestUtils.setField(service, "usuarioRepository", usuarioRepository);
        ReflectionTestUtils.setField(service, "jwtUtil", jwtUtil);
        ReflectionTestUtils.setField(service, "emailService", emailService);
        ReflectionTestUtils.setField(service, "passwordEncoder", passwordEncoder);
        ReflectionTestUtils.setField(service, "frontendUrl", "http://localhost:5173");

        usuario = new Usuario("usuario-1", CORREO, passwordEncoder.encode("ClaveVieja1"), RolUsuario.CLIENTE);
        when(usuarioRepository.findByCorreo(CORREO)).thenReturn(Optional.of(usuario));
        when(usuarioRepository.findById("usuario-1")).thenReturn(Optional.of(usuario));
        doAnswer(invocation -> enlaces.add(invocation.getArgument(1)))
                .when(emailService).enviarCorreoRecuperacion(anyString(), anyString());
    }

    @Test
    void unFalloDelServidorDeCorreoNoSeConvierteEnError500() {
        doThrow(new IllegalStateException("SMTP sin credenciales"))
                .when(emailService).enviarCorreoRecuperacion(anyString(), anyString());

        assertDoesNotThrow(() -> service.procesarSolicitudRecuperacion(solicitud()));
    }

    @Test
    void pedirUnNuevoEnlaceInvalidaElAnterior() {
        service.procesarSolicitudRecuperacion(solicitud());
        service.procesarSolicitudRecuperacion(solicitud());
        assertEquals(2, enlaces.size());

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> service.restablecerPassword(restablecer(token(enlaces.get(0)))));
        assertEquals("El enlace de recuperación es inválido o ha expirado", error.getMessage());

        assertDoesNotThrow(() -> service.restablecerPassword(restablecer(token(enlaces.get(1)))));
        assertNull(usuario.getResetNonce());
    }

    private static SolicitudRecuperacionDTO solicitud() {
        SolicitudRecuperacionDTO dto = new SolicitudRecuperacionDTO();
        dto.setCorreo(CORREO);
        return dto;
    }

    private static RestablecerPasswordDTO restablecer(String token) {
        RestablecerPasswordDTO dto = new RestablecerPasswordDTO();
        dto.setToken(token);
        dto.setNuevaContrasena("ClaveNueva2");
        return dto;
    }

    private static String token(String enlace) {
        return URLDecoder.decode(enlace.substring(enlace.indexOf("token=") + 6), StandardCharsets.UTF_8);
    }
}
