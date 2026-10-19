package com.bienestar.backend.controllers;

import com.bienestar.backend.exceptions.CredencialesInvalidasException;
import com.bienestar.backend.exceptions.ErrorResponseDTO;
import com.bienestar.backend.exceptions.PerfilProveedorAjenoException;
import com.bienestar.backend.exceptions.ServicioAjenoException;
import com.bienestar.backend.exceptions.ZonasAtencionInvalidasException;
import com.bienestar.backend.services.UsuarioServiceExceptions.CorreoDuplicadoException;
import com.bienestar.backend.services.UsuarioServiceExceptions.DatosRegistroInvalidosException;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.ConstraintViolationException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RegistroExceptionHandler {

    @ExceptionHandler(CredencialesInvalidasException.class)
    public ResponseEntity<ErrorResponseDTO> manejarCredencialesInvalidas(CredencialesInvalidasException exception) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(ErrorResponseDTO.of(
                        HttpStatus.UNAUTHORIZED.value(),
                        HttpStatus.UNAUTHORIZED.getReasonPhrase(),
                        "Las credenciales no son v\u00e1lidas"
                ));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponseDTO> manejarValidacion(MethodArgumentNotValidException exception) {
        Map<String, String> errores = new LinkedHashMap<>();
        for (FieldError error : exception.getBindingResult().getFieldErrors()) {
            errores.putIfAbsent(error.getField(), error.getDefaultMessage());
        }
        return ResponseEntity.badRequest()
                .body(ErrorResponseDTO.ofErrors(
                        HttpStatus.BAD_REQUEST.value(),
                        HttpStatus.BAD_REQUEST.getReasonPhrase(),
                        "Revisa los datos del registro",
                        errores
                ));
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorResponseDTO> manejarInvariantesServicio(ConstraintViolationException exception) {
        Map<String, String> errores = new LinkedHashMap<>();
        exception.getConstraintViolations().forEach(violacion -> {
            String propiedad = violacion.getPropertyPath().toString();
            int ultimaPropiedad = propiedad.lastIndexOf('.');
            errores.putIfAbsent(
                    ultimaPropiedad >= 0 ? propiedad.substring(ultimaPropiedad + 1) : propiedad,
                    violacion.getMessage()
            );
        });
        return ResponseEntity.badRequest()
                .body(ErrorResponseDTO.ofErrors(
                        HttpStatus.BAD_REQUEST.value(),
                        HttpStatus.BAD_REQUEST.getReasonPhrase(),
                        "Revisa los datos del servicio",
                        errores
                ));
    }

    @ExceptionHandler(DatosRegistroInvalidosException.class)
    public ResponseEntity<ErrorResponseDTO> manejarDatosSegunRol(DatosRegistroInvalidosException exception) {
        return ResponseEntity.badRequest()
                .body(ErrorResponseDTO.ofErrors(
                        HttpStatus.BAD_REQUEST.value(),
                        HttpStatus.BAD_REQUEST.getReasonPhrase(),
                        exception.getMessage(),
                        exception.getErrores()
                ));
    }

    @ExceptionHandler(CorreoDuplicadoException.class)
    public ResponseEntity<ErrorResponseDTO> manejarCorreoDuplicado(CorreoDuplicadoException exception) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(ErrorResponseDTO.of(
                        HttpStatus.CONFLICT.value(),
                        HttpStatus.CONFLICT.getReasonPhrase(),
                        exception.getMessage()
                ));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponseDTO> manejarSolicitudMalFormada(HttpMessageNotReadableException exception) {
        return ResponseEntity.badRequest()
                .body(ErrorResponseDTO.of(
                        HttpStatus.BAD_REQUEST.value(),
                        HttpStatus.BAD_REQUEST.getReasonPhrase(),
                        "La solicitud no es v\u00e1lida. El rol debe ser CLIENTE o PROVEEDOR"
                ));
    }

    @ExceptionHandler(EntityNotFoundException.class)
    public ResponseEntity<ErrorResponseDTO> manejarEntidadNoEncontrada(EntityNotFoundException exception) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(ErrorResponseDTO.of(
                        HttpStatus.NOT_FOUND.value(),
                        HttpStatus.NOT_FOUND.getReasonPhrase(),
                        exception.getMessage()
                ));
    }

    @ExceptionHandler(ZonasAtencionInvalidasException.class)
    public ResponseEntity<ErrorResponseDTO> manejarZonasInvalidas(ZonasAtencionInvalidasException exception) {
        return ResponseEntity.badRequest()
                .body(ErrorResponseDTO.of(
                        HttpStatus.BAD_REQUEST.value(),
                        HttpStatus.BAD_REQUEST.getReasonPhrase(),
                        exception.getMessage()
                ));
    }

    @ExceptionHandler(PerfilProveedorAjenoException.class)
    public ResponseEntity<ErrorResponseDTO> manejarPerfilAjeno(PerfilProveedorAjenoException exception) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(ErrorResponseDTO.of(
                        HttpStatus.FORBIDDEN.value(),
                        HttpStatus.FORBIDDEN.getReasonPhrase(),
                        exception.getMessage()
                ));
    }

    @ExceptionHandler(ServicioAjenoException.class)
    public ResponseEntity<ErrorResponseDTO> manejarServicioAjeno(ServicioAjenoException exception) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(ErrorResponseDTO.of(
                        HttpStatus.FORBIDDEN.value(),
                        HttpStatus.FORBIDDEN.getReasonPhrase(),
                        exception.getMessage()
                ));
    }
}
