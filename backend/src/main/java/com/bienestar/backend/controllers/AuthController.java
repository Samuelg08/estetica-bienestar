package com.bienestar.backend.controllers;

import com.bienestar.backend.dto.AuthResponseDTO;
import com.bienestar.backend.dto.CambiarContrasenaRequestDTO;
import com.bienestar.backend.dto.LoginRequestDTO;
import com.bienestar.backend.dto.MensajeResponseDTO;
import com.bienestar.backend.dto.UsuarioAutenticadoResponseDTO;
import com.bienestar.backend.services.IAuthService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final IAuthService authService;

    public AuthController(IAuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponseDTO> iniciarSesion(@Valid @RequestBody LoginRequestDTO request) {
        return ResponseEntity.ok(authService.iniciarSesion(request));
    }

    @GetMapping("/me")
    public ResponseEntity<UsuarioAutenticadoResponseDTO> consultarSesion(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(authService.consultarSesion(jwt.getSubject()));
    }

    @PatchMapping("/password")
    public ResponseEntity<AuthResponseDTO> cambiarContrasena(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CambiarContrasenaRequestDTO request) {
        return ResponseEntity.ok(authService.cambiarContrasena(jwt.getSubject(), request));
    }

    @PostMapping("/logout")
    public ResponseEntity<MensajeResponseDTO> cerrarSesion(@AuthenticationPrincipal Jwt jwt) {
        authService.cerrarSesion(jwt.getSubject());
        return ResponseEntity.ok(new MensajeResponseDTO("La sesi\u00f3n se cerr\u00f3 correctamente"));
    }
}

