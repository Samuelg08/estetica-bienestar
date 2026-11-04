package com.bienestar.backend.services.impl;

import com.bienestar.backend.dto.CambioEstadoServicioRequestDTO;
import com.bienestar.backend.dto.ServicioRequestDTO;
import com.bienestar.backend.dto.ServicioResponseDTO;
import com.bienestar.backend.entities.Servicio;
import com.bienestar.backend.exceptions.ServicioAjenoException;
import com.bienestar.backend.repositories.ProveedorRepository;
import com.bienestar.backend.repositories.ServicioRepository;
import com.bienestar.backend.services.IServicioService;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
@Validated
public class ServicioServiceImpl implements IServicioService {

    private final ServicioRepository servicioRepository;
    private final ProveedorRepository proveedorRepository;

    public ServicioServiceImpl(ServicioRepository servicioRepository, ProveedorRepository proveedorRepository) {
        this.servicioRepository = servicioRepository;
        this.proveedorRepository = proveedorRepository;
    }

    @Override
    @Transactional
    public ServicioResponseDTO registrarServicio(ServicioRequestDTO dto, String proveedorId) {
        if (dto.getProveedorId() != null && !dto.getProveedorId().isBlank()
                && !dto.getProveedorId().trim().equals(proveedorId)) {
            throw new ServicioAjenoException();
        }

        if (!proveedorRepository.existsById(proveedorId)) {
            throw new EntityNotFoundException("El proveedor con id " + proveedorId + " no existe");
        }

        Servicio servicio = Servicio.builder()
                .id(UUID.randomUUID().toString())
                .nombre(dto.getNombre().trim())
                .categoria(dto.getCategoria())
                .descripcion(limpiarDescripcion(dto.getDescripcion()))
                .duracionMinutos(dto.getDuracionMinutos())
                .precio(dto.getPrecio())
                .estado(dto.getEstado())
                .proveedorId(proveedorId)
                .build();

        Servicio guardado = servicioRepository.save(servicio);
        return mapearRespuesta(guardado);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ServicioResponseDTO> listarServiciosPorProveedor(String proveedorId) {
        if (!proveedorRepository.existsById(proveedorId)) {
            throw new EntityNotFoundException("El proveedor con id " + proveedorId + " no existe");
        }

        return servicioRepository.findByProveedorId(proveedorId).stream()
                .sorted(Comparator.comparing(Servicio::getNombre, String.CASE_INSENSITIVE_ORDER))
                .map(this::mapearRespuesta)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ServicioResponseDTO consultarServicioPropio(String servicioId, String proveedorId) {
        Servicio servicio = obtenerServicioPropio(servicioId, proveedorId);
        return mapearRespuesta(servicio);
    }

    @Override
    @Transactional
    public ServicioResponseDTO actualizarServicio(String servicioId, ServicioRequestDTO dto, String proveedorId) {
        if (dto.getProveedorId() != null && !dto.getProveedorId().isBlank()
                && !dto.getProveedorId().trim().equals(proveedorId)) {
            throw new ServicioAjenoException();
        }

        Servicio servicio = obtenerServicioPropio(servicioId, proveedorId);

        servicio.setNombre(dto.getNombre().trim());
        servicio.setCategoria(dto.getCategoria());
        servicio.setDescripcion(limpiarDescripcion(dto.getDescripcion()));
        servicio.setDuracionMinutos(dto.getDuracionMinutos());
        servicio.setPrecio(dto.getPrecio());
        servicio.setEstado(dto.getEstado());

        Servicio actualizado = servicioRepository.save(servicio);
        return mapearRespuesta(actualizado);
    }

    @Override
    @Transactional
    public ServicioResponseDTO cambiarEstadoServicio(String servicioId, CambioEstadoServicioRequestDTO dto, String proveedorId) {
        if (dto.getProveedorId() != null && !dto.getProveedorId().isBlank()
                && !dto.getProveedorId().trim().equals(proveedorId)) {
            throw new ServicioAjenoException();
        }

        Servicio servicio = obtenerServicioPropio(servicioId, proveedorId);
        servicio.setEstado(dto.getEstado());

        Servicio actualizado = servicioRepository.save(servicio);
        return mapearRespuesta(actualizado);
    }

    private Servicio obtenerServicioPropio(String servicioId, String proveedorId) {
        Servicio servicio = servicioRepository.findById(servicioId)
                .orElseThrow(() -> new EntityNotFoundException("El servicio con id " + servicioId + " no existe"));

        if (!servicio.getProveedorId().equals(proveedorId)) {
            throw new ServicioAjenoException();
        }

        return servicio;
    }

    private String limpiarDescripcion(String descripcion) {
        if (descripcion == null) {
            return null;
        }
        String limpia = descripcion.trim();
        return limpia.isEmpty() ? null : limpia;
    }

    private ServicioResponseDTO mapearRespuesta(Servicio servicio) {
        return ServicioResponseDTO.builder()
                .id(servicio.getId())
                .nombre(servicio.getNombre())
                .categoria(servicio.getCategoria())
                .descripcion(servicio.getDescripcion())
                .duracionMinutos(servicio.getDuracionMinutos())
                .precio(servicio.getPrecio())
                .estado(servicio.getEstado())
                .proveedorId(servicio.getProveedorId())
                .build();
    }
}
