package com.bienestar.backend.services.impl;

import com.bienestar.backend.dto.ClientProfileRequestDTO;
import com.bienestar.backend.dto.ClientProfileResponseDTO;
import com.bienestar.backend.entities.Cliente;
import com.bienestar.backend.entities.RolUsuario;
import com.bienestar.backend.entities.Usuario;
import com.bienestar.backend.repositories.ClienteRepository;
import com.bienestar.backend.repositories.UsuarioRepository;
import com.bienestar.backend.services.IClientService;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ClientServiceImpl implements IClientService {

    private final UsuarioRepository usuarioRepository;
    private final ClienteRepository clienteRepository;

    public ClientServiceImpl(UsuarioRepository usuarioRepository, ClienteRepository clienteRepository) {
        this.usuarioRepository = usuarioRepository;
        this.clienteRepository = clienteRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public ClientProfileResponseDTO consultarPerfil(String usuarioId) {
        Usuario usuario = obtenerCliente(usuarioId);
        return clienteRepository.findById(usuarioId)
                .map(cliente -> aRespuesta(usuario, cliente))
                .orElseGet(() -> new ClientProfileResponseDTO(
                        usuario.getCorreo(),
                        usuario.getNombre(),
                        usuario.getApellido(),
                        usuario.getTelefono(),
                        null,
                        null
                ));
    }

    @Override
    @Transactional
    public ClientProfileResponseDTO actualizarPerfil(String usuarioId, ClientProfileRequestDTO request) {
        Usuario usuario = obtenerCliente(usuarioId);
        Cliente cliente = clienteRepository.findById(usuarioId).orElseGet(() -> {
            Cliente nuevo = new Cliente();
            nuevo.setUsuarioId(usuarioId);
            nuevo.setUsuario(usuario);
            return nuevo;
        });

        String nombres = request.nombres().trim();
        String apellidos = request.apellidos().trim();
        String telefono = request.telefono().trim();
        String direccion = request.direccionAtencion().trim();
        usuario.setNombre(nombres);
        usuario.setApellido(apellidos);
        usuario.setTelefono(telefono);
        cliente.setUsuario(usuario);
        cliente.setNombreCompleto(nombres + " " + apellidos);
        cliente.setTelefono(telefono);
        cliente.setDireccionAtencion(direccion);
        cliente.setBarrioComuna(request.barrioComuna().trim());
        usuarioRepository.save(usuario);
        Cliente guardado = clienteRepository.save(cliente);
        return aRespuesta(usuario, guardado);
    }

    private Usuario obtenerCliente(String usuarioId) {
        return usuarioRepository.findById(usuarioId)
                .filter(usuario -> usuario.getRol() == RolUsuario.CLIENTE)
                .orElseThrow(() -> new EntityNotFoundException("No existe un cliente asociado a la sesión"));
    }

    private ClientProfileResponseDTO aRespuesta(Usuario usuario, Cliente cliente) {
        return new ClientProfileResponseDTO(
                usuario.getCorreo(),
                usuario.getNombre(),
                usuario.getApellido(),
                cliente.getTelefono() != null ? cliente.getTelefono() : usuario.getTelefono(),
                cliente.getDireccionAtencion(),
                cliente.getBarrioComuna()
        );
    }
}
