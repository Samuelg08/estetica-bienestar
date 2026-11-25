package com.bienestar.backend.services;

import com.bienestar.backend.dto.AceptarSolicitudDTO;
import com.bienestar.backend.dto.CancelarSolicitudDTO;
import com.bienestar.backend.dto.CompletarSolicitudDTO;
import com.bienestar.backend.dto.ContrapropuestaSolicitudDTO;
import com.bienestar.backend.dto.DisponibilidadDTO;
import com.bienestar.backend.dto.FiltroSolicitudClienteDTO;
import com.bienestar.backend.dto.PaginaResponseDTO;
import com.bienestar.backend.dto.ProveedorResumenDTO;
import com.bienestar.backend.dto.RechazarContrapropuestaDTO;
import com.bienestar.backend.dto.RechazarSolicitudDTO;
import com.bienestar.backend.dto.SlotHorarioDTO;
import com.bienestar.backend.dto.SolicitudServicioRequestDTO;
import com.bienestar.backend.dto.SolicitudServicioResponseDTO;

import java.time.LocalDate;
import java.util.List;

public interface ISolicitudServicioService {
    SolicitudServicioResponseDTO crearSolicitud(SolicitudServicioRequestDTO request, String usuarioAutenticadoId);
    List<ProveedorResumenDTO> listarProveedoresDisponibles();
    List<DisponibilidadDTO> consultarDisponibilidadProveedor(String proveedorId);
    List<SlotHorarioDTO> consultarSlotsDisponibles(String proveedorId, String servicioId, LocalDate fecha);
    List<SlotHorarioDTO> consultarSlotsContrapropuesta(String solicitudId, String proveedorId, LocalDate fecha);
    List<LocalDate> consultarFechasDisponiblesContrapropuesta(String solicitudId, String proveedorId, LocalDate desde, LocalDate hasta);
    PaginaResponseDTO<SolicitudServicioResponseDTO> consultarSolicitudesCliente(String clienteId, FiltroSolicitudClienteDTO filtro);
    SolicitudServicioResponseDTO consultarDetalleSolicitud(String solicitudId, String clienteId);
    DisponibilidadDTO registrarDisponibilidad(DisponibilidadDTO dto, String proveedorId);
    SolicitudServicioResponseDTO aceptarSolicitud(String solicitudId, String usuarioAutenticadoId, AceptarSolicitudDTO request);
    SolicitudServicioResponseDTO rechazarSolicitud(String solicitudId, String usuarioAutenticadoId, RechazarSolicitudDTO request);
    SolicitudServicioResponseDTO proponerContrapropuesta(String solicitudId, String usuarioAutenticadoId, ContrapropuestaSolicitudDTO request);
    SolicitudServicioResponseDTO aceptarContrapropuesta(String solicitudId, String clienteAutenticadoId);
    SolicitudServicioResponseDTO rechazarContrapropuesta(String solicitudId, String clienteAutenticadoId, RechazarContrapropuestaDTO request);
    SolicitudServicioResponseDTO cancelarSolicitud(String solicitudId, String usuarioAutenticadoId, CancelarSolicitudDTO request);
    SolicitudServicioResponseDTO completarSolicitud(String solicitudId, String usuarioAutenticadoId, CompletarSolicitudDTO request);
}
