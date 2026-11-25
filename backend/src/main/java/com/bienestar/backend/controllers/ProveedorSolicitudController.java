package com.bienestar.backend.controllers;

import com.bienestar.backend.dto.SolicitudProveedorResponseDTO;
import com.bienestar.backend.exceptions.AccesoDenegadoException;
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

    @GetMapping({"/agenda", "/agenda/{proveedorId}"})
    public ResponseEntity<PaginaResponseDTO<SolicitudProveedorResponseDTO>> consultarAgenda(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable(name = "proveedorId", required = false) String proveedorIdRuta,
            @RequestParam(name = "proveedorId", required = false) String proveedorIdConsulta,
            @RequestParam(required = false) LocalDate desde,
            @RequestParam(required = false) LocalDate hasta,
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "20") int tamano
    ) {
        validarAgendaPropia(jwt.getSubject(), proveedorIdRuta);
        validarAgendaPropia(jwt.getSubject(), proveedorIdConsulta);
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

    private static void validarAgendaPropia(String proveedorAutenticadoId, String proveedorSolicitadoId) {
        if (proveedorSolicitadoId != null && !proveedorSolicitadoId.isBlank() && !proveedorSolicitadoId.equals(proveedorAutenticadoId)) {
            throw new AccesoDenegadoException("No tienes permiso para consultar la agenda de otro proveedor");
        }
    }

}
