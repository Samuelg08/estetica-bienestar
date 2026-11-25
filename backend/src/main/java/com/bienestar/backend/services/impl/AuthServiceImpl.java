package com.bienestar.backend.services.impl;

import com.bienestar.backend.dto.AuthResponseDTO;
import com.bienestar.backend.dto.CambiarContrasenaRequestDTO;
import com.bienestar.backend.dto.LoginRequestDTO;
import com.bienestar.backend.dto.UsuarioAutenticadoResponseDTO;
import com.bienestar.backend.entities.Usuario;
import com.bienestar.backend.exceptions.CambioContrasenaInvalidoException;
import com.bienestar.backend.exceptions.CredencialesInvalidasException;
import com.bienestar.backend.repositories.UsuarioRepository;
import com.bienestar.backend.services.IAuthService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Locale;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Service
public class AuthServiceImpl implements IAuthService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtEncoder jwtEncoder;
    private final long expirationSeconds;

    public AuthServiceImpl(
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder,
            JwtEncoder jwtEncoder,
            @Value("${app.jwt.expiration-seconds}") long expirationSeconds
    ) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtEncoder = jwtEncoder;
        this.expirationSeconds = expirationSeconds;
    }

    @Override
    @Transactional(readOnly = true)
    public AuthResponseDTO iniciarSesion(LoginRequestDTO request) {
        if (request.getContrasena().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new CredencialesInvalidasException();
        }
        String correo = request.getCorreo().trim().toLowerCase(Locale.ROOT);
        Usuario usuario = usuarioRepository.findByCorreo(correo)
                .filter(cuenta -> passwordEncoder.matches(request.getContrasena(), cuenta.getPasswordHash()))
                .orElseThrow(CredencialesInvalidasException::new);
        return emitirToken(usuario);
    }

    @Override
    @Transactional(readOnly = true)
    public UsuarioAutenticadoResponseDTO consultarSesion(String usuarioId) {
        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(CredencialesInvalidasException::new);
        return new UsuarioAutenticadoResponseDTO(usuario.getId(), usuario.getCorreo(), usuario.getNombre(), usuario.getApellido(), usuario.getRol());
    }

    @Override
    @Transactional
    public void cerrarSesion(String usuarioId) {
        if (usuarioRepository.incrementarVersionSesion(usuarioId) != 1) {
            throw new CredencialesInvalidasException();
        }
    }

    @Override
    @Transactional
    public AuthResponseDTO cambiarContrasena(String usuarioId, CambiarContrasenaRequestDTO request) {
        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(CredencialesInvalidasException::new);
        Map<String, String> errores = new LinkedHashMap<>();
        if (!passwordEncoder.matches(request.contrasenaActual(), usuario.getPasswordHash())) {
            errores.put("contrasenaActual", "La contraseña actual no es correcta");
        } else if (passwordEncoder.matches(request.nuevaContrasena(), usuario.getPasswordHash())) {
            errores.put("nuevaContrasena", "La nueva contraseña debe ser diferente a la actual");
        }
        if (request.nuevaContrasena().getBytes(StandardCharsets.UTF_8).length > 72) {
            errores.put("nuevaContrasena", "La contraseña no puede exceder 72 bytes en UTF-8");
        }
        if (!errores.isEmpty()) {
            throw new CambioContrasenaInvalidoException(errores);
        }
        usuario.setPasswordHash(passwordEncoder.encode(request.nuevaContrasena()));
        usuario.setVersionSesion(usuario.getVersionSesion() + 1);
        usuario.setResetNonce(null);
        usuarioRepository.save(usuario);
        return emitirToken(usuario);
    }

    private AuthResponseDTO emitirToken(Usuario usuario) {
        Instant ahora = Instant.now();
        Instant expiracion = ahora.plusSeconds(expirationSeconds);
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .id(UUID.randomUUID().toString())
                .subject(usuario.getId())
                .issuedAt(ahora)
                .expiresAt(expiracion)
                .claim("correo", usuario.getCorreo())
                .claim("rol", usuario.getRol().name())
                .claim("versionSesion", usuario.getVersionSesion())
                .build();
        JwsHeader jwsHeader = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(jwsHeader, claims)).getTokenValue();

        return new AuthResponseDTO(token, "Bearer", expirationSeconds,
                usuario.getId(), usuario.getCorreo(), usuario.getNombre(), usuario.getApellido(), usuario.getRol());
    }
}
