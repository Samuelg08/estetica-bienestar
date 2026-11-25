package com.bienestar.backend.controllers;

import com.bienestar.backend.dto.AceptarSolicitudDTO;
import com.bienestar.backend.dto.CancelarSolicitudDTO;
import com.bienestar.backend.dto.CompletarSolicitudDTO;
import com.bienestar.backend.dto.ContrapropuestaSolicitudDTO;
import com.bienestar.backend.dto.DisponibilidadDTO;
import com.bienestar.backend.dto.FechasDisponiblesContrapropuestaDTO;
import com.bienestar.backend.dto.FiltroSolicitudClienteDTO;
import com.bienestar.backend.dto.PaginaResponseDTO;
import com.bienestar.backend.dto.ProveedorResumenDTO;
import com.bienestar.backend.dto.RechazarContrapropuestaDTO;
import com.bienestar.backend.dto.RechazarSolicitudDTO;
import com.bienestar.backend.dto.SlotHorarioDTO;
import com.bienestar.backend.dto.SolicitudServicioRequestDTO;
import com.bienestar.backend.dto.SolicitudServicioResponseDTO;
import com.bienestar.backend.services.ISolicitudServicioService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/solicitudes")
public class SolicitudServicioController {

    private final ISolicitudServicioService solicitudServicioService;

    public SolicitudServicioController(ISolicitudServicioService solicitudServicioService) {
        this.solicitudServicioService = solicitudServicioService;
    }

    @PostMapping
    public ResponseEntity<SolicitudServicioResponseDTO> crearSolicitud(
            @Valid @RequestBody SolicitudServicioRequestDTO request,
            @AuthenticationPrincipal Jwt jwt
    ) {
        SolicitudServicioResponseDTO creada = solicitudServicioService.crearSolicitud(request, jwt.getSubject());
        return ResponseEntity.status(HttpStatus.CREATED).body(creada);
    }

    @GetMapping
    public ResponseEntity<PaginaResponseDTO<SolicitudServicioResponseDTO>> consultarSolicitudes(
            @Valid @ModelAttribute FiltroSolicitudClienteDTO filtro,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return ResponseEntity.ok(solicitudServicioService.consultarSolicitudesCliente(jwt.getSubject(), filtro));
    }

    @GetMapping("/slots-disponibles")
    public ResponseEntity<List<SlotHorarioDTO>> consultarSlotsDisponibles(
            @RequestParam String proveedorId,
            @RequestParam String servicioId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha
    ) {
        List<SlotHorarioDTO> slots = solicitudServicioService.consultarSlotsDisponibles(proveedorId, servicioId, fecha);
        return ResponseEntity.ok(slots);
    }

    @GetMapping("/{id}/slots-contrapropuesta")
    public ResponseEntity<List<SlotHorarioDTO>> consultarSlotsContrapropuesta(
            @PathVariable String id,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return ResponseEntity.ok(solicitudServicioService.consultarSlotsContrapropuesta(id, jwt.getSubject(), fecha));
    }

    @GetMapping("/{id}/fechas-disponibles-contrapropuesta")
    public ResponseEntity<FechasDisponiblesContrapropuestaDTO> consultarFechasDisponiblesContrapropuesta(
            @PathVariable String id,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return ResponseEntity.ok(new FechasDisponiblesContrapropuestaDTO(
                solicitudServicioService.consultarFechasDisponiblesContrapropuesta(id, jwt.getSubject(), desde, hasta)
        ));
    }

    @GetMapping("/{id}")
    public ResponseEntity<SolicitudServicioResponseDTO> consultarDetalle(
            @PathVariable String id,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return ResponseEntity.ok(solicitudServicioService.consultarDetalleSolicitud(id, jwt.getSubject()));
    }

    @GetMapping("/proveedores")
    public ResponseEntity<List<ProveedorResumenDTO>> listarProveedores() {
        List<ProveedorResumenDTO> proveedores = solicitudServicioService.listarProveedoresDisponibles();
        return ResponseEntity.ok(proveedores);
    }

