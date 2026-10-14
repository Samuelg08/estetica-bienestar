package com.bienestar.backend.services.security;

import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.util.Date;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;

@Component
public class JwtPasswordResetUtil {

    @Value("${jwt.secret.master:MiClaveSecretaSuperSeguraBienestarEnCasa2026}")
    private String secretMaster;

    private static final long TIEMPO_EXPIRACION_MS = 5 * 60 * 1000;

    private Key generarClaveDinamica(String passwordHashActual) {
        String claveCombinada = secretMaster + passwordHashActual;
        return Keys.hmacShaKeyFor(claveCombinada.getBytes(StandardCharsets.UTF_8));
    }

    public String generarToken(String usuarioId, String email, String passwordHashActual) {
        Date ahora = new Date();
        Date fechaExpiracion = new Date(ahora.getTime() + TIEMPO_EXPIRACION_MS);

        return Jwts.builder()
            .setSubject(usuarioId)
            .claim("email", email)
            .claim("purpose", "PASSWORD_RESET")
            .setIssuedAt(ahora)
            .setExpiration(fechaExpiracion)
            .signWith(generarClaveDinamica(passwordHashActual), SignatureAlgorithm.HS256)
            .compact();
    }

    public Claims validarYObtenerClaims(String token, String passwordHashActual) {
        return Jwts.parserBuilder()
            .setSigningKey(generarClaveDinamica(passwordHashActual))
            .build()
            .parseClaimsJws(token)
            .getBody();
    }
}
