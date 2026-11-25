package com.bienestar.backend.services.impl;

import com.bienestar.backend.dto.DetalleProveedorPublicoDTO;
import com.bienestar.backend.dto.DetalleServicioPublicoDTO;
import com.bienestar.backend.dto.InsumoResponseDTO;
import com.bienestar.backend.dto.MultimediaResponseDTO;
import com.bienestar.backend.dto.ProveedorDisponibleResponseDTO;
import com.bienestar.backend.dto.ServicioExploracionResponseDTO;
import com.bienestar.backend.dto.CategoriasServicio;
import com.bienestar.backend.exceptions.ValidacionNegocioException;
import com.bienestar.backend.entities.PerfilProveedor;
import com.bienestar.backend.entities.Proveedor;
import com.bienestar.backend.entities.Servicio;
import com.bienestar.backend.entities.ZonaAtencion;
import com.bienestar.backend.repositories.DisponibilidadRepository;
import com.bienestar.backend.repositories.InsumoRepository;
import com.bienestar.backend.repositories.MultimediaRepository;
import com.bienestar.backend.repositories.PerfilProveedorRepository;
import com.bienestar.backend.repositories.ProveedorRepository;
import com.bienestar.backend.repositories.ServicioRepository;
import com.bienestar.backend.repositories.SolicitudServicioRepository;
import com.bienestar.backend.services.IExploracionService;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ExploracionServiceImpl implements IExploracionService {

    private final ServicioRepository servicioRepository;
    private final ProveedorRepository proveedorRepository;
    private final PerfilProveedorRepository perfilProveedorRepository;
    private final MultimediaRepository multimediaRepository;
    private final InsumoRepository insumoRepository;
    private final SolicitudServicioRepository solicitudServicioRepository;
    private final DisponibilidadRepository disponibilidadRepository;

    public ExploracionServiceImpl(
            ServicioRepository servicioRepository,
            ProveedorRepository proveedorRepository,
            PerfilProveedorRepository perfilProveedorRepository,
            MultimediaRepository multimediaRepository,
            InsumoRepository insumoRepository,
            SolicitudServicioRepository solicitudServicioRepository,
            DisponibilidadRepository disponibilidadRepository
    ) {
        this.disponibilidadRepository = disponibilidadRepository;
        this.solicitudServicioRepository = solicitudServicioRepository;
        this.servicioRepository = servicioRepository;
        this.proveedorRepository = proveedorRepository;
        this.perfilProveedorRepository = perfilProveedorRepository;
        this.multimediaRepository = multimediaRepository;
        this.insumoRepository = insumoRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProveedorDisponibleResponseDTO> listarProveedoresDisponibles() {
        List<Servicio> serviciosActivos = servicioRepository.buscarActivos(null, null);
        Map<String, Long> cantidad = serviciosActivos.stream()
                .collect(Collectors.groupingBy(Servicio::getProveedorId, Collectors.counting()));
        Map<String, PerfilProveedor> perfiles = perfilProveedorRepository.findAllById(cantidad.keySet()).stream()
                .collect(Collectors.toMap(PerfilProveedor::getProveedorId, Function.identity()));
        return proveedorRepository.findAllById(cantidad.keySet()).stream()
                .filter(p -> proveedorAtiende(perfiles.get(p.getUsuarioId()), p.getUsuarioId()))
                .sorted(Comparator.comparing(Proveedor::getNombreCompleto, String.CASE_INSENSITIVE_ORDER))
                .map(p -> new ProveedorDisponibleResponseDTO(
                        p.getUsuarioId(),
                        p.getNombreCompleto(),
                        p.getTituloProfesional(),
                        p.getAniosExperiencia(),
                        cantidad.getOrDefault(p.getUsuarioId(), 0L)
                ))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ServicioExploracionResponseDTO> buscarServicios(String nombre, String categoria) {
        String categoriaFiltro = null;
        if (normalizar(categoria) != null) {
            categoriaFiltro = CategoriasServicio.canonica(categoria).orElseThrow(() -> new ValidacionNegocioException(
                    "La categoría no existe",
                    Map.of("categoria", "Usa una de estas categorías: " + String.join(", ", CategoriasServicio.TODAS))));
        }
        List<Servicio> servicios = servicioRepository.buscarActivos(escaparComodines(normalizar(nombre)), categoriaFiltro);
        Set<String> proveedorIds = servicios.stream()
                .map(Servicio::getProveedorId)
                .collect(Collectors.toSet());
        Map<String, Proveedor> proveedores = proveedorRepository.findAllById(proveedorIds).stream()
                .collect(Collectors.toMap(Proveedor::getUsuarioId, Function.identity()));
        Map<String, PerfilProveedor> perfiles = perfilProveedorRepository.findAllById(proveedorIds).stream()
                .collect(Collectors.toMap(PerfilProveedor::getProveedorId, Function.identity()));

        Set<String> proveedoresQueAtienden = proveedorIds.stream()
                .filter(id -> proveedorAtiende(perfiles.get(id), id))
                .collect(Collectors.toSet());

        return servicios.stream().filter(s -> proveedoresQueAtienden.contains(s.getProveedorId())).map(s -> {
            Proveedor p = proveedores.get(s.getProveedorId());
            PerfilProveedor perfil = perfiles.get(s.getProveedorId());
            List<String> zonas = resolverZonasProveedor(perfil, p);
            return new ServicioExploracionResponseDTO(
                    s.getId(),
                    s.getNombre(),
                    s.getCategoria(),
                    s.getDescripcion(),
                    s.getDuracionMinutos(),
                    s.getPrecio(),
                    s.getProveedorId(),
                    p == null ? "Proveedor" : p.getNombreCompleto(),
                    p == null ? "" : p.getTituloProfesional(),
                    p == null ? 0 : p.getAniosExperiencia(),
                    imagenPortada(s.getId()),
                    zonas
            );
        }).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public DetalleProveedorPublicoDTO obtenerPerfilProveedor(String proveedorId, String clienteId) {
        String idLimpio = normalizar(proveedorId);
        if (idLimpio == null) {
            throw new EntityNotFoundException("El proveedor solicitado no fue encontrado.");
        }
        Proveedor proveedor = proveedorRepository.findById(idLimpio)
                .orElseThrow(() -> new EntityNotFoundException("El proveedor solicitado no fue encontrado."));

        PerfilProveedor perfil = perfilProveedorRepository.findById(proveedor.getUsuarioId()).orElse(null);
        List<String> zonas = resolverZonasProveedor(perfil, proveedor);
        String descripcionProf = resolverDescripcionProfesional(perfil);

        List<ServicioExploracionResponseDTO> catalogoDisponible = servicioRepository.findByProveedorId(proveedor.getUsuarioId()).stream()
                .filter(this::esServicioActivo)
                .sorted(Comparator.comparing(Servicio::getNombre, String.CASE_INSENSITIVE_ORDER))
                .map(s -> new ServicioExploracionResponseDTO(
                        s.getId(),
                        s.getNombre(),
                        s.getCategoria(),
                        s.getDescripcion(),
                        s.getDuracionMinutos(),
                        s.getPrecio(),
                        proveedor.getUsuarioId(),
                        proveedor.getNombreCompleto(),
                        proveedor.getTituloProfesional(),
                        proveedor.getAniosExperiencia(),
                        imagenPortada(s.getId()),
                        zonas
                ))
                .toList();

        return new DetalleProveedorPublicoDTO(
                proveedor.getUsuarioId(),
                proveedor.getUsuarioId(),
                proveedor.getNombreCompleto(),
                proveedor.getTituloProfesional(),
                proveedor.getAniosExperiencia(),
                telefonoVisible(clienteId, proveedor),
                descripcionProf,
                perfil != null ? perfil.getEspecialidades() : null,
                zonas,
                catalogoDisponible
        );
    }

    @Override
    @Transactional(readOnly = true)
    public DetalleServicioPublicoDTO obtenerDetalleServicio(String servicioId, String clienteId) {
        String idLimpio = normalizar(servicioId);
        if (idLimpio == null) {
            throw new EntityNotFoundException("El servicio solicitado no fue encontrado.");
        }
        Servicio servicio = servicioRepository.findById(idLimpio)
                .filter(encontrado -> esServicioActivo(encontrado) || clienteTieneSolicitud(clienteId, encontrado.getId()))
                .orElseThrow(() -> new EntityNotFoundException("El servicio solicitado no fue encontrado."));
        Proveedor proveedor = proveedorRepository.findById(servicio.getProveedorId())
                .orElseThrow(() -> new EntityNotFoundException("El proveedor solicitado no fue encontrado."));

        PerfilProveedor perfil = perfilProveedorRepository.findById(proveedor.getUsuarioId()).orElse(null);
        List<String> zonas = resolverZonasProveedor(perfil, proveedor);
        String descripcionProf = resolverDescripcionProfesional(perfil);

        List<MultimediaResponseDTO> multimedia = multimediaRepository.findByServicioIdOrderByOrdenAscNombreAsc(servicio.getId()).stream()
                .map(m -> new MultimediaResponseDTO(m.getId(), m.getNombre(), m.getUrl(), m.getTipo()))
                .toList();

        List<InsumoResponseDTO> insumos = insumoRepository.findByServicioIdOrderByNombreAsc(servicio.getId()).stream()
                .map(i -> new InsumoResponseDTO(i.getId(), i.getNombre()))
                .toList();

        return new DetalleServicioPublicoDTO(
                servicio.getId(),
                servicio.getId(),
                servicio.getNombre(),
                servicio.getCategoria(),
                servicio.getDescripcion(),
                servicio.getDuracionMinutos(),
                servicio.getPrecio(),
                proveedor.getUsuarioId(),
                proveedor.getNombreCompleto(),
                proveedor.getTituloProfesional(),
                proveedor.getAniosExperiencia(),
                telefonoVisible(clienteId, proveedor),
                descripcionProf,
                perfil != null ? perfil.getEspecialidades() : null,
                zonas,
                multimedia,
                insumos
        );
    }

    @Override
    public List<String> listarCategorias() {
        return CategoriasServicio.TODAS;
    }

    private boolean proveedorAtiende(PerfilProveedor perfil, String proveedorId) {
        boolean tieneZonas = perfil != null && perfil.getZonasAtencion() != null && !perfil.getZonasAtencion().isEmpty();
        return tieneZonas && disponibilidadRepository.existsByProveedorIdAndTipo(proveedorId, "D");
    }

    private String escaparComodines(String texto) {
        if (texto == null) {
            return null;
        }
        return texto.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    private String imagenPortada(String servicioId) {
        return multimediaRepository.findByServicioIdOrderByOrdenAscNombreAsc(servicioId).stream()
                .filter(recurso -> "F".equals(recurso.getTipo()))
                .map(recurso -> recurso.getUrl())
                .findFirst()
                .orElse(null);
    }

    private String telefonoVisible(String clienteId, Proveedor proveedor) {
        boolean tieneCitaAceptada = clienteId != null
                && solicitudServicioRepository.existsByClienteIdAndProveedorIdAndEstado(clienteId, proveedor.getUsuarioId(), "Aceptada");
        return tieneCitaAceptada ? proveedor.getTelefono() : null;
    }

    private boolean clienteTieneSolicitud(String clienteId, String servicioId) {
        return clienteId != null && solicitudServicioRepository.existsByClienteIdAndServicioId(clienteId, servicioId);
    }

    private boolean esServicioActivo(Servicio servicio) {
        return "ACTIVO".equalsIgnoreCase(servicio.getEstado()) || "A".equalsIgnoreCase(servicio.getEstado());
    }

    private List<String> resolverZonasProveedor(PerfilProveedor perfil, Proveedor proveedor) {
        if (perfil != null) {
            if (perfil.getZonasAtencion() == null || perfil.getZonasAtencion().isEmpty()) {
                return List.of();
            }
            List<String> ordenPredeterminado = ZonaAtencionSeeder.zonasPredeterminadas();
            Comparator<String> comparadorZonas = Comparator.comparingInt((String nombre) -> {
                int posicion = ordenPredeterminado.indexOf(nombre);
                return posicion < 0 ? Integer.MAX_VALUE : posicion;
            }).thenComparing(String.CASE_INSENSITIVE_ORDER);

            return perfil.getZonasAtencion().stream()
                    .map(ZonaAtencion::getNombre)
                    .filter(nombre -> nombre != null && !nombre.isBlank())
                    .map(String::trim)
                    .sorted(comparadorZonas)
                    .toList();
        }
        return List.of();
    }

    private String resolverDescripcionProfesional(PerfilProveedor perfil) {
        if (perfil != null && perfil.getDescripcionProfesional() != null && !perfil.getDescripcionProfesional().isBlank()) {
            return perfil.getDescripcionProfesional();
        }
        return null;
    }

    private String normalizar(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }
}
