package com.bienestar.backend.controllers;

import com.bienestar.backend.dto.DetalleProveedorPublicoDTO;
import com.bienestar.backend.dto.DetalleServicioPublicoDTO;
import com.bienestar.backend.dto.ProveedorDisponibleResponseDTO;
import com.bienestar.backend.dto.ServicioExploracionResponseDTO;
import com.bienestar.backend.services.IExploracionService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class ExploracionController {
    private final IExploracionService exploracionService;

    public ExploracionController(IExploracionService exploracionService) {
        this.exploracionService = exploracionService;
    }

    @GetMapping({"/providers", "/catalog/providers"})
    public ResponseEntity<List<ProveedorDisponibleResponseDTO>> listarProveedores() {
        return ResponseEntity.ok(exploracionService.listarProveedoresDisponibles());
    }

    @GetMapping({"/catalog/providers/{id}", "/providers/{id:^(?!profile$|availability$).+}"})
    public ResponseEntity<DetalleProveedorPublicoDTO> obtenerPerfilProveedor(
            @PathVariable String id,
            @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(exploracionService.obtenerPerfilProveedor(id, jwt != null ? jwt.getSubject() : null));
    }

    @GetMapping({"/services", "/catalog/services"})
    public ResponseEntity<List<ServicioExploracionResponseDTO>> buscarServicios(
            @RequestParam(required = false) String nombre,
            @RequestParam(required = false) String categoria
    ) {
        return ResponseEntity.ok(exploracionService.buscarServicios(nombre, categoria));
    }

    @GetMapping("/catalog/categories")
    public ResponseEntity<List<String>> listarCategorias() {
        return ResponseEntity.ok(exploracionService.listarCategorias());
    }

    @GetMapping("/catalog/services/{id}")
    public ResponseEntity<DetalleServicioPublicoDTO> obtenerDetalleServicio(
            @PathVariable String id,
            @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(exploracionService.obtenerDetalleServicio(id, jwt != null ? jwt.getSubject() : null));
    }
}
