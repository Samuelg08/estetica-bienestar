package com.bienestar.backend.services.impl;

import com.bienestar.backend.dto.CambioEstadoServicioRequestDTO;
import com.bienestar.backend.dto.ServicioRequestDTO;
import com.bienestar.backend.dto.ServicioResponseDTO;
import com.bienestar.backend.entities.Proveedor;
import com.bienestar.backend.exceptions.ConflictoNegocioException;
import com.bienestar.backend.exceptions.ValidacionNegocioException;
import com.bienestar.backend.repositories.DisponibilidadRepository;
import com.bienestar.backend.repositories.PerfilProveedorRepository;
import com.bienestar.backend.entities.Servicio;
import com.bienestar.backend.exceptions.ServicioAjenoException;
import com.bienestar.backend.repositories.ProveedorRepository;
import com.bienestar.backend.repositories.ServicioRepository;
import com.bienestar.backend.services.IServicioService;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@Validated
public class ServicioServiceImpl implements IServicioService {

    private static final String ESTADO_ACTIVO = "ACTIVO";

    private final ServicioRepository servicioRepository;
    private final ProveedorRepository proveedorRepository;
    private final PerfilProveedorRepository perfilProveedorRepository;
    private final DisponibilidadRepository disponibilidadRepository;

    public ServicioServiceImpl(
            ServicioRepository servicioRepository,
            ProveedorRepository proveedorRepository,
            PerfilProveedorRepository perfilProveedorRepository,
            DisponibilidadRepository disponibilidadRepository
    ) {
        this.servicioRepository = servicioRepository;
        this.proveedorRepository = proveedorRepository;
        this.perfilProveedorRepository = perfilProveedorRepository;
        this.disponibilidadRepository = disponibilidadRepository;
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
        validarContenidoPermitido(dto.getNombre(), dto.getDescripcion());
        validarNombreUnico(proveedorId, dto.getNombre(), null);
        if (ESTADO_ACTIVO.equals(dto.getEstado())) {
            validarPerfilCompleto(proveedorId);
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
        validarContenidoPermitido(dto.getNombre(), dto.getDescripcion());
        validarNombreUnico(proveedorId, dto.getNombre(), servicioId);
        if (ESTADO_ACTIVO.equals(dto.getEstado())) {
            validarPerfilCompleto(proveedorId);
        }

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
        if (ESTADO_ACTIVO.equals(dto.getEstado())) {
            validarPerfilCompleto(proveedorId);
        }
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

    private void validarContenidoPermitido(String nombre, String descripcion) {
        Map<String, String> errores = new LinkedHashMap<>();
        ReglasCatalogo.terminoProhibido(nombre).ifPresent(termino ->
                errores.put("nombre", "El nombre incluye \"" + termino + "\". " + ReglasCatalogo.MENSAJE_TERMINO_PROHIBIDO));
        ReglasCatalogo.terminoProhibido(descripcion).ifPresent(termino ->
                errores.put("descripcion", "La descripción incluye \"" + termino + "\". " + ReglasCatalogo.MENSAJE_TERMINO_PROHIBIDO));
        if (!errores.isEmpty()) {
            throw new ValidacionNegocioException(ReglasCatalogo.MENSAJE_TERMINO_PROHIBIDO, errores);
        }
    }

    private void validarNombreUnico(String proveedorId, String nombre, String servicioExcluidoId) {
        String clave = ReglasCatalogo.clave(nombre);
        boolean repetido = servicioRepository.findByProveedorId(proveedorId).stream()
                .filter(existente -> !existente.getId().equals(servicioExcluidoId))
                .anyMatch(existente -> ReglasCatalogo.clave(existente.getNombre()).equals(clave));
        if (repetido) {
            String mensaje = "Ya tienes un servicio llamado \"" + ReglasCatalogo.normalizarEspacios(nombre) + "\" en tu catálogo";
            throw new ConflictoNegocioException(mensaje, Map.of("nombre", mensaje));
        }
    }

    private void validarPerfilCompleto(String proveedorId) {
        List<String> faltantes = new ArrayList<>();
        Proveedor proveedor = proveedorRepository.findById(proveedorId)
                .orElseThrow(() -> new EntityNotFoundException("El proveedor con id " + proveedorId + " no existe"));
        if (proveedor.getTituloProfesional() == null || proveedor.getTituloProfesional().isBlank()) {
            faltantes.add("título profesional");
        }
        boolean tieneZonas = perfilProveedorRepository.findById(proveedorId)
                .map(perfil -> perfil.getZonasAtencion() != null && !perfil.getZonasAtencion().isEmpty())
                .orElse(false);
        if (!tieneZonas) {
            faltantes.add("zonas de atención");
        }
        if (disponibilidadRepository.findByProveedorIdAndTipo(proveedorId, "D").isEmpty()) {
            faltantes.add("al menos un horario de disponibilidad");
        }
        if (!faltantes.isEmpty()) {
            String mensaje = "Para publicar un servicio activo completa primero: " + String.join(", ", faltantes)
                    + ". Puedes guardarlo como INACTIVO mientras tanto.";
            throw new ValidacionNegocioException(mensaje, Map.of("estado", mensaje));
        }
    }

    private String normalizarEstado(String estado) {
        if ("A".equalsIgnoreCase(estado)) {
            return ESTADO_ACTIVO;
        }
        if ("I".equalsIgnoreCase(estado)) {
            return "INACTIVO";
        }
        return estado;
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
                .estado(normalizarEstado(servicio.getEstado()))
                .proveedorId(servicio.getProveedorId())
                .build();
    }
}
