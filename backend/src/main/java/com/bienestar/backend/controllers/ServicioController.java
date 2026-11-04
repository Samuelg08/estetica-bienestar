package com.bienestar.backend.controllers;

import com.bienestar.backend.dto.CambioEstadoServicioRequestDTO;
import com.bienestar.backend.dto.ServicioRequestDTO;
import com.bienestar.backend.dto.ServicioResponseDTO;
import com.bienestar.backend.exceptions.ServicioAjenoException;
import com.bienestar.backend.services.IServicioService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/services")
public class ServicioController {

    private final IServicioService servicioService;

    public ServicioController(IServicioService servicioService) {
        this.servicioService = servicioService;
    }

    @PostMapping
    public ResponseEntity<ServicioResponseDTO> crearServicio(
            @Valid @RequestBody ServicioRequestDTO request,
            @RequestParam(required = false, name = "proveedorId") String proveedorIdParam,
            @AuthenticationPrincipal Jwt jwt
    ) {
        validarProveedorObjetivo(request.getProveedorId(), proveedorIdParam, jwt.getSubject());
        ServicioResponseDTO creado = servicioService.registrarServicio(request, jwt.getSubject());
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }

    @GetMapping("/me")
    public ResponseEntity<List<ServicioResponseDTO>> listarMisServicios(
            @RequestParam(required = false, name = "proveedorId") String proveedorIdParam,
            @AuthenticationPrincipal Jwt jwt
    ) {
        validarProveedorObjetivo(null, proveedorIdParam, jwt.getSubject());
        List<ServicioResponseDTO> servicios = servicioService.listarServiciosPorProveedor(jwt.getSubject());
        return ResponseEntity.ok(servicios);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ServicioResponseDTO> consultarServicioPropio(
            @PathVariable String id,
            @RequestParam(required = false, name = "proveedorId") String proveedorIdParam,
            @AuthenticationPrincipal Jwt jwt
    ) {
        validarProveedorObjetivo(null, proveedorIdParam, jwt.getSubject());
        ServicioResponseDTO servicio = servicioService.consultarServicioPropio(id, jwt.getSubject());
        return ResponseEntity.ok(servicio);
    }

    @PutMapping("/{id}")
    public ResponseEntity<ServicioResponseDTO> actualizarServicio(
            @PathVariable String id,
            @Valid @RequestBody ServicioRequestDTO request,
            @RequestParam(required = false, name = "proveedorId") String proveedorIdParam,
            @AuthenticationPrincipal Jwt jwt
    ) {
        validarProveedorObjetivo(request.getProveedorId(), proveedorIdParam, jwt.getSubject());
        ServicioResponseDTO actualizado = servicioService.actualizarServicio(id, request, jwt.getSubject());
        return ResponseEntity.ok(actualizado);
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<ServicioResponseDTO> cambiarEstadoServicioPatch(
            @PathVariable String id,
            @Valid @RequestBody CambioEstadoServicioRequestDTO request,
            @RequestParam(required = false, name = "proveedorId") String proveedorIdParam,
            @AuthenticationPrincipal Jwt jwt
    ) {
        validarProveedorObjetivo(request.getProveedorId(), proveedorIdParam, jwt.getSubject());
        ServicioResponseDTO actualizado = servicioService.cambiarEstadoServicio(id, request, jwt.getSubject());
        return ResponseEntity.ok(actualizado);
    }

    @PutMapping("/{id}/status")
    public ResponseEntity<ServicioResponseDTO> cambiarEstadoServicioPut(
            @PathVariable String id,
            @Valid @RequestBody CambioEstadoServicioRequestDTO request,
            @RequestParam(required = false, name = "proveedorId") String proveedorIdParam,
            @AuthenticationPrincipal Jwt jwt
    ) {
        validarProveedorObjetivo(request.getProveedorId(), proveedorIdParam, jwt.getSubject());
        ServicioResponseDTO actualizado = servicioService.cambiarEstadoServicio(id, request, jwt.getSubject());
        return ResponseEntity.ok(actualizado);
    }

    private void validarProveedorObjetivo(String proveedorIdBody, String proveedorIdParam, String authenticatedId) {
        String proveedorObjetivo = proveedorIdBody != null && !proveedorIdBody.isBlank()
                ? proveedorIdBody.trim()
                : (proveedorIdParam != null && !proveedorIdParam.isBlank() ? proveedorIdParam.trim() : null);

        if (proveedorObjetivo != null && !proveedorObjetivo.equals(authenticatedId)) {
            throw new ServicioAjenoException();
        }
    }
}
