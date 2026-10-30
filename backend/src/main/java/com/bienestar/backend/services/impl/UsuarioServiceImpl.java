package com.bienestar.backend.services.impl;

import com.bienestar.backend.dto.RegistroUsuarioRequestDTO;
import com.bienestar.backend.dto.RegistroUsuarioResponseDTO;
import com.bienestar.backend.entities.Cliente;
import com.bienestar.backend.entities.Proveedor;
import com.bienestar.backend.entities.PerfilProveedor;
import com.bienestar.backend.entities.ZonaAtencion;
import com.bienestar.backend.entities.RolUsuario;
import com.bienestar.backend.entities.Usuario;
import com.bienestar.backend.repositories.ProveedorRepository;
import com.bienestar.backend.repositories.PerfilProveedorRepository;
import com.bienestar.backend.repositories.ZonaAtencionRepository;
import com.bienestar.backend.repositories.UsuarioRepository;
import com.bienestar.backend.services.IUsuarioService;
import com.bienestar.backend.services.UsuarioServiceExceptions.CorreoDuplicadoException;
import com.bienestar.backend.services.UsuarioServiceExceptions.DatosRegistroInvalidosException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class UsuarioServiceImpl implements IUsuarioService {

    private static final int BCRYPT_MAX_BYTES = 72;

    private final UsuarioRepository usuarioRepository;
    private final ProveedorRepository proveedorRepository;
    private final PasswordEncoder passwordEncoder;
    private final PerfilProveedorRepository perfilProveedorRepository;
    private final ZonaAtencionRepository zonaAtencionRepository;

    public UsuarioServiceImpl(UsuarioRepository usuarioRepository, ProveedorRepository proveedorRepository,
                              PasswordEncoder passwordEncoder,
                              PerfilProveedorRepository perfilProveedorRepository,
                              ZonaAtencionRepository zonaAtencionRepository) {
        this.usuarioRepository = usuarioRepository;
        this.proveedorRepository = proveedorRepository;
        this.passwordEncoder = passwordEncoder;
        this.perfilProveedorRepository = perfilProveedorRepository;
        this.zonaAtencionRepository = zonaAtencionRepository;
    }

    @Override
    @Transactional
    public RegistroUsuarioResponseDTO registrar(RegistroUsuarioRequestDTO request) {
        String correo = request.getCorreo().trim().toLowerCase(Locale.ROOT);
        Map<String, String> errores = validarDatosSegunRol(request);
        if (!errores.isEmpty()) {
            throw new DatosRegistroInvalidosException(errores);
        }

        if (usuarioRepository.existsByCorreo(correo)) {
            throw new CorreoDuplicadoException();
        }

        List<ZonaAtencion> zonas = List.of();
        if (request.getRol() == RolUsuario.PROVEEDOR) {
            List<String> zonaIds = request.getZonasAtencionIds();
            Set<String> idsUnicos = new HashSet<>(zonaIds);
            zonas = zonaAtencionRepository.findAllById(idsUnicos);
            if (zonas.size() != idsUnicos.size()) {
                throw new DatosRegistroInvalidosException(Map.of("zonasAtencionIds", "Selecciona únicamente zonas disponibles"));
            }
        }

        String nombreLimpio = request.getNombre().trim();
        String apellidoLimpio = request.getApellido().trim();
        String nombreCompleto = (nombreLimpio + " " + apellidoLimpio).trim();
        String telefonoLimpio = textoOpcional(request.getTelefono());

        Usuario usuario = Usuario.builder()
                .correo(correo)
                .passwordHash(passwordEncoder.encode(request.getContrasena()))
                .nombre(nombreLimpio)
                .apellido(apellidoLimpio)
                .telefono(telefonoLimpio)
                .rol(request.getRol())
                .build();

        if (request.getRol() == RolUsuario.CLIENTE) {
            String direccion = request.getDireccionPrincipal().trim();
            Cliente cliente = Cliente.builder()
                    .direccionPrincipal(direccion)
                    .direccionAtencion(direccion)
                    .nombreCompleto(nombreCompleto)
                    .telefono(telefonoLimpio)
                    .usuario(usuario)
                    .build();
            usuario.setCliente(cliente);
        }

        Usuario guardado;
        try {
            guardado = usuarioRepository.saveAndFlush(usuario);
        } catch (DataIntegrityViolationException exception) {
            throw new CorreoDuplicadoException();
        }

        if (request.getRol() == RolUsuario.PROVEEDOR) {
            String zonaAtencionTexto = request.getZonaAtencion() != null ? request.getZonaAtencion().trim() : "";
            if (zonaAtencionTexto.isEmpty() && !zonas.isEmpty()) {
                zonaAtencionTexto = String.join(", ", zonas.stream().map(ZonaAtencion::getNombre).toList());
            }
            if (zonaAtencionTexto.length() > 100) {
                zonaAtencionTexto = zonaAtencionTexto.substring(0, 97) + "...";
            }

            Proveedor proveedor = Proveedor.builder()
                    .usuario(guardado)
                    .nombreCompleto(nombreCompleto)
                    .telefono(telefonoLimpio)
                    .tituloProfesional("")
                    .aniosExperiencia(0)
                    .zonaAtencion(zonaAtencionTexto)
                    .descripcionPerfil(textoOpcional(request.getDescripcionPerfil()))
                    .build();
            proveedorRepository.saveAndFlush(proveedor);

            PerfilProveedor perfil = PerfilProveedor.builder()
                    .proveedorId(guardado.getId())
                    .descripcionProfesional(textoOpcional(request.getDescripcionPerfil()))
                    .zonasAtencion(new HashSet<>(zonas))
                    .build();
            perfilProveedorRepository.save(perfil);
        }

        return new RegistroUsuarioResponseDTO(guardado.getId(), correo, request.getRol());
    }

    private Map<String, String> validarDatosSegunRol(RegistroUsuarioRequestDTO request) {
        Map<String, String> errores = new LinkedHashMap<>();

        if (request.getContrasena().getBytes(StandardCharsets.UTF_8).length > BCRYPT_MAX_BYTES) {
            errores.put("contrasena", "La contraseña no puede exceder 72 bytes en UTF-8");
        }
        if (esVacio(request.getNombre())) {
            errores.put("nombre", "El nombre es obligatorio");
        }
        if (esVacio(request.getApellido())) {
            errores.put("apellido", "El apellido es obligatorio");
        }

        if (request.getRol() == RolUsuario.CLIENTE) {
            if (esVacio(request.getDireccionPrincipal())) {
                errores.put("direccionPrincipal", "La dirección principal es obligatoria para clientes");
            }
        } else if (request.getRol() == RolUsuario.PROVEEDOR) {
            if (esVacio(request.getTelefono())) {
                errores.put("telefono", "El teléfono es obligatorio para proveedores");
            }
            if (esVacio(request.getZonaAtencion()) && (request.getZonasAtencionIds() == null || request.getZonasAtencionIds().isEmpty())) {
                errores.put("zonaAtencion", "La zona de atención es obligatoria para proveedores");
            }
            if (request.getZonasAtencionIds() == null || request.getZonasAtencionIds().isEmpty()) {
                errores.put("zonasAtencionIds", "Selecciona al menos una zona de atención");
            } else {
                List<String> zonaIds = request.getZonasAtencionIds();
                boolean tieneIdsInvalidos = zonaIds.stream().anyMatch(id -> id == null || id.isBlank());
                Set<String> idsUnicos = new HashSet<>(zonaIds);
                if (tieneIdsInvalidos || idsUnicos.size() != zonaIds.size() || idsUnicos.size() > 37) {
                    errores.put("zonasAtencionIds", "Selecciona hasta 37 zonas sin duplicados");
                }
            }
        }
        return errores;
    }

    private static boolean esVacio(String valor) {
        return valor == null || valor.isBlank();
    }

    private static String textoOpcional(String valor) {
        return esVacio(valor) ? null : valor.trim();
    }
}
