package com.bienestar.backend.controllers;

import com.bienestar.backend.dto.PerfilProveedorRequestDTO;
import com.bienestar.backend.dto.PerfilProveedorResponseDTO;
import com.bienestar.backend.services.IPerfilProveedorService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/providers/profile")
@CrossOrigin(origins = "${app.cors.allowed-origin:http://localhost:5173}")
public class PerfilProveedorController {

    private final IPerfilProveedorService perfilService;

    public PerfilProveedorController(IPerfilProveedorService perfilService) {
        this.perfilService = perfilService;
    }

    @GetMapping
    public ResponseEntity<PerfilProveedorResponseDTO> consultar(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(perfilService.consultar(jwt.getSubject()));
    }

    @PutMapping
    public ResponseEntity<PerfilProveedorResponseDTO> actualizar(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody PerfilProveedorRequestDTO request) {
        return ResponseEntity.ok(perfilService.actualizar(jwt.getSubject(), request));
    }
}
