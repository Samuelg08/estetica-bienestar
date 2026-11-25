package com.bienestar.backend.exceptions;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class GlobalExceptionHandlerTests {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void zonasAtencionInvalidasRespondeBadRequest() {
        ResponseEntity<ErrorResponseDTO> response = handler.manejarZonasAtencionInvalidas(
                new ZonasAtencionInvalidasException("Selecciona únicamente zonas disponibles"));

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("Selecciona únicamente zonas disponibles", response.getBody().message());
        assertEquals(response.getBody().message(), response.getBody().mensaje());
    }

    @Test
    void integridadDeDatosRespondeConflictoSinDetallesSql() {
        ResponseEntity<ErrorResponseDTO> response = handler.manejarIntegridadDatos(
                new DataIntegrityViolationException("Duplicate entry 'x' for key 'uq_usuarios_correo'"));

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertNotNull(response.getBody());
        assertFalse(response.getBody().message().contains("uq_usuarios_correo"));
        assertFalse(response.getBody().message().contains("Duplicate entry"));
    }

    @Test
    void errorGeneralNoExponeMensajeInterno() {
        ResponseEntity<ErrorResponseDTO> response = handler.manejarErrorGeneral(
                new IllegalStateException("NullPointer en ServicioImpl linea 42"));

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertNotNull(response.getBody());
        assertFalse(response.getBody().message().contains("ServicioImpl"));
    }

    @Test
    void errorGeneralConservaEstadoDeExcepcionesHttp() {
        ResponseEntity<ErrorResponseDTO> response = handler.manejarErrorGeneral(
                new ResponseStatusException(HttpStatus.NOT_FOUND, "detalle interno"));

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertNotNull(response.getBody());
        assertFalse(response.getBody().message().contains("detalle interno"));
    }

    @Test
    void accesoDenegadoCubrePerfilYServicioAjenos() {
        assertEquals(HttpStatus.FORBIDDEN, handler.manejarAccesoDenegado(new PerfilProveedorAjenoException()).getStatusCode());
        assertEquals(HttpStatus.FORBIDDEN, handler.manejarAccesoDenegado(new ServicioAjenoException()).getStatusCode());
    }
}
