package com.bienestar.backend.services;
import com.bienestar.backend.dto.DetalleServicioPublicoDTO;
import com.bienestar.backend.dto.ProveedorDisponibleResponseDTO;
import com.bienestar.backend.dto.ServicioExploracionResponseDTO;
import java.util.List;

public interface IExploracionService {
    List<ProveedorDisponibleResponseDTO> listarProveedoresDisponibles();
    List<ServicioExploracionResponseDTO> buscarServicios(String nombre, String categoria);
    DetalleServicioPublicoDTO obtenerDetalleServicio(String servicioId);
}
