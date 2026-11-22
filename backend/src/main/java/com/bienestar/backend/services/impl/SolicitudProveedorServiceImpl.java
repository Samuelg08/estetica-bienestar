package com.bienestar.backend.services.impl;

import com.bienestar.backend.dto.SolicitudProveedorResponseDTO;
import com.bienestar.backend.entities.RolUsuario;
import com.bienestar.backend.entities.SolicitudServicio;
import com.bienestar.backend.entities.Usuario;
import com.bienestar.backend.exceptions.AccesoDenegadoException;
import com.bienestar.backend.repositories.SolicitudServicioRepository;
import com.bienestar.backend.repositories.UsuarioRepository;
import com.bienestar.backend.services.ISolicitudProveedorService;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SolicitudProveedorServiceImpl implements ISolicitudProveedorService {

    private final SolicitudServicioRepository solicitudServicioRepository;
    private final UsuarioRepository usuarioRepository;

    @Override
    @Transactional(readOnly = true)
    public List<SolicitudProveedorResponseDTO> listarSolicitudesRecibidas(String proveedorId) {
        validarProveedor(proveedorId);
        return solicitudServicioRepository.findByProveedorIdOrderByFechaCreacionDesc(proveedorId).stream()
                .map(this::mapearADTO)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public SolicitudProveedorResponseDTO consultarSolicitudRecibida(String solicitudId, String proveedorId) {
        validarProveedor(proveedorId);
        SolicitudServicio solicitud = solicitudServicioRepository.findById(solicitudId)
                .orElseThrow(() -> new EntityNotFoundException("La solicitud especificada no existe"));
        if (!proveedorId.equals(solicitud.getProveedorId())) {
            throw new AccesoDenegadoException("No tienes permiso para consultar esta solicitud");
        }
        return mapearADTO(solicitud);
    }

    private void validarProveedor(String proveedorId) {
        Usuario usuario = usuarioRepository.findById(proveedorId)
                .orElseThrow(() -> new EntityNotFoundException("El usuario autenticado no existe"));
        if (usuario.getRol() != RolUsuario.PROVEEDOR) {
            throw new AccesoDenegadoException("Solo los proveedores pueden consultar solicitudes recibidas");
        }
    }

    private SolicitudProveedorResponseDTO mapearADTO(SolicitudServicio s) {
        return SolicitudProveedorResponseDTO.builder()
                .id(s.getId())
                .servicioNombre(s.getServicioNombre())
                .servicioPrecio(s.getServicioPrecio())
                .servicioDuracionMinutos(s.getServicioDuracionMinutos())
                .fechaHoraInicio(s.getFechaHoraInicio())
                .fechaHoraFin(s.getFechaHoraFin())
                .fechaContrapropuestaInicio(s.getFechaContrapropuestaInicio())
                .fechaContrapropuestaFin(s.getFechaContrapropuestaFin())
                .notaContrapropuesta(s.getNotaContrapropuesta())
                .direccionAtencion(s.getDireccionAtencion())
                .barrio(s.getBarrio())
                .informacionComplementaria(s.getInformacionComplementaria())
                .observaciones(s.getObservaciones())
                .estado(s.getEstado())
                .motivoCierre(s.getMotivoCierre())
                .motivoCancelacion(s.getMotivoCancelacion())
                .canceladoPor(s.getCanceladoPor())
                .fechaCancelacion(s.getFechaCancelacion())
                .fechaCreacion(s.getFechaCreacion())
                .fechaUltimaActualizacion(s.getFechaUltimaActualizacion())
                .build();
    }
}
