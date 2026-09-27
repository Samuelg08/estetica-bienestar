package com.bienestar.backend.controllers;

import com.bienestar.backend.dto.AuthResponseDTO;
import com.bienestar.backend.dto.LoginRequestDTO;
import com.bienestar.backend.dto.UsuarioAutenticadoResponseDTO;
import com.bienestar.backend.services.IAuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = "${app.cors.allowed-origin:http://localhost:5173}")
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

    @PostMapping("/logout")
    public ResponseEntity<Map<String, String>> cerrarSesion(@AuthenticationPrincipal Jwt jwt) {
        authService.cerrarSesion(jwt.getSubject());
        return ResponseEntity.status(HttpStatus.OK)
                .body(Map.of("message", "La sesión se cerró correctamente"));
    }
}
