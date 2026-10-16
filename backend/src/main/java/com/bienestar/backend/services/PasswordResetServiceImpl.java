package com.bienestar.backend.services;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Locale;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;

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

    @Override
    public void procesarSolicitudRecuperacion(SolicitudRecuperacionDTO dto) {
        // El registro guarda el correo en minúsculas, así que se normaliza igual aquí
        String correo = dto.getCorreo().trim().toLowerCase(Locale.ROOT);
        Optional<Usuario> usuarioOpt = usuarioRepository.findByCorreo(correo);

        if (usuarioOpt.isPresent()) {
            Usuario usuario = usuarioOpt.get();
            String token = jwtUtil.generarToken(usuario.getId(), usuario.getCorreo(), usuario.getPasswordHash());

            String urlEnlace = "http://localhost:5173/#/restablecer-password?token=" + token;


            try{
                emailService.enviarCorreoRecuperacion(usuario.getCorreo(), urlEnlace);
                System.out.println("✅ Correo enviado exitosamente" );    

            } catch (Exception e) {
                System.err.println("❌ Error al enviar el correo: " + e.getMessage()); 
                e.printStackTrace();
            }
        }
    }

    @Override
    @Transactional
    public void restablecerPassword(RestablecerPasswordDTO dto) {
        String usuarioId = extraerUsuarioIdDeToken(dto.getToken());
        

        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new IllegalArgumentException("Token o usuario inválido"));

        if (passwordEncoder.matches(dto.getNuevaContrasena(), usuario.getPasswordHash())) {
        throw new IllegalArgumentException("La nueva contraseña debe ser diferente a la actual.");
    }

        try {
            Claims claims = jwtUtil.validarYObtenerClaims(dto.getToken(), usuario.getPasswordHash());
            if (!"PASSWORD_RESET".equals(claims.get("purpose"))) {
                throw new IllegalArgumentException("Propósito del token inválido");
            }
        } catch (JwtException e) {
            throw new IllegalArgumentException("El enlace de recuperación es inválido o ha expirado");
        }

        String nuevaPasswordHash = passwordEncoder.encode(dto.getNuevaContrasena());
        usuario.setPasswordHash(nuevaPasswordHash);
        // Invalida las sesiones activas: JwtConfig comprueba versionSesion en cada petición
        usuario.setVersionSesion(usuario.getVersionSesion() + 1);

        usuarioRepository.save(usuario);
    }

    private String extraerUsuarioIdDeToken(String token) {
        try {
            String[] partes = token.split("\\.");
            if (partes.length < 2) {
                throw new IllegalArgumentException("Formato de token no válido");
            }
            String payloadJson = new String(Base64.getUrlDecoder().decode(partes[1]), StandardCharsets.UTF_8);
            int subIndex = payloadJson.indexOf("\"sub\":\"");
            if (subIndex == -1) {
                throw new IllegalArgumentException("El token no contiene identificador de usuario");
            }
            int inicio = subIndex + 7;
            int fin = payloadJson.indexOf("\"", inicio);
            return payloadJson.substring(inicio, fin);
        } catch (Exception e) {
            throw new IllegalArgumentException("Formato de token no válido");
        }
    }
}
