package com.bienestar.backend.controllers;

import com.bienestar.backend.exceptions.CredencialesInvalidasException;
import com.bienestar.backend.exceptions.ErrorResponseDTO;
import com.bienestar.backend.exceptions.EstadoSolicitudInvalidoException;
import com.bienestar.backend.services.UsuarioServiceExceptions.CorreoDuplicadoException;
import com.bienestar.backend.services.UsuarioServiceExceptions.DatosRegistroInvalidosException;
import jakarta.persistence.EntityNotFoundException;
import jakarta.persistence.OptimisticLockException;
import jakarta.validation.ConstraintViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class RegistroExceptionHandler {

    @ExceptionHandler(CredencialesInvalidasException.class)
    public ResponseEntity<ErrorResponseDTO> manejarCredencialesInvalidas(CredencialesInvalidasException exception) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(ErrorResponseDTO.of(
                        HttpStatus.UNAUTHORIZED.value(),
                        HttpStatus.UNAUTHORIZED.getReasonPhrase(),
                        "Las credenciales no son válidas"
                ));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponseDTO> manejarValidacion(MethodArgumentNotValidException exception) {
        Map<String, String> errores = new LinkedHashMap<>();
        for (FieldError error : exception.getBindingResult().getFieldErrors()) {
            errores.putIfAbsent(error.getField(), error.getDefaultMessage());
        }
        String mensaje = errores.size() == 1
                ? errores.values().iterator().next()
                : "Revisa los datos ingresados";
        return ResponseEntity.badRequest()
                .body(ErrorResponseDTO.ofErrors(
                        HttpStatus.BAD_REQUEST.value(),
                        HttpStatus.BAD_REQUEST.getReasonPhrase(),
                        mensaje,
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
                        "El cuerpo de la solicitud tiene un formato inválido o contiene datos con formato incorrecto"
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

    @ExceptionHandler(com.bienestar.backend.exceptions.HorarioNoDisponibleException.class)
    public ResponseEntity<ErrorResponseDTO> manejarHorarioNoDisponible(com.bienestar.backend.exceptions.HorarioNoDisponibleException exception) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ErrorResponseDTO.of(
                        HttpStatus.BAD_REQUEST.value(),
                        HttpStatus.BAD_REQUEST.getReasonPhrase(),
                        exception.getMessage()
                ));
    }

    @ExceptionHandler(com.bienestar.backend.exceptions.AccesoDenegadoException.class)
    public ResponseEntity<ErrorResponseDTO> manejarAccesoDenegado(com.bienestar.backend.exceptions.AccesoDenegadoException exception) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(ErrorResponseDTO.of(
                        HttpStatus.FORBIDDEN.value(),
                        HttpStatus.FORBIDDEN.getReasonPhrase(),
                        exception.getMessage()
                ));
    }

    @ExceptionHandler(EstadoSolicitudInvalidoException.class)
    public ResponseEntity<ErrorResponseDTO> manejarEstadoSolicitudInvalido(EstadoSolicitudInvalidoException exception) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(ErrorResponseDTO.of(
                        HttpStatus.CONFLICT.value(),
                        HttpStatus.CONFLICT.getReasonPhrase(),
                        exception.getMessage()
                ));
    }

    @ExceptionHandler({ObjectOptimisticLockingFailureException.class, OptimisticLockException.class})
    public ResponseEntity<ErrorResponseDTO> manejarBloqueoOptimista(Exception exception) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(ErrorResponseDTO.of(
                        HttpStatus.CONFLICT.value(),
                        HttpStatus.CONFLICT.getReasonPhrase(),
                        "La solicitud fue modificada por otro usuario o proceso simultáneamente. Por favor, recarga la información para ver el estado actual."
                ));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponseDTO> manejarArgumentoInvalido(IllegalArgumentException exception) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ErrorResponseDTO.of(
                        HttpStatus.BAD_REQUEST.value(),
                        HttpStatus.BAD_REQUEST.getReasonPhrase(),
                        exception.getMessage()
                ));
    }
}
