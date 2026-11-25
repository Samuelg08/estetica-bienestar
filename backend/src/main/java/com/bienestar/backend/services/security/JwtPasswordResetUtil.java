package com.bienestar.backend.services.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Date;

import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import javax.crypto.SecretKey;

@Component
public class JwtPasswordResetUtil {

    @Value("${app.password-reset.secret}")
    private String secretMaster;

    private static final long TIEMPO_EXPIRACION_MS = 5 * 60 * 1000;
    private SecretKey signingKey;

    @PostConstruct
    void validarYPrepararClave() {
        byte[] secretBytes = secretMaster.getBytes(StandardCharsets.UTF_8);
        if (secretBytes.length < 32) {
            throw new IllegalStateException("JWT_PASSWORD_RESET_SECRET debe contener al menos 32 bytes UTF-8");
        }
        signingKey = Keys.hmacShaKeyFor(secretBytes);
    }

    public String generarToken(String usuarioId, String email, String passwordHashActual, String nonce) {
        Date ahora = new Date();
        Date fechaExpiracion = new Date(ahora.getTime() + TIEMPO_EXPIRACION_MS);

        return Jwts.builder()
            .setSubject(usuarioId)
            .claim("email", email)
            .claim("purpose", "PASSWORD_RESET")
            .claim("credentialVersion", calcularHuella(passwordHashActual))
            .claim("nonce", nonce)
            .setIssuedAt(ahora)
            .setExpiration(fechaExpiracion)
            .signWith(signingKey)
            .compact();
    }

    public Claims validarYObtenerClaims(String token) {
        Jws<Claims> tokenValidado = Jwts.parserBuilder()
            .setSigningKey(signingKey)
            .build()
            .parseClaimsJws(token);
        return tokenValidado.getBody();
    }

    public boolean correspondeAHashActual(Claims claims, String passwordHashActual) {
        String versionToken = claims.get("credentialVersion", String.class);
        return versionToken != null && MessageDigest.isEqual(
                versionToken.getBytes(StandardCharsets.US_ASCII),
                calcularHuella(passwordHashActual).getBytes(StandardCharsets.US_ASCII)
        );
    }

    public boolean correspondeANonce(Claims claims, String nonceActual) {
        String nonceToken = claims.get("nonce", String.class);
        return nonceToken != null && nonceActual != null && MessageDigest.isEqual(
                nonceToken.getBytes(StandardCharsets.UTF_8),
                nonceActual.getBytes(StandardCharsets.UTF_8)
        );
    }

    private String calcularHuella(String passwordHash) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(passwordHash.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("No se pudo validar la versión de credenciales", e);
        }
    }
}
