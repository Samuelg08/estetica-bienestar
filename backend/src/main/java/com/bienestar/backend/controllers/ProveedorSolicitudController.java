package com.bienestar.backend.controllers;

import com.bienestar.backend.dto.SolicitudProveedorResponseDTO;
import com.bienestar.backend.services.ISolicitudProveedorService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestParam;
import com.bienestar.backend.dto.PaginaResponseDTO;
import java.time.LocalDate;

import java.util.List;

@RestController
@RequestMapping("/api/proveedor/solicitudes")
@RequiredArgsConstructor
public class ProveedorSolicitudController {

    private final ISolicitudProveedorService solicitudProveedorService;

    @GetMapping("/agenda")
    public ResponseEntity<PaginaResponseDTO<SolicitudProveedorResponseDTO>> consultarAgenda(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) LocalDate desde,
            @RequestParam(required = false) LocalDate hasta,
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "20") int tamano
    ) {
        return ResponseEntity.ok(solicitudProveedorService.consultarAgenda(jwt.getSubject(), desde, hasta, pagina, tamano));
    }

    @GetMapping
    public ResponseEntity<List<SolicitudProveedorResponseDTO>> listarSolicitudesRecibidas(
            @AuthenticationPrincipal Jwt jwt
    ) {
        return ResponseEntity.ok(solicitudProveedorService.listarSolicitudesRecibidas(jwt.getSubject()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<SolicitudProveedorResponseDTO> consultarSolicitudRecibida(
            @PathVariable String id,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return ResponseEntity.ok(solicitudProveedorService.consultarSolicitudRecibida(id, jwt.getSubject()));
    }

}
