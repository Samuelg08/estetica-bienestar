package com.bienestar.backend.services.impl;

import com.bienestar.backend.dto.PerfilProveedorRequestDTO;
import com.bienestar.backend.dto.PerfilProveedorResponseDTO;
import com.bienestar.backend.entities.PerfilProveedor;
import com.bienestar.backend.entities.ZonaAtencion;
import com.bienestar.backend.repositories.PerfilProveedorRepository;
import com.bienestar.backend.repositories.ProveedorRepository;
import com.bienestar.backend.repositories.ZonaAtencionRepository;
import com.bienestar.backend.services.IPerfilProveedorService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.text.Normalizer;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class PerfilProveedorServiceImpl implements IPerfilProveedorService {

    private final PerfilProveedorRepository perfilRepository;
    private final ZonaAtencionRepository zonaRepository;
    private final ProveedorRepository proveedorRepository;

    public PerfilProveedorServiceImpl(
            PerfilProveedorRepository perfilRepository,
            ZonaAtencionRepository zonaRepository,
            ProveedorRepository proveedorRepository
    ) {
        this.perfilRepository = perfilRepository;
        this.zonaRepository = zonaRepository;
        this.proveedorRepository = proveedorRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public PerfilProveedorResponseDTO consultar(String proveedorId) {
        validarProveedor(proveedorId);
        PerfilProveedor perfil = perfilRepository.findById(proveedorId)
                .orElse(PerfilProveedor.builder().proveedorId(proveedorId).build());
        return respuesta(perfil, zonaRepository.findByProveedorIdOrderByZonaAsc(proveedorId));
    }

    @Override
    @Transactional
    public PerfilProveedorResponseDTO actualizar(String proveedorId, PerfilProveedorRequestDTO request) {
        validarProveedor(proveedorId);
        PerfilProveedor perfil = perfilRepository.findById(proveedorId)
                .orElse(PerfilProveedor.builder().proveedorId(proveedorId).build());
        perfil.setDescripcionProfesional(limpiar(request.getDescripcionProfesional()));
        perfil.setExperienciaAnios(request.getExperienciaAnios());
        perfil.setEspecialidades(limpiar(request.getEspecialidades()));
        perfilRepository.save(perfil);

        zonaRepository.deleteByProveedorId(proveedorId);
        List<ZonaAtencion> zonas = normalizarZonas(request.getZonasAtencion()).stream()
                .map(zona -> ZonaAtencion.builder().id(UUID.randomUUID().toString())
                        .proveedorId(proveedorId).zona(zona).build())
                .toList();
        zonaRepository.saveAll(zonas);
        return respuesta(perfil, zonas);
    }

    private void validarProveedor(String proveedorId) {
        if (!proveedorRepository.existsById(proveedorId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No se encontró el perfil de proveedor");
        }
    }

    private List<String> normalizarZonas(List<String> zonas) {
        if (zonas == null) return List.of();
        Function<String, String> clave = zona -> Normalizer.normalize(zona.trim(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
        LinkedHashMap<String, String> unicas = new LinkedHashMap<>();
        for (String zona : zonas) {
            if (zona == null || zona.isBlank()) continue;
            String valor = zona.trim();
            unicas.putIfAbsent(clave.apply(valor), valor);
        }
        return List.copyOf(unicas.values());
    }

    private String limpiar(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private PerfilProveedorResponseDTO respuesta(PerfilProveedor perfil, List<ZonaAtencion> zonas) {
        return PerfilProveedorResponseDTO.builder()
                .proveedorId(perfil.getProveedorId())
                .descripcionProfesional(perfil.getDescripcionProfesional())
                .experienciaAnios(perfil.getExperienciaAnios())
                .especialidades(perfil.getEspecialidades())
                .zonasAtencion(zonas.stream().map(ZonaAtencion::getZona).collect(Collectors.toList()))
                .build();
    }
}
