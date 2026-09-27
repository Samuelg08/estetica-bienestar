package com.bienestar.backend.services.impl;

import com.bienestar.backend.dto.ServicioRequestDTO;
import com.bienestar.backend.dto.ServicioResponseDTO;
import com.bienestar.backend.entities.Servicio;
import com.bienestar.backend.repositories.ServicioRepository;
import com.bienestar.backend.services.IServicioService;
import org.springframework.validation.annotation.Validated;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@Validated
public class ServicioServiceImpl implements IServicioService {

    private final ServicioRepository servicioRepository;

    public ServicioServiceImpl(ServicioRepository servicioRepository) {
        this.servicioRepository = servicioRepository;
    }

    @Override
    @Transactional
    public ServicioResponseDTO registrarServicio(ServicioRequestDTO dto, String proveedorId) {
        Servicio servicio = Servicio.builder()
                .id(UUID.randomUUID().toString())
                .nombre(dto.getNombre().trim())
                .categoria(dto.getCategoria())
                .descripcion(dto.getDescripcion() == null ? null : dto.getDescripcion().trim())
                .duracionMinutos(dto.getDuracionMinutos())
                .precio(dto.getPrecio())
                .estado(dto.getEstado())
                .proveedorId(proveedorId)
                .build();

        Servicio guardado = servicioRepository.save(servicio);

        return ServicioResponseDTO.builder()
                .id(guardado.getId())
                .nombre(guardado.getNombre())
                .categoria(guardado.getCategoria())
                .descripcion(guardado.getDescripcion())
                .duracionMinutos(guardado.getDuracionMinutos())
                .precio(guardado.getPrecio())
                .estado(guardado.getEstado())
                .proveedorId(guardado.getProveedorId())
                .build();
    }
}
