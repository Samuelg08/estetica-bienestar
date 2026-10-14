package com.bienestar.backend.services.impl;
import com.bienestar.backend.dto.DetalleServicioPublicoDTO;
import com.bienestar.backend.dto.ProveedorDisponibleResponseDTO;
import com.bienestar.backend.dto.ServicioExploracionResponseDTO;
import com.bienestar.backend.entities.PerfilProveedor;
import com.bienestar.backend.entities.Proveedor;
import com.bienestar.backend.entities.Servicio;
import com.bienestar.backend.entities.ZonaAtencion;
import com.bienestar.backend.repositories.PerfilProveedorRepository;
import com.bienestar.backend.repositories.ProveedorRepository;
import com.bienestar.backend.repositories.ServicioRepository;
import com.bienestar.backend.repositories.ZonaAtencionRepository;
import com.bienestar.backend.services.IExploracionService;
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
    private final ZonaAtencionRepository zonaAtencionRepository;

    public ExploracionServiceImpl(ServicioRepository servicioRepository, ProveedorRepository proveedorRepository, PerfilProveedorRepository perfilProveedorRepository, ZonaAtencionRepository zonaAtencionRepository) {
        this.servicioRepository = servicioRepository;
        this.proveedorRepository = proveedorRepository;
        this.perfilProveedorRepository = perfilProveedorRepository;
        this.zonaAtencionRepository = zonaAtencionRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProveedorDisponibleResponseDTO> listarProveedoresDisponibles() {
        List<Servicio> serviciosActivos = servicioRepository.buscarActivos(null, null);
        Map<String, Long> cantidad = serviciosActivos.stream().collect(Collectors.groupingBy(Servicio::getProveedorId, Collectors.counting()));
        return proveedorRepository.findAllById(cantidad.keySet()).stream()
                .sorted(Comparator.comparing(Proveedor::getNombreCompleto, String.CASE_INSENSITIVE_ORDER))
                .map(p -> new ProveedorDisponibleResponseDTO(p.getUsuarioId(), p.getNombreCompleto(), p.getTituloProfesional(), p.getAniosExperiencia(), cantidad.getOrDefault(p.getUsuarioId(), 0L)))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ServicioExploracionResponseDTO> buscarServicios(String nombre, String categoria) {
        List<Servicio> servicios = servicioRepository.buscarActivos(normalizar(nombre), normalizar(categoria));
        Set<String> proveedorIds = servicios.stream().map(Servicio::getProveedorId).collect(Collectors.toSet());
        Map<String, Proveedor> proveedores = proveedorRepository.findAllById(proveedorIds).stream().collect(Collectors.toMap(Proveedor::getUsuarioId, Function.identity()));
        return servicios.stream().map(s -> {
            Proveedor p = proveedores.get(s.getProveedorId());
            return new ServicioExploracionResponseDTO(s.getId(), s.getNombre(), s.getCategoria(), s.getDescripcion(), s.getDuracionMinutos(), s.getPrecio(), p == null ? "Proveedor" : p.getNombreCompleto(), p == null ? "" : p.getTituloProfesional());
        }).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public DetalleServicioPublicoDTO obtenerDetalleServicio(String servicioId) {
        Servicio servicio = servicioRepository.findById(servicioId)
                .filter(s -> "ACTIVO".equalsIgnoreCase(s.getEstado()))
                .orElseThrow(() -> new IllegalArgumentException("El servicio solicitado no existe o no está activo."));
        Proveedor proveedor = proveedorRepository.findById(servicio.getProveedorId())
                .orElseThrow(() -> new IllegalArgumentException("No se encontró la información del proveedor."));
        
        PerfilProveedor perfil = perfilProveedorRepository.findById(proveedor.getUsuarioId()).orElse(null);
        List<String> zonas = zonaAtencionRepository.findByProveedorIdOrderByZonaAsc(proveedor.getUsuarioId())
                .stream().map(ZonaAtencion::getZona).toList();

        return new DetalleServicioPublicoDTO(servicio.getId(), servicio.getNombre(), servicio.getCategoria(), servicio.getDescripcion(), servicio.getDuracionMinutos(), servicio.getPrecio(), proveedor.getUsuarioId(), proveedor.getNombreCompleto(), proveedor.getTituloProfesional(), proveedor.getAniosExperiencia(), proveedor.getTelefono(), perfil != null ? perfil.getDescripcionProfesional() : null, perfil != null ? perfil.getEspecialidades() : null, zonas);
    }

    private String normalizar(String valor) { return valor == null || valor.isBlank() ? null : valor.trim(); }
}
