package com.bienestar.backend.services;

import com.bienestar.backend.dto.ServicioRequestDTO;
import com.bienestar.backend.dto.ServicioResponseDTO;
import com.bienestar.backend.entities.Servicio;
import com.bienestar.backend.repositories.ServicioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class ServicioService {

    private final ServicioRepository servicioRepository;

    public ServicioService(ServicioRepository servicioRepository) {
        this.servicioRepository = servicioRepository;
    }

    @Transactional
    public ServicioResponseDTO registrarServicio(ServicioRequestDTO dto, String proveedorId) {
        Servicio servicio = Servicio.builder()
                .id(UUID.randomUUID().toString())
                .nombre(dto.getNombre())
                .categoria(dto.getCategoria())
                .descripcion(dto.getDescripcion())
                .duracionMinutos(dto.getDuracionMinutos())
                .precio(dto.getPrecio())
                .estado("A")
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
