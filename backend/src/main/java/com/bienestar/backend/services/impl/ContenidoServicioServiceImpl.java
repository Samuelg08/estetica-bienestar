package com.bienestar.backend.services.impl;

import com.bienestar.backend.dto.InsumoRequestDTO;
import com.bienestar.backend.dto.InsumoResponseDTO;
import com.bienestar.backend.dto.MultimediaRequestDTO;
import com.bienestar.backend.dto.MultimediaResponseDTO;
import com.bienestar.backend.entities.Insumo;
import com.bienestar.backend.entities.Multimedia;
import com.bienestar.backend.entities.Servicio;
import com.bienestar.backend.exceptions.ServicioAjenoException;
import com.bienestar.backend.repositories.InsumoRepository;
import com.bienestar.backend.repositories.MultimediaRepository;
import com.bienestar.backend.repositories.ServicioRepository;
import com.bienestar.backend.services.IContenidoServicioService;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.net.URI;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
@Validated
public class ContenidoServicioServiceImpl implements IContenidoServicioService {

    private final ServicioRepository servicioRepository;
    private final InsumoRepository insumoRepository;
    private final MultimediaRepository multimediaRepository;

    public ContenidoServicioServiceImpl(
            ServicioRepository servicioRepository,
            InsumoRepository insumoRepository,
            MultimediaRepository multimediaRepository
    ) {
        this.servicioRepository = servicioRepository;
        this.insumoRepository = insumoRepository;
        this.multimediaRepository = multimediaRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<InsumoResponseDTO> listarInsumos(String servicioId, String proveedorId) {
        verificarPropiedadServicio(servicioId, proveedorId);
        return insumoRepository.findByServicioIdOrderByNombreAsc(servicioId).stream()
                .map(this::mapearInsumo)
                .toList();
    }

    @Override
    @Transactional
    public InsumoResponseDTO agregarInsumo(
            String servicioId,
            InsumoRequestDTO request,
            String proveedorId
    ) {
        verificarPropiedadServicio(servicioId, proveedorId);
        String nombre = request.nombre().trim();
        if (insumoRepository.existsByServicioIdAndNombreIgnoreCase(servicioId, nombre)) {
            throw new IllegalArgumentException("Ya existe un insumo con ese nombre en este servicio");
        }
        Insumo insumo = Insumo.builder()
                .id(UUID.randomUUID().toString())
                .nombre(nombre)
                .servicioId(servicioId)
                .build();
        return mapearInsumo(insumoRepository.save(insumo));
    }

    @Override
    @Transactional
    public void eliminarInsumo(String servicioId, String insumoId, String proveedorId) {
        verificarPropiedadServicio(servicioId, proveedorId);
        Insumo insumo = insumoRepository.findByIdAndServicioId(insumoId, servicioId)
                .orElseThrow(() -> new EntityNotFoundException("El insumo no existe en este servicio"));
        insumoRepository.delete(insumo);
    }

    @Override
    @Transactional(readOnly = true)
    public List<MultimediaResponseDTO> listarMultimedia(String servicioId, String proveedorId) {
        verificarPropiedadServicio(servicioId, proveedorId);
        return multimediaRepository.findByServicioIdOrderByNombreAsc(servicioId).stream()
                .map(this::mapearMultimedia)
                .toList();
    }

    @Override
    @Transactional
    public MultimediaResponseDTO agregarMultimedia(
            String servicioId,
            MultimediaRequestDTO request,
            String proveedorId
    ) {
        verificarPropiedadServicio(servicioId, proveedorId);
        String url = request.url().trim();
        validarUrl(url);
        if (url.length() > 500) {
            throw new IllegalArgumentException("La URL no puede exceder 500 caracteres");
        }
        validarExtension(url, request.tipo());
        if (multimediaRepository.existsByServicioIdAndUrl(servicioId, url)) {
            throw new IllegalArgumentException("Esta URL multimedia ya está registrada en el servicio");
        }

        Multimedia multimedia = Multimedia.builder()
                .id(UUID.randomUUID().toString())
                .nombre(request.nombre().trim())
                .url(url)
                .tipo(request.tipo())
                .servicioId(servicioId)
                .build();
        return mapearMultimedia(multimediaRepository.save(multimedia));
    }

    @Override
    @Transactional
    public void eliminarMultimedia(
            String servicioId,
            String multimediaId,
            String proveedorId
    ) {
        verificarPropiedadServicio(servicioId, proveedorId);
        Multimedia multimedia = multimediaRepository.findByIdAndServicioId(multimediaId, servicioId)
                .orElseThrow(() -> new EntityNotFoundException("El recurso multimedia no existe en este servicio"));
        multimediaRepository.delete(multimedia);
    }

    private void verificarPropiedadServicio(String servicioId, String proveedorId) {
        Servicio servicio = servicioRepository.findById(servicioId)
                .orElseThrow(() -> new EntityNotFoundException("El servicio solicitado no existe"));
        if (!Objects.equals(servicio.getProveedorId(), proveedorId)) {
            throw new ServicioAjenoException();
        }
    }

    private void validarUrl(String valor) {
        URI uri;
        try {
            uri = URI.create(valor);
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("La URL debe ser válida y usar HTTP o HTTPS", exception);
        }

        String esquema = uri.getScheme();
        if (!uri.isAbsolute() || uri.getHost() == null || esquema == null
                || !(esquema.equalsIgnoreCase("http") || esquema.equalsIgnoreCase("https"))) {
            throw new IllegalArgumentException("La URL debe ser absoluta y usar HTTP o HTTPS");
        }
    }

    private void validarExtension(String valor, String tipo) {
        String ruta = URI.create(valor).getPath().toLowerCase(java.util.Locale.ROOT);
        boolean imagen = ruta.matches(".*\\.(?:jpg|jpeg|png|webp)$");
        boolean video = ruta.matches(".*\\.(?:mp4|webm)$");
        if (!("F".equals(tipo) && imagen) && !("V".equals(tipo) && video)) {
            throw new IllegalArgumentException("La extensión de la URL no corresponde al tipo de multimedia seleccionado");
        }
    }

    private InsumoResponseDTO mapearInsumo(Insumo insumo) {
        return new InsumoResponseDTO(insumo.getId(), insumo.getNombre());
    }

    private MultimediaResponseDTO mapearMultimedia(Multimedia multimedia) {
        return new MultimediaResponseDTO(
                multimedia.getId(), multimedia.getNombre(), multimedia.getUrl(), multimedia.getTipo()
        );
    }
}
