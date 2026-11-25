package com.bienestar.backend.services.impl;

import com.bienestar.backend.dto.InsumoRequestDTO;
import com.bienestar.backend.dto.InsumoResponseDTO;
import com.bienestar.backend.dto.MultimediaRequestDTO;
import com.bienestar.backend.dto.MultimediaResponseDTO;
import com.bienestar.backend.dto.ReordenarMultimediaRequestDTO;
import com.bienestar.backend.entities.Insumo;
import com.bienestar.backend.entities.Multimedia;
import com.bienestar.backend.entities.Servicio;
import com.bienestar.backend.exceptions.ConflictoNegocioException;
import com.bienestar.backend.exceptions.ServicioAjenoException;
import com.bienestar.backend.exceptions.ValidacionNegocioException;
import com.bienestar.backend.repositories.InsumoRepository;
import com.bienestar.backend.repositories.MultimediaRepository;
import com.bienestar.backend.repositories.ServicioRepository;
import com.bienestar.backend.services.IContenidoServicioService;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.net.URI;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Service
@Validated
public class ContenidoServicioServiceImpl implements IContenidoServicioService {

    static final int MAX_INSUMOS_POR_SERVICIO = 30;
    static final int MAX_MULTIMEDIA_POR_SERVICIO = 10;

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
    public InsumoResponseDTO agregarInsumo(String servicioId, InsumoRequestDTO request, String proveedorId) {
        verificarPropiedadServicio(servicioId, proveedorId);
        String nombre = ReglasCatalogo.normalizarEspacios(request.nombre());
        List<Insumo> existentes = insumoRepository.findByServicioIdOrderByNombreAsc(servicioId);
        if (existentes.size() >= MAX_INSUMOS_POR_SERVICIO) {
            throw new ValidacionNegocioException(
                    "Un servicio puede tener máximo " + MAX_INSUMOS_POR_SERVICIO + " insumos",
                    Map.of("nombre", "Llegaste al máximo de " + MAX_INSUMOS_POR_SERVICIO + " insumos para este servicio"));
        }
        validarInsumo(nombre, existentes, null);
        Insumo insumo = Insumo.builder()
                .id(UUID.randomUUID().toString())
                .nombre(nombre)
                .servicioId(servicioId)
                .build();
        return mapearInsumo(insumoRepository.save(insumo));
    }

    @Override
    @Transactional
    public InsumoResponseDTO actualizarInsumo(String servicioId, String insumoId, InsumoRequestDTO request, String proveedorId) {
        verificarPropiedadServicio(servicioId, proveedorId);
        Insumo insumo = insumoRepository.findByIdAndServicioId(insumoId, servicioId)
                .orElseThrow(() -> new EntityNotFoundException("El insumo no existe en este servicio"));
        String nombre = ReglasCatalogo.normalizarEspacios(request.nombre());
        validarInsumo(nombre, insumoRepository.findByServicioIdOrderByNombreAsc(servicioId), insumoId);
        insumo.setNombre(nombre);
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
        return multimediaRepository.findByServicioIdOrderByOrdenAscNombreAsc(servicioId).stream()
                .map(this::mapearMultimedia)
                .toList();
    }

    @Override
    @Transactional
    public MultimediaResponseDTO agregarMultimedia(String servicioId, MultimediaRequestDTO request, String proveedorId) {
        verificarPropiedadServicio(servicioId, proveedorId);
        List<Multimedia> existentes = multimediaRepository.findByServicioIdOrderByOrdenAscNombreAsc(servicioId);
        if (existentes.size() >= MAX_MULTIMEDIA_POR_SERVICIO) {
            throw new ValidacionNegocioException(
                    "Un servicio puede tener máximo " + MAX_MULTIMEDIA_POR_SERVICIO + " fotos o videos",
                    Map.of("url", "Llegaste al máximo de " + MAX_MULTIMEDIA_POR_SERVICIO + " recursos para este servicio"));
        }
        String url = normalizarUrl(request.url());
        validarMultimedia(request.nombre(), url, request.tipo(), existentes, null);
        int siguienteOrden = existentes.stream()
                .map(Multimedia::getOrden)
                .filter(Objects::nonNull)
                .max(Integer::compareTo)
                .orElse(-1) + 1;
        Multimedia multimedia = Multimedia.builder()
                .id(UUID.randomUUID().toString())
                .nombre(ReglasCatalogo.normalizarEspacios(request.nombre()))
                .url(url)
                .tipo(request.tipo())
                .servicioId(servicioId)
                .orden(siguienteOrden)
                .build();
        return mapearMultimedia(multimediaRepository.save(multimedia));
    }

    @Override
    @Transactional
    public MultimediaResponseDTO actualizarMultimedia(
            String servicioId,
            String multimediaId,
            MultimediaRequestDTO request,
            String proveedorId
    ) {
        verificarPropiedadServicio(servicioId, proveedorId);
        Multimedia multimedia = multimediaRepository.findByIdAndServicioId(multimediaId, servicioId)
                .orElseThrow(() -> new EntityNotFoundException("El recurso multimedia no existe en este servicio"));
        String url = normalizarUrl(request.url());
        validarMultimedia(request.nombre(), url, request.tipo(),
                multimediaRepository.findByServicioIdOrderByOrdenAscNombreAsc(servicioId), multimediaId);
        multimedia.setNombre(ReglasCatalogo.normalizarEspacios(request.nombre()));
        multimedia.setUrl(url);
        multimedia.setTipo(request.tipo());
        return mapearMultimedia(multimediaRepository.save(multimedia));
    }

