package com.bienestar.backend.services.impl;

import com.bienestar.backend.dto.PerfilProveedorRequestDTO;
import com.bienestar.backend.dto.PerfilProveedorResponseDTO;
import com.bienestar.backend.dto.ZonaAtencionResponseDTO;
import com.bienestar.backend.entities.PerfilProveedor;
import com.bienestar.backend.entities.Proveedor;
import com.bienestar.backend.entities.Usuario;
import com.bienestar.backend.entities.ZonaAtencion;
import com.bienestar.backend.repositories.PerfilProveedorRepository;
import com.bienestar.backend.repositories.ProveedorRepository;
import com.bienestar.backend.repositories.ZonaAtencionRepository;
import com.bienestar.backend.services.IPerfilProveedorService;
import com.bienestar.backend.exceptions.ZonasAtencionInvalidasException;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.Comparator;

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
        Proveedor proveedor = buscarProveedor(proveedorId);
        PerfilProveedor perfil = perfilRepository.findById(proveedorId)
                .orElse(PerfilProveedor.builder().proveedorId(proveedorId).build());
        List<ZonaAtencion> zonas = perfil.getZonasAtencion().stream().toList();
        return respuesta(proveedor, perfil, zonas);
    }

    @Override
    @Transactional
    public PerfilProveedorResponseDTO actualizar(String proveedorId, PerfilProveedorRequestDTO request) {
        Proveedor proveedor = buscarProveedor(proveedorId);
        Usuario usuario = buscarUsuario(proveedor);
        String nombres = request.getNombres().trim();
        String apellidos = request.getApellidos().trim();
        String telefono = request.getTelefono().trim();
        usuario.setNombre(nombres);
        usuario.setApellido(apellidos);
        usuario.setTelefono(telefono);
        proveedor.setNombreCompleto(nombres + " " + apellidos);
        proveedor.setTelefono(telefono);
        proveedor.actualizarDatosProfesionales(request.getTituloProfesional().trim(), request.getAniosExperiencia());

        PerfilProveedor perfil = perfilRepository.findById(proveedorId)
                .orElse(PerfilProveedor.builder().proveedorId(proveedorId).build());
        perfil.setDescripcionProfesional(limpiar(request.getDescripcionProfesional()));
        perfil.setEspecialidades(limpiar(request.getEspecialidades()));

        List<String> ids = request.getZonasAtencionIds();
        Set<String> idsUnicos = new HashSet<>(ids);
        if (idsUnicos.size() != ids.size()) {
            throw new ZonasAtencionInvalidasException("No se permiten zonas duplicadas");
        }
        List<ZonaAtencion> zonas = zonaRepository.findAllById(idsUnicos);
        Set<String> nombresPredeterminados = Set.copyOf(ZonaAtencionSeeder.zonasPredeterminadas());
        Set<String> zonasLegadasActuales = perfil.getZonasAtencion().stream()
                .filter(zona -> !nombresPredeterminados.contains(zona.getNombre()))
                .map(ZonaAtencion::getId)
                .collect(Collectors.toSet());
        if (zonas.size() != idsUnicos.size()
                || zonas.stream().anyMatch(zona -> !nombresPredeterminados.contains(zona.getNombre())
                        && !zonasLegadasActuales.contains(zona.getId()))) {
            throw new ZonasAtencionInvalidasException("Selecciona únicamente zonas del catálogo predeterminado");
        }

        perfil.setZonasAtencion(new HashSet<>(zonas));
        perfilRepository.save(perfil);
        return respuesta(proveedor, perfil, zonas);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ZonaAtencionResponseDTO> consultarZonasDisponibles() {
        Set<String> nombresPredeterminados = Set.copyOf(ZonaAtencionSeeder.zonasPredeterminadas());
        return zonaRepository.findAll().stream()
                .filter(zona -> nombresPredeterminados.contains(zona.getNombre()))
                .sorted(comparadorZonas())
                .map(this::zonaRespuesta)
                .toList();
    }

    private Proveedor buscarProveedor(String proveedorId) {
        return proveedorRepository.findById(proveedorId)
                .orElseThrow(() -> new EntityNotFoundException("No se encontró el perfil del proveedor"));
    }

    private Usuario buscarUsuario(Proveedor proveedor) {
        Usuario usuario = proveedor.getUsuario();
        if (usuario == null) {
            throw new EntityNotFoundException("No se encontró la cuenta del proveedor");
        }
        return usuario;
    }

    private String limpiar(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }

    private PerfilProveedorResponseDTO respuesta(
            Proveedor proveedor,
            PerfilProveedor perfil,
            List<ZonaAtencion> zonas
    ) {
        Usuario usuario = proveedor.getUsuario();
        return PerfilProveedorResponseDTO.builder()
                .proveedorId(proveedor.getUsuarioId())
                .correo(usuario != null ? usuario.getCorreo() : null)
                .nombres(usuario != null ? usuario.getNombre() : null)
                .apellidos(usuario != null ? usuario.getApellido() : null)
                .telefono(proveedor.getTelefono())
                .tituloProfesional(proveedor.getTituloProfesional())
                .aniosExperiencia(proveedor.getAniosExperiencia())
                .descripcionProfesional(perfil.getDescripcionProfesional())
                .especialidades(perfil.getEspecialidades())
                .zonasAtencion(zonas.stream()
                        .sorted(comparadorZonas())
                        .map(this::zonaRespuesta)
                        .toList())
                .build();
    }

    private Comparator<ZonaAtencion> comparadorZonas() {
        List<String> ordenPredeterminado = ZonaAtencionSeeder.zonasPredeterminadas();
        return Comparator.comparingInt((ZonaAtencion zona) -> {
            int posicion = ordenPredeterminado.indexOf(zona.getNombre());
            return posicion < 0 ? Integer.MAX_VALUE : posicion;
        }).thenComparing(ZonaAtencion::getNombre);
    }

    private ZonaAtencionResponseDTO zonaRespuesta(ZonaAtencion zona) {
        return ZonaAtencionResponseDTO.builder()
                .id(zona.getId())
                .nombre(zona.getNombre())
                .build();
    }
}
