package com.bienestar.backend.controllers;

import com.bienestar.backend.dto.PaginaResponseDTO;
import com.bienestar.backend.dto.SolicitudProveedorResponseDTO;
import com.bienestar.backend.exceptions.AccesoDenegadoException;
import com.bienestar.backend.services.ISolicitudProveedorService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ProveedorSolicitudControllerTests {

    private ISolicitudProveedorService service;
    private ProveedorSolicitudController controller;
    private Jwt jwt;

    @BeforeEach
    void setUp() {
        service = mock(ISolicitudProveedorService.class);
        controller = new ProveedorSolicitudController(service);
        jwt = Jwt.withTokenValue("token")
                .header("alg", "none")
                .subject("prov-1")
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(60))
                .build();
    }

    @Test
    void listarRetorna200ConLasSolicitudesDelProveedorAutenticado() {
        SolicitudProveedorResponseDTO dto = SolicitudProveedorResponseDTO.builder().id("sol-1").estado("Pendiente").build();
        when(service.listarSolicitudesRecibidas("prov-1")).thenReturn(List.of(dto));

        ResponseEntity<List<SolicitudProveedorResponseDTO>> response = controller.listarSolicitudesRecibidas(jwt);

        assertEquals(200, response.getStatusCode().value());
        assertEquals("sol-1", response.getBody().get(0).getId());
    }

    @Test
    void detalleRetorna200ParaSolicitudPropia() {
        SolicitudProveedorResponseDTO dto = SolicitudProveedorResponseDTO.builder().id("sol-1").build();
        when(service.consultarSolicitudRecibida("sol-1", "prov-1")).thenReturn(dto);

        ResponseEntity<SolicitudProveedorResponseDTO> response = controller.consultarSolicitudRecibida("sol-1", jwt);

        assertEquals(200, response.getStatusCode().value());
        assertEquals("sol-1", response.getBody().getId());
    }

    @Test
    void detalleDeSolicitudAjenaPropagaAccesoDenegado() {
        when(service.consultarSolicitudRecibida("sol-9", "prov-1"))
                .thenThrow(new AccesoDenegadoException("denegado"));

        assertThrows(AccesoDenegadoException.class, () -> controller.consultarSolicitudRecibida("sol-9", jwt));
    }

    @Test
    void agendaDeOtroProveedorPorRutaOParametroResponde403YLaPropiaResponde200() {
        when(service.consultarAgenda("prov-1", null, null, 0, 20))
                .thenReturn(new PaginaResponseDTO<>(List.of(), 0, 20, 0, 0));

        AccesoDenegadoException porRuta = assertThrows(AccesoDenegadoException.class,
                () -> controller.consultarAgenda(jwt, "prov-2", null, null, null, 0, 20));
        AccesoDenegadoException porParametro = assertThrows(AccesoDenegadoException.class,
                () -> controller.consultarAgenda(jwt, null, "prov-2", null, null, 0, 20));

        assertEquals("No tienes permiso para consultar la agenda de otro proveedor", porRuta.getMessage());
        assertEquals(porRuta.getMessage(), porParametro.getMessage());
        assertEquals(200, controller.consultarAgenda(jwt, "prov-1", null, null, null, 0, 20).getStatusCode().value());
    }
}
