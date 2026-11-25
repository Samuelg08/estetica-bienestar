package com.bienestar.backend.services.impl;

import com.bienestar.backend.dto.SolicitudProveedorResponseDTO;
import com.bienestar.backend.dto.PaginaResponseDTO;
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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.time.LocalDate;
import java.time.LocalDateTime;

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

    @Override
    @Transactional(readOnly = true)
    public PaginaResponseDTO<SolicitudProveedorResponseDTO> consultarAgenda(String proveedorId, LocalDate desde, LocalDate hasta, int pagina, int tamano) {
        validarProveedor(proveedorId);
        if (pagina < 0 || tamano < 1 || tamano > 100 || (desde != null && hasta != null && desde.isAfter(hasta))) {
            throw new IllegalArgumentException("El rango o la paginación de la agenda no son válidos");
        }
        LocalDateTime inicio = desde == null ? null : desde.atStartOfDay();
        LocalDateTime finExclusivo = hasta == null ? null : hasta.plusDays(1).atStartOfDay();
        Page<SolicitudServicio> reservas = solicitudServicioRepository.buscarAgendaProveedor(
                proveedorId,
                inicio,
                finExclusivo,
                PageRequest.of(pagina, tamano)
        );
        List<SolicitudProveedorResponseDTO> contenido = reservas.getContent().stream()
                .map(this::mapearAgenda)
                .toList();
        return PaginaResponseDTO.<SolicitudProveedorResponseDTO>builder()
                .contenido(contenido)
                .pagina(reservas.getNumber())
                .tamano(reservas.getSize())
                .totalElementos(reservas.getTotalElements())
                .totalPaginas(reservas.getTotalPages())
                .build();
    }

    private Usuario buscarCliente(String clienteId) {
        return clienteId == null ? null : usuarioRepository.findById(clienteId).orElse(null);
    }

    private String nombreCliente(Usuario cliente) {
        if (cliente == null) {
            return null;
        }
        String nombre = ((cliente.getNombre() == null ? "" : cliente.getNombre()) + " "
                + (cliente.getApellido() == null ? "" : cliente.getApellido())).trim();
        return nombre.isEmpty() ? null : nombre;
    }

    private String telefonoCliente(Usuario cliente, String estado) {
        boolean citaConfirmada = "Aceptada".equals(estado) || "Completada".equals(estado);
        return cliente != null && citaConfirmada ? cliente.getTelefono() : null;
    }

    private void validarProveedor(String proveedorId) {
        Usuario usuario = usuarioRepository.findById(proveedorId)
                .orElseThrow(() -> new EntityNotFoundException("El usuario autenticado no existe"));
        if (usuario.getRol() != RolUsuario.PROVEEDOR) {
            throw new AccesoDenegadoException("Solo los proveedores pueden consultar solicitudes recibidas");
        }
    }

    private SolicitudProveedorResponseDTO mapearADTO(SolicitudServicio s) {
        Usuario cliente = buscarCliente(s.getClienteId());
        return SolicitudProveedorResponseDTO.builder()
                .id(s.getId())
                .proveedorId(s.getProveedorId())
                .clienteNombre(nombreCliente(cliente))
                .clienteTelefono(telefonoCliente(cliente, s.getEstado()))
                .servicioId(s.getServicioId())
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
                .fechaCompletada(s.getFechaCompletada())
                .observacionesCierre(s.getObservacionesCierre())
                .fechaCreacion(s.getFechaCreacion())
                .fechaUltimaActualizacion(s.getFechaUltimaActualizacion())
                .build();
    }

    private SolicitudProveedorResponseDTO mapearAgenda(SolicitudServicio s) {
        Usuario cliente = buscarCliente(s.getClienteId());
        return SolicitudProveedorResponseDTO.builder()
                .id(s.getId())
                .proveedorId(s.getProveedorId())
                .clienteNombre(nombreCliente(cliente))
                .clienteTelefono(telefonoCliente(cliente, s.getEstado()))
                .servicioId(s.getServicioId())
                .servicioNombre(s.getServicioNombre())
                .servicioPrecio(s.getServicioPrecio())
                .informacionComplementaria(s.getInformacionComplementaria())
                .observaciones(s.getObservaciones())
                .servicioDuracionMinutos(s.getServicioDuracionMinutos())
                .fechaHoraInicio(s.getFechaHoraInicio())
                .fechaHoraFin(s.getFechaHoraInicio().plusMinutes(s.getServicioDuracionMinutos()))
                .direccionAtencion(s.getDireccionAtencion())
                .barrio(s.getBarrio())
                .estado(s.getEstado())
                .build();
    }
}