    @Override
    @Transactional
    public List<MultimediaResponseDTO> reordenarMultimedia(
            String servicioId,
            ReordenarMultimediaRequestDTO request,
            String proveedorId
    ) {
        verificarPropiedadServicio(servicioId, proveedorId);
        List<Multimedia> existentes = multimediaRepository.findByServicioIdOrderByOrdenAscNombreAsc(servicioId);
        List<String> ids = request.ids();
        boolean mismosRecursos = ids.size() == existentes.size()
                && new HashSet<>(ids).size() == ids.size()
                && existentes.stream().allMatch(recurso -> ids.contains(recurso.getId()));
        if (!mismosRecursos) {
            throw new ValidacionNegocioException("El nuevo orden debe incluir cada recurso del servicio una sola vez",
                    Map.of("ids", "El nuevo orden debe incluir cada recurso del servicio una sola vez"));
        }
        existentes.forEach(recurso -> recurso.setOrden(ids.indexOf(recurso.getId())));
        multimediaRepository.saveAll(existentes);
        return existentes.stream()
                .sorted((a, b) -> Integer.compare(a.getOrden(), b.getOrden()))
                .map(this::mapearMultimedia)
                .toList();
    }

    @Override
    @Transactional
    public void eliminarMultimedia(String servicioId, String multimediaId, String proveedorId) {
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

    private void validarInsumo(String nombre, List<Insumo> existentes, String insumoExcluidoId) {
        ReglasCatalogo.terminoProhibido(nombre).ifPresent(termino -> {
            throw new ValidacionNegocioException(ReglasCatalogo.MENSAJE_TERMINO_PROHIBIDO,
                    Map.of("nombre", "El insumo \"" + termino + "\" no está permitido. " + ReglasCatalogo.MENSAJE_TERMINO_PROHIBIDO));
        });
        String clave = ReglasCatalogo.clave(nombre);
        boolean repetido = existentes.stream()
                .filter(existente -> !existente.getId().equals(insumoExcluidoId))
                .anyMatch(existente -> ReglasCatalogo.clave(existente.getNombre()).equals(clave));
        if (repetido) {
            throw new ConflictoNegocioException("Ya existe un insumo con ese nombre en este servicio",
                    Map.of("nombre", "Ya existe un insumo con ese nombre en este servicio"));
        }
    }

    private void validarMultimedia(String nombre, String url, String tipo, List<Multimedia> existentes, String excluidoId) {
        ReglasCatalogo.terminoProhibido(nombre).ifPresent(termino -> {
            throw new ValidacionNegocioException(ReglasCatalogo.MENSAJE_TERMINO_PROHIBIDO,
                    Map.of("nombre", "El nombre incluye \"" + termino + "\". " + ReglasCatalogo.MENSAJE_TERMINO_PROHIBIDO));
        });
        validarExtension(url, tipo);
        String clave = claveUrl(url);
        boolean repetida = existentes.stream()
                .filter(existente -> !existente.getId().equals(excluidoId))
                .anyMatch(existente -> claveUrl(existente.getUrl()).equals(clave));
        if (repetida) {
            throw new ConflictoNegocioException("Esta URL multimedia ya está registrada en el servicio",
                    Map.of("url", "Esta URL ya está registrada en el servicio (se ignoran mayúsculas del dominio y parámetros como ?v=1)"));
        }
    }

    private String normalizarUrl(String valor) {
        String limpia = valor.trim();
        URI uri;
        try {
            uri = URI.create(limpia);
        } catch (IllegalArgumentException exception) {
            throw new ValidacionNegocioException("La URL no es válida", Map.of("url", "La URL no es válida"));
        }
        if (!uri.isAbsolute() || uri.getHost() == null || !"https".equalsIgnoreCase(uri.getScheme())) {
            throw new ValidacionNegocioException("La URL debe ser absoluta y usar https://",
                    Map.of("url", "La URL debe ser absoluta y usar https://"));
        }
        String autoridad = uri.getRawAuthority();
        String resto = limpia.substring(limpia.indexOf(autoridad) + autoridad.length());
        String normalizada = "https://" + autoridad.toLowerCase(Locale.ROOT) + resto;
        if (normalizada.length() > 500) {
            throw new ValidacionNegocioException("La URL no puede exceder 500 caracteres",
                    Map.of("url", "La URL no puede exceder 500 caracteres"));
        }
        return normalizada;
    }

    private String claveUrl(String url) {
        URI uri = URI.create(url);
        String host = uri.getHost() == null ? "" : uri.getHost().toLowerCase(Locale.ROOT);
        String puerto = uri.getPort() > 0 && uri.getPort() != 443 ? ":" + uri.getPort() : "";
        String ruta = uri.getRawPath() == null ? "" : uri.getRawPath().replaceAll("/+$", "");
        return host + puerto + ruta;
    }

    private void validarExtension(String valor, String tipo) {
        String ruta = URI.create(valor).getPath().toLowerCase(Locale.ROOT);
        boolean imagen = ruta.matches(".*\\.(?:jpg|jpeg|png|webp)$");
        boolean video = ruta.matches(".*\\.(?:mp4|webm|ogg|ogv|m4v|mov)$");
        if (!("F".equals(tipo) && imagen) && !("V".equals(tipo) && video)) {
            throw new ValidacionNegocioException("La extensión de la URL no corresponde al tipo de multimedia seleccionado",
                    Map.of("url", "La extensión de la URL no corresponde al tipo seleccionado (foto: jpg, png, webp; video: mp4, webm, ogg, m4v, mov)"));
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
