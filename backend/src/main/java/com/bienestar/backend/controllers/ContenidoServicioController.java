package com.bienestar.backend.controllers;

import com.bienestar.backend.dto.InsumoRequestDTO;
import com.bienestar.backend.dto.InsumoResponseDTO;
import com.bienestar.backend.dto.MultimediaRequestDTO;
import com.bienestar.backend.dto.MultimediaResponseDTO;
import com.bienestar.backend.dto.ReordenarMultimediaRequestDTO;
import com.bienestar.backend.services.IContenidoServicioService;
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
@RequestMapping("/api/services/{servicioId}")
public class ContenidoServicioController {

    private final IContenidoServicioService contenidoServicioService;

    public ContenidoServicioController(IContenidoServicioService contenidoServicioService) {
        this.contenidoServicioService = contenidoServicioService;
    }

    @GetMapping("/insumos")
    public ResponseEntity<List<InsumoResponseDTO>> listarInsumos(
            @PathVariable String servicioId,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return ResponseEntity.ok(contenidoServicioService.listarInsumos(servicioId, jwt.getSubject()));
    }

    @PostMapping("/insumos")
    public ResponseEntity<InsumoResponseDTO> agregarInsumo(
            @PathVariable String servicioId,
            @Valid @RequestBody InsumoRequestDTO request,
            @AuthenticationPrincipal Jwt jwt
    ) {
        InsumoResponseDTO creado = contenidoServicioService.agregarInsumo(servicioId, request, jwt.getSubject());
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }

    @DeleteMapping("/insumos/{insumoId}")
    public ResponseEntity<Void> eliminarInsumo(
            @PathVariable String servicioId,
            @PathVariable String insumoId,
            @AuthenticationPrincipal Jwt jwt
    ) {
        contenidoServicioService.eliminarInsumo(servicioId, insumoId, jwt.getSubject());
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/insumos/{insumoId}")
    public ResponseEntity<InsumoResponseDTO> actualizarInsumo(
            @PathVariable String servicioId,
            @PathVariable String insumoId,
            @Valid @RequestBody InsumoRequestDTO request,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return ResponseEntity.ok(contenidoServicioService.actualizarInsumo(servicioId, insumoId, request, jwt.getSubject()));
    }

    @PutMapping("/multimedia/orden")
    public ResponseEntity<List<MultimediaResponseDTO>> reordenarMultimedia(
            @PathVariable String servicioId,
            @Valid @RequestBody ReordenarMultimediaRequestDTO request,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return ResponseEntity.ok(contenidoServicioService.reordenarMultimedia(servicioId, request, jwt.getSubject()));
    }

    @PutMapping("/multimedia/{multimediaId}")
    public ResponseEntity<MultimediaResponseDTO> actualizarMultimedia(
            @PathVariable String servicioId,
            @PathVariable String multimediaId,
            @Valid @RequestBody MultimediaRequestDTO request,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return ResponseEntity.ok(contenidoServicioService.actualizarMultimedia(servicioId, multimediaId, request, jwt.getSubject()));
    }

    @GetMapping("/multimedia")
    public ResponseEntity<List<MultimediaResponseDTO>> listarMultimedia(
            @PathVariable String servicioId,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return ResponseEntity.ok(contenidoServicioService.listarMultimedia(servicioId, jwt.getSubject()));
    }

    @PostMapping("/multimedia")
    public ResponseEntity<MultimediaResponseDTO> agregarMultimedia(
            @PathVariable String servicioId,
            @Valid @RequestBody MultimediaRequestDTO request,
            @AuthenticationPrincipal Jwt jwt
    ) {
        MultimediaResponseDTO creado = contenidoServicioService.agregarMultimedia(servicioId, request, jwt.getSubject());
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }

    @DeleteMapping("/multimedia/{multimediaId}")
    public ResponseEntity<Void> eliminarMultimedia(
            @PathVariable String servicioId,
            @PathVariable String multimediaId,
            @AuthenticationPrincipal Jwt jwt
    ) {
        contenidoServicioService.eliminarMultimedia(servicioId, multimediaId, jwt.getSubject());
        return ResponseEntity.noContent().build();
    }
}
