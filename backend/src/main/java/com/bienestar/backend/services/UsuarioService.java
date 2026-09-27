package com.bienestar.backend.services;

import com.bienestar.backend.dto.RegistroUsuarioRequestDTO;
import com.bienestar.backend.dto.RegistroUsuarioResponseDTO;
import com.bienestar.backend.entities.Proveedor;
import com.bienestar.backend.entities.RolUsuario;
import com.bienestar.backend.entities.Usuario;
import com.bienestar.backend.repositories.ProveedorRepository;
import com.bienestar.backend.repositories.UsuarioRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
public class UsuarioService {

    private static final int BCRYPT_MAX_BYTES = 72;

    private final UsuarioRepository usuarioRepository;
    private final ProveedorRepository proveedorRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(UsuarioRepository usuarioRepository, ProveedorRepository proveedorRepository,
                          PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.proveedorRepository = proveedorRepository;
        this.passwordEncoder = passwordEncoder;
    }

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

        String id = UUID.randomUUID().toString();
        Usuario usuario = new Usuario(id, correo, passwordEncoder.encode(request.getContrasena()), request.getRol());
        try {
            usuarioRepository.saveAndFlush(usuario);
        } catch (DataIntegrityViolationException exception) {
            throw new CorreoDuplicadoException();
        }

        if (request.getRol() == RolUsuario.PROVEEDOR) {
            Proveedor proveedor = new Proveedor(
                    id,
                    request.getNombreCompleto().trim(),
                    request.getTituloProfesional().trim(),
                    request.getAniosExperiencia(),
                    request.getTelefono().trim()
            );
            proveedorRepository.saveAndFlush(proveedor);
        }

        return new RegistroUsuarioResponseDTO(id, correo, request.getRol());
    }

    private Map<String, String> validarDatosSegunRol(RegistroUsuarioRequestDTO request) {
        Map<String, String> errores = new LinkedHashMap<>();
        if (request.getContrasena().getBytes(StandardCharsets.UTF_8).length > BCRYPT_MAX_BYTES) {
            errores.put("contrasena", "La contraseña no puede exceder 72 bytes en UTF-8");
        }

        if (request.getRol() == RolUsuario.PROVEEDOR) {
            if (request.getNombreCompleto() == null || request.getNombreCompleto().isBlank()) {
                errores.put("nombreCompleto", "El nombre completo es obligatorio para proveedores");
            }
            if (request.getTituloProfesional() == null || request.getTituloProfesional().isBlank()) {
                errores.put("tituloProfesional", "El título profesional es obligatorio para proveedores");
            }
            if (request.getAniosExperiencia() == null || request.getAniosExperiencia() < 0) {
                errores.put("aniosExperiencia", "Los años de experiencia deben ser cero o mayores");
            }
            if (request.getTelefono() == null || request.getTelefono().isBlank()) {
                errores.put("telefono", "El teléfono es obligatorio para proveedores");
            }
        }
        return errores;
    }

    public static class CorreoDuplicadoException extends RuntimeException {
        public CorreoDuplicadoException() {
            super("Ya existe una cuenta registrada con ese correo electrónico");
        }
    }

    public static class DatosRegistroInvalidosException extends RuntimeException {
        private final Map<String, String> errores;

        public DatosRegistroInvalidosException(Map<String, String> errores) {
            super("Revisa los datos obligatorios del registro");
            this.errores = errores;
        }

        public Map<String, String> getErrores() {
            return errores;
        }
    }
}
