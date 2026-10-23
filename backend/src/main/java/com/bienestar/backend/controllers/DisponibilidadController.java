package com.bienestar.backend.controllers;

import com.bienestar.backend.dto.DisponibilidadRequestDTO;
import com.bienestar.backend.dto.DisponibilidadResponseDTO;
import com.bienestar.backend.services.IDisponibilidadService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/providers/availability")
public class DisponibilidadController {

    private final IDisponibilidadService disponibilidadService;

    public DisponibilidadController(IDisponibilidadService disponibilidadService) {
        this.disponibilidadService = disponibilidadService;
    }

    @GetMapping
    public ResponseEntity<List<DisponibilidadResponseDTO>> consultar(
            @AuthenticationPrincipal Jwt jwt
    ) {
        return ResponseEntity.ok(disponibilidadService.consultar(jwt.getSubject()));
    }

    @PostMapping
    public ResponseEntity<DisponibilidadResponseDTO> crear(
            @Valid @RequestBody DisponibilidadRequestDTO request,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(disponibilidadService.crear(jwt.getSubject(), request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<DisponibilidadResponseDTO> actualizar(
            @PathVariable String id,
            @Valid @RequestBody DisponibilidadRequestDTO request,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return ResponseEntity.ok(disponibilidadService.actualizar(jwt.getSubject(), id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(
            @PathVariable String id,
            @AuthenticationPrincipal Jwt jwt
    ) {
        disponibilidadService.eliminar(jwt.getSubject(), id);
        return ResponseEntity.noContent().build();
    }
}
