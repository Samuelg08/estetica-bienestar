package com.bienestar.backend.controllers;

import com.bienestar.backend.dto.PerfilProveedorRequestDTO;
import com.bienestar.backend.dto.PerfilProveedorResponseDTO;
import com.bienestar.backend.dto.ZonaAtencionResponseDTO;
import com.bienestar.backend.exceptions.PerfilProveedorAjenoException;
import com.bienestar.backend.services.IPerfilProveedorService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/providers/profile")
public class PerfilProveedorController {

    private final IPerfilProveedorService perfilService;

    public PerfilProveedorController(IPerfilProveedorService perfilService) {
        this.perfilService = perfilService;
    }

    @GetMapping
    public ResponseEntity<PerfilProveedorResponseDTO> consultar(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(perfilService.consultar(jwt.getSubject()));
    }

    @GetMapping("/zones")
    public ResponseEntity<List<ZonaAtencionResponseDTO>> consultarZonas() {
        return ResponseEntity.ok(perfilService.consultarZonasDisponibles());
    }

    @PutMapping
    public ResponseEntity<PerfilProveedorResponseDTO> actualizar(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody PerfilProveedorRequestDTO request) {
        return ResponseEntity.ok(perfilService.actualizar(jwt.getSubject(), request));
    }

    @PutMapping("/{proveedorId}")
    public ResponseEntity<PerfilProveedorResponseDTO> actualizarPorId(
            @PathVariable String proveedorId,
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody PerfilProveedorRequestDTO request) {
        if (!jwt.getSubject().equals(proveedorId)) {
            throw new PerfilProveedorAjenoException();
        }
        return ResponseEntity.ok(perfilService.actualizar(jwt.getSubject(), request));
    }
}
