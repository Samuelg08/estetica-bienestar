package com.bienestar.backend.controllers;

import com.bienestar.backend.dto.ClientProfileRequestDTO;
import com.bienestar.backend.dto.ClientProfileResponseDTO;
import com.bienestar.backend.services.IClientService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/clients")
public class ClientController {

    private final IClientService clientService;

    public ClientController(IClientService clientService) {
        this.clientService = clientService;
    }

    @GetMapping("/profile")
    public ResponseEntity<ClientProfileResponseDTO> consultarPerfil(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(clientService.consultarPerfil(jwt.getSubject()));
    }

    @PutMapping("/profile")
    public ResponseEntity<ClientProfileResponseDTO> actualizarPerfil(
            @Valid @RequestBody ClientProfileRequestDTO request,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return ResponseEntity.ok(clientService.actualizarPerfil(jwt.getSubject(), request));
    }
}