    @GetMapping("/proveedores/{proveedorId}/disponibilidad")
    public ResponseEntity<List<DisponibilidadDTO>> consultarDisponibilidad(
            @PathVariable String proveedorId
    ) {
        List<DisponibilidadDTO> disponibilidad = solicitudServicioService.consultarDisponibilidadProveedor(proveedorId);
        return ResponseEntity.ok(disponibilidad);
    }

    @PostMapping("/disponibilidad")
    public ResponseEntity<DisponibilidadDTO> registrarDisponibilidad(
            @Valid @RequestBody DisponibilidadDTO dto,
            @AuthenticationPrincipal Jwt jwt
    ) {
        DisponibilidadDTO creada = solicitudServicioService.registrarDisponibilidad(dto, jwt.getSubject());
        return ResponseEntity.status(HttpStatus.CREATED).body(creada);
    }

    @PatchMapping("/{id}/aceptar")
    public ResponseEntity<SolicitudServicioResponseDTO> aceptarSolicitud(
            @PathVariable String id,
            @RequestBody(required = false) @Valid AceptarSolicitudDTO request,
            @AuthenticationPrincipal Jwt jwt
    ) {
        SolicitudServicioResponseDTO respuesta = solicitudServicioService.aceptarSolicitud(id, jwt.getSubject(), request);
        return ResponseEntity.ok(respuesta);
    }

    @PatchMapping("/{id}/rechazar")
    public ResponseEntity<SolicitudServicioResponseDTO> rechazarSolicitud(
            @PathVariable String id,
            @Valid @RequestBody RechazarSolicitudDTO request,
            @AuthenticationPrincipal Jwt jwt
    ) {
        SolicitudServicioResponseDTO respuesta = solicitudServicioService.rechazarSolicitud(id, jwt.getSubject(), request);
        return ResponseEntity.ok(respuesta);
    }

    @PatchMapping("/{id}/contrapropuesta")
    public ResponseEntity<SolicitudServicioResponseDTO> proponerContrapropuesta(
            @PathVariable String id,
            @Valid @RequestBody ContrapropuestaSolicitudDTO request,
            @AuthenticationPrincipal Jwt jwt
    ) {
        SolicitudServicioResponseDTO respuesta = solicitudServicioService.proponerContrapropuesta(id, jwt.getSubject(), request);
        return ResponseEntity.ok(respuesta);
    }

    @PatchMapping("/{id}/contrapropuesta/aceptar")
    public ResponseEntity<SolicitudServicioResponseDTO> aceptarContrapropuesta(
            @PathVariable String id,
            @AuthenticationPrincipal Jwt jwt
    ) {
        SolicitudServicioResponseDTO respuesta = solicitudServicioService.aceptarContrapropuesta(id, jwt.getSubject());
        return ResponseEntity.ok(respuesta);
    }

    @PatchMapping("/{id}/contrapropuesta/rechazar")
    public ResponseEntity<SolicitudServicioResponseDTO> rechazarContrapropuesta(
            @PathVariable String id,
            @RequestBody(required = false) @Valid RechazarContrapropuestaDTO request,
            @AuthenticationPrincipal Jwt jwt
    ) {
        SolicitudServicioResponseDTO respuesta = solicitudServicioService.rechazarContrapropuesta(id, jwt.getSubject(), request);
        return ResponseEntity.ok(respuesta);
    }

    @PatchMapping("/{id}/cancelar")
    public ResponseEntity<SolicitudServicioResponseDTO> cancelarSolicitud(
            @PathVariable String id,
            @RequestBody(required = false) @Valid CancelarSolicitudDTO request,
            @AuthenticationPrincipal Jwt jwt
    ) {
        SolicitudServicioResponseDTO respuesta = solicitudServicioService.cancelarSolicitud(id, jwt.getSubject(), request);
        return ResponseEntity.ok(respuesta);
    }

    @PatchMapping("/{id}/completar")
    public ResponseEntity<SolicitudServicioResponseDTO> completarSolicitud(
            @PathVariable String id,
            @RequestBody(required = false) @Valid CompletarSolicitudDTO request,
            @AuthenticationPrincipal Jwt jwt
    ) {
        SolicitudServicioResponseDTO respuesta = solicitudServicioService.completarSolicitud(id, jwt.getSubject(), request);
        return ResponseEntity.ok(respuesta);
    }
}
