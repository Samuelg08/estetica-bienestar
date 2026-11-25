package com.bienestar.backend.services;

import com.bienestar.backend.dto.DetalleProveedorPublicoDTO;
import com.bienestar.backend.dto.DetalleServicioPublicoDTO;
import com.bienestar.backend.dto.ProveedorDisponibleResponseDTO;
import com.bienestar.backend.dto.ServicioExploracionResponseDTO;

import java.util.List;

public interface IExploracionService {
    List<ProveedorDisponibleResponseDTO> listarProveedoresDisponibles();
    List<ServicioExploracionResponseDTO> buscarServicios(String nombre, String categoria);
    DetalleProveedorPublicoDTO obtenerPerfilProveedor(String proveedorId, String clienteId);

    default DetalleProveedorPublicoDTO obtenerPerfilProveedor(String proveedorId) {
        return obtenerPerfilProveedor(proveedorId, null);
    }

    List<String> listarCategorias();
    DetalleServicioPublicoDTO obtenerDetalleServicio(String servicioId, String clienteId);

    default DetalleServicioPublicoDTO obtenerDetalleServicio(String servicioId) {
        return obtenerDetalleServicio(servicioId, null);
    }
}
