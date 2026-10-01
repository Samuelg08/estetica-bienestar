package com.bienestar.backend.controllers;

import com.bienestar.backend.services.UsuarioServiceExceptions.CorreoDuplicadoException;
import com.bienestar.backend.services.UsuarioServiceExceptions.DatosRegistroInvalidosException;
import com.bienestar.backend.services.impl.AuthServiceImpl.CredencialesInvalidasException;
import jakarta.validation.ConstraintViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class RegistroExceptionHandler {

    @ExceptionHandler(CredencialesInvalidasException.class)
    public ResponseEntity<Map<String, String>> manejarCredencialesInvalidas(CredencialesInvalidasException exception) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(Map.of("message", "Las credenciales no son v\u00e1lidas"));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> manejarValidacion(MethodArgumentNotValidException exception) {
        Map<String, String> errores = new LinkedHashMap<>();
        for (FieldError error : exception.getBindingResult().getFieldErrors()) {
            errores.putIfAbsent(error.getField(), error.getDefaultMessage());
        }
        return ResponseEntity.badRequest().body(Map.of(
                "message", "Revisa los datos del registro",
                "errors", errores
        ));
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<Map<String, Object>> manejarInvariantesServicio(ConstraintViolationException exception) {
        Map<String, String> errores = new LinkedHashMap<>();
        exception.getConstraintViolations().forEach(violacion -> {
            String propiedad = violacion.getPropertyPath().toString();
            int ultimaPropiedad = propiedad.lastIndexOf('.');
            errores.putIfAbsent(
                    ultimaPropiedad >= 0 ? propiedad.substring(ultimaPropiedad + 1) : propiedad,
                    violacion.getMessage()
            );
        });
        return ResponseEntity.badRequest().body(Map.of(
                "timestamp", Instant.now().toString(),
                "status", HttpStatus.BAD_REQUEST.value(),
                "error", HttpStatus.BAD_REQUEST.getReasonPhrase(),
                "message", "Revisa los datos del servicio",
                "errors", errores
        ));
    }

    @ExceptionHandler(DatosRegistroInvalidosException.class)
    public ResponseEntity<Map<String, Object>> manejarDatosSegunRol(DatosRegistroInvalidosException exception) {
        return ResponseEntity.badRequest().body(Map.of(
                "message", exception.getMessage(),
                "errors", exception.getErrores()
        ));
    }

    @ExceptionHandler(CorreoDuplicadoException.class)
    public ResponseEntity<Map<String, String>> manejarCorreoDuplicado(CorreoDuplicadoException exception) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("message", exception.getMessage()));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, String>> manejarSolicitudMalFormada(HttpMessageNotReadableException exception) {
        return ResponseEntity.badRequest().body(Map.of(
                "message", "La solicitud no es v\u00e1lida. El rol debe ser CLIENTE o PROVEEDOR"
        ));
    }
}
