package com.bienestar.backend.services;

import com.bienestar.backend.dto.SolicitudProveedorResponseDTO;
import com.bienestar.backend.entities.RolUsuario;
import com.bienestar.backend.entities.SolicitudServicio;
import com.bienestar.backend.entities.Usuario;
import com.bienestar.backend.exceptions.AccesoDenegadoException;
import com.bienestar.backend.repositories.SolicitudServicioRepository;
import com.bienestar.backend.repositories.UsuarioRepository;
import com.bienestar.backend.services.impl.SolicitudProveedorServiceImpl;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SolicitudProveedorServiceTests {

    private SolicitudServicioRepository solicitudRepository;
    private UsuarioRepository usuarioRepository;
    private SolicitudProveedorServiceImpl service;

    @BeforeEach
    void setUp() {
        solicitudRepository = mock(SolicitudServicioRepository.class);
        usuarioRepository = mock(UsuarioRepository.class);
        service = new SolicitudProveedorServiceImpl(solicitudRepository, usuarioRepository);
    }

    private Usuario usuario(String id, RolUsuario rol) {
        Usuario usuario = new Usuario();
        usuario.setId(id);
        usuario.setRol(rol);
        return usuario;
    }

    private SolicitudServicio solicitud(String id, String proveedorId) {
        LocalDateTime ahora = LocalDateTime.of(2026, 10, 26, 9, 0);
        return SolicitudServicio.builder()
                .id(id)
                .clienteId("cli-1")
                .proveedorId(proveedorId)
                .servicioId("serv-1")
                .servicioNombre("Masaje Relajante")
                .servicioPrecio(new BigDecimal("80000.00"))
                .servicioDuracionMinutos(60)
                .fechaHoraInicio(ahora.plusDays(1))
                .fechaHoraFin(ahora.plusDays(1).plusMinutes(60))
                .direccionAtencion("Calle 5 # 38 - 25")
                .barrio("Tequendama")
                .informacionComplementaria("Apto 301")
                .observaciones("Timbre dañado")
                .estado("Rechazada")
                .motivoCierre("Fuera de horario")
                .fechaCreacion(ahora)
                .fechaUltimaActualizacion(ahora.plusHours(1))
                .build();
    }

    @Test
    void listarDevuelveSoloSolicitudesDelProveedorConEstado() {
        when(usuarioRepository.findById("prov-1")).thenReturn(Optional.of(usuario("prov-1", RolUsuario.PROVEEDOR)));
        when(solicitudRepository.findByProveedorIdOrderByFechaCreacionDesc("prov-1"))
                .thenReturn(List.of(solicitud("sol-1", "prov-1")));

        List<SolicitudProveedorResponseDTO> resultado = service.listarSolicitudesRecibidas("prov-1");

        assertEquals(1, resultado.size());
        assertEquals("sol-1", resultado.get(0).getId());
        assertEquals("Rechazada", resultado.get(0).getEstado());
    }

    @Test
    void detalleConservaValoresDeLaSolicitud() {
        when(usuarioRepository.findById("prov-1")).thenReturn(Optional.of(usuario("prov-1", RolUsuario.PROVEEDOR)));
        when(solicitudRepository.findById("sol-1")).thenReturn(Optional.of(solicitud("sol-1", "prov-1")));

        SolicitudProveedorResponseDTO dto = service.consultarSolicitudRecibida("sol-1", "prov-1");

        assertEquals("prov-1", dto.getProveedorId());
        assertEquals("serv-1", dto.getServicioId());
        assertEquals("Masaje Relajante", dto.getServicioNombre());
        assertEquals(new BigDecimal("80000.00"), dto.getServicioPrecio());
        assertEquals(60, dto.getServicioDuracionMinutos());
        assertEquals("Calle 5 # 38 - 25", dto.getDireccionAtencion());
        assertEquals("Tequendama", dto.getBarrio());
        assertEquals("Apto 301", dto.getInformacionComplementaria());
        assertEquals("Timbre dañado", dto.getObservaciones());
        assertEquals("Fuera de horario", dto.getMotivoCierre());
    }

    @Test
    void detalleDeSolicitudAjenaLanzaAccesoDenegado() {
        when(usuarioRepository.findById("prov-2")).thenReturn(Optional.of(usuario("prov-2", RolUsuario.PROVEEDOR)));
        when(solicitudRepository.findById("sol-1")).thenReturn(Optional.of(solicitud("sol-1", "prov-1")));

        assertThrows(AccesoDenegadoException.class, () -> service.consultarSolicitudRecibida("sol-1", "prov-2"));
    }

    @Test
    void detalleInexistenteLanzaEntityNotFound() {
        when(usuarioRepository.findById("prov-1")).thenReturn(Optional.of(usuario("prov-1", RolUsuario.PROVEEDOR)));
        when(solicitudRepository.findById("nope")).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> service.consultarSolicitudRecibida("nope", "prov-1"));
    }

    @Test
    void usuarioClienteNoPuedeListar() {
        when(usuarioRepository.findById("cli-1")).thenReturn(Optional.of(usuario("cli-1", RolUsuario.CLIENTE)));

        assertThrows(AccesoDenegadoException.class, () -> service.listarSolicitudesRecibidas("cli-1"));
    }
}
