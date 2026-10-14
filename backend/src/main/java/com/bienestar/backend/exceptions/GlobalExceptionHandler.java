package com.bienestar.backend.exceptions;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;


@RestControllerAdvice 
public class GlobalExceptionHandler {
    @ExceptionHandler(IllegalArgumentException.class) 
    public ResponseEntity handleIllegalArgument(IllegalArgumentException ex) { 
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
        .body(Map.of("mensaje", ex.getMessage())); 
    
    } 
    
    @ExceptionHandler(Exception.class) 
    public ResponseEntity handleGeneralException(Exception ex) { 
        ex.printStackTrace(); // Muestra la traza exacta en la consola de Spring Boot 
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
        .body(Map.of("mensaje", "Error interno: " + ex.getMessage())); 
    }

}
