package com.bienestar.backend.exceptions;

import com.bienestar.backend.services.UsuarioServiceExceptions.CorreoDuplicadoException;
import com.bienestar.backend.services.UsuarioServiceExceptions.DatosRegistroInvalidosException;
import jakarta.persistence.EntityNotFoundException;
import jakarta.persistence.OptimisticLockException;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.validation.FieldError;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger LOGGER = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(CredencialesInvalidasException.class)
    public ResponseEntity<ErrorResponseDTO> manejarCredencialesInvalidas(CredencialesInvalidasException exception) {
        return respuesta(HttpStatus.UNAUTHORIZED, "Las credenciales no son válidas");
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
        return respuestaConErrores(HttpStatus.BAD_REQUEST, mensaje, errores);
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
        return respuestaConErrores(HttpStatus.BAD_REQUEST, "Revisa los datos del servicio", errores);
    }

    @ExceptionHandler(DatosRegistroInvalidosException.class)
    public ResponseEntity<ErrorResponseDTO> manejarDatosSegunRol(DatosRegistroInvalidosException exception) {
        return respuestaConErrores(HttpStatus.BAD_REQUEST, exception.getMessage(), exception.getErrores());
    }

    @ExceptionHandler(ValidacionNegocioException.class)
    public ResponseEntity<ErrorResponseDTO> manejarValidacionNegocio(ValidacionNegocioException exception) {
        return respuestaConErrores(HttpStatus.BAD_REQUEST, exception.getMessage(), exception.getErrores());
    }

    @ExceptionHandler(ConflictoNegocioException.class)
    public ResponseEntity<ErrorResponseDTO> manejarConflictoNegocio(ConflictoNegocioException exception) {
        return respuestaConErrores(HttpStatus.CONFLICT, exception.getMessage(), exception.getErrores());
    }

    @ExceptionHandler(CambioContrasenaInvalidoException.class)
    public ResponseEntity<ErrorResponseDTO> manejarCambioContrasenaInvalido(CambioContrasenaInvalidoException exception) {
        return respuestaConErrores(HttpStatus.BAD_REQUEST, exception.getMessage(), exception.getErrores());
    }

    @ExceptionHandler(ZonasAtencionInvalidasException.class)
    public ResponseEntity<ErrorResponseDTO> manejarZonasAtencionInvalidas(ZonasAtencionInvalidasException exception) {
        return respuesta(HttpStatus.BAD_REQUEST, exception.getMessage());
    }

    @ExceptionHandler(CorreoDuplicadoException.class)
    public ResponseEntity<ErrorResponseDTO> manejarCorreoDuplicado(CorreoDuplicadoException exception) {
        return respuesta(HttpStatus.CONFLICT, exception.getMessage());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponseDTO> manejarSolicitudMalFormada(HttpMessageNotReadableException exception) {
        return respuesta(HttpStatus.BAD_REQUEST, "El cuerpo de la solicitud tiene un formato inválido o contiene datos con formato incorrecto");
    }

    @ExceptionHandler(EntityNotFoundException.class)
    public ResponseEntity<ErrorResponseDTO> manejarEntidadNoEncontrada(EntityNotFoundException exception) {
        return respuesta(HttpStatus.NOT_FOUND, exception.getMessage());
    }

    @ExceptionHandler(HorarioNoDisponibleException.class)
    public ResponseEntity<ErrorResponseDTO> manejarHorarioNoDisponible(HorarioNoDisponibleException exception) {
        return respuesta(HttpStatus.BAD_REQUEST, exception.getMessage());
    }

    @ExceptionHandler(AccesoDenegadoException.class)
    public ResponseEntity<ErrorResponseDTO> manejarAccesoDenegado(AccesoDenegadoException exception) {
        return respuesta(HttpStatus.FORBIDDEN, exception.getMessage());
    }

    @ExceptionHandler(EstadoSolicitudInvalidoException.class)
    public ResponseEntity<ErrorResponseDTO> manejarEstadoSolicitudInvalido(EstadoSolicitudInvalidoException exception) {
        String mensaje = exception.getMessage() != null
                ? exception.getMessage()
                : "Transición de estado no válida para la solicitud";
        return respuesta(HttpStatus.CONFLICT, mensaje);
    }

    @ExceptionHandler({ObjectOptimisticLockingFailureException.class, OptimisticLockException.class})
    public ResponseEntity<ErrorResponseDTO> manejarBloqueoOptimista(Exception exception) {
        return respuesta(HttpStatus.CONFLICT, "La solicitud fue modificada por otro usuario o proceso simultáneamente. Por favor, recarga la información para ver el estado actual.");
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponseDTO> manejarIntegridadDatos(DataIntegrityViolationException exception) {
        LOGGER.warn("Violación de integridad de datos", exception);
        return respuesta(HttpStatus.CONFLICT, "La operación entra en conflicto con información ya registrada o no cumple las reglas de los datos");
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponseDTO> manejarArgumentoInvalido(IllegalArgumentException exception) {
        String mensaje = exception.getMessage() != null ? exception.getMessage() : "Solicitud inválida";
        return respuesta(HttpStatus.BAD_REQUEST, mensaje);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponseDTO> manejarErrorGeneral(Exception exception) {
        if (exception instanceof ErrorResponse errorResponse) {
            HttpStatusCode estado = errorResponse.getStatusCode();
            HttpStatus conocido = HttpStatus.resolve(estado.value());
            String razon = conocido != null ? conocido.getReasonPhrase() : "Error";
            return ResponseEntity.status(estado)
                    .body(ErrorResponseDTO.of(estado.value(), razon, "No fue posible procesar la solicitud"));
        }
        LOGGER.error("Error no controlado", exception);
        return respuesta(HttpStatus.INTERNAL_SERVER_ERROR, "Ocurrió un error inesperado. Intenta nuevamente más tarde.");
    }

    private ResponseEntity<ErrorResponseDTO> respuesta(HttpStatus estado, String mensaje) {
        return ResponseEntity.status(estado)
                .body(ErrorResponseDTO.of(estado.value(), estado.getReasonPhrase(), mensaje));
    }

    private ResponseEntity<ErrorResponseDTO> respuestaConErrores(HttpStatus estado, String mensaje, Map<String, String> errores) {
        return ResponseEntity.status(estado)
                .body(ErrorResponseDTO.ofErrors(estado.value(), estado.getReasonPhrase(), mensaje, errores));
    }
}
