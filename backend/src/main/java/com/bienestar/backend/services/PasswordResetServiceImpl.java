package com.bienestar.backend.services;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;

import com.bienestar.backend.dto.RestablecerPasswordDTO;
import com.bienestar.backend.dto.SolicitudRecuperacionDTO;
import com.bienestar.backend.entities.Usuario;
import com.bienestar.backend.repositories.UsuarioRepository;
import com.bienestar.backend.services.security.JwtPasswordResetUtil;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.transaction.Transactional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;


@Service
public class PasswordResetServiceImpl implements IPasswordResetService {

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private JwtPasswordResetUtil jwtUtil;

    @Autowired
    private EmailService emailService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Value("${app.frontend.url:http://localhost:5173}")
    private String frontendUrl;

    @Override
    public void procesarSolicitudRecuperacion(SolicitudRecuperacionDTO dto) {
        String correo = dto.getCorreo().trim().toLowerCase(Locale.ROOT);
        Optional<Usuario> usuarioOpt = usuarioRepository.findByCorreo(correo);

        if (usuarioOpt.isPresent()) {
            Usuario usuario = usuarioOpt.get();
            String token = jwtUtil.generarToken(usuario.getId(), usuario.getCorreo(), usuario.getPasswordHash());
            String urlEnlace = frontendUrl.replaceAll("/+$", "")
                    + "/#/restablecer-password?token="
                    + URLEncoder.encode(token, StandardCharsets.UTF_8);

            try {
                emailService.enviarCorreoRecuperacion(usuario.getCorreo(), urlEnlace);
            } catch (Exception e) {
                throw new IllegalStateException("No se pudo enviar el correo de recuperación", e);
            }
        }
    }

    @Override
    @Transactional
    public void restablecerPassword(RestablecerPasswordDTO dto) {
        byte[] passwordBytes = dto.getNuevaContrasena().getBytes(StandardCharsets.UTF_8);
        if (passwordBytes.length > 72) {
            throw new IllegalArgumentException("La contraseña no puede exceder 72 bytes en UTF-8");
        }

        Claims claims;
        try {
            claims = jwtUtil.validarYObtenerClaims(dto.getToken());
        } catch (JwtException e) {
            throw new IllegalArgumentException("El enlace de recuperación es inválido o ha expirado");
        }

        if (!"PASSWORD_RESET".equals(claims.get("purpose"))) {
            throw new IllegalArgumentException("Propósito del token inválido");
        }
        String usuarioId = claims.getSubject();
        if (usuarioId == null || usuarioId.isBlank()) {
            throw new IllegalArgumentException("Token o usuario inválido");
        }

        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new IllegalArgumentException("Token o usuario inválido"));

        String correoToken = claims.get("email", String.class);
        if (correoToken == null || !correoToken.equals(usuario.getCorreo())
                || !jwtUtil.correspondeAHashActual(claims, usuario.getPasswordHash())) {
            throw new IllegalArgumentException("El enlace de recuperación es inválido o ha expirado");
        }

        if (passwordEncoder.matches(dto.getNuevaContrasena(), usuario.getPasswordHash())) {
            throw new IllegalArgumentException("La nueva contraseña debe ser diferente a la actual.");
        }

        String nuevaPasswordHash = passwordEncoder.encode(dto.getNuevaContrasena());
        usuario.setPasswordHash(nuevaPasswordHash);
        usuario.setVersionSesion(usuario.getVersionSesion() + 1);

        usuarioRepository.save(usuario);
    }
}
