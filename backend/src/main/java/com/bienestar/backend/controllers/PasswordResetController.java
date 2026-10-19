package com.bienestar.backend.controllers;

import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.bienestar.backend.dto.RestablecerPasswordDTO;
import com.bienestar.backend.dto.SolicitudRecuperacionDTO;
import com.bienestar.backend.services.IPasswordResetService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/auth/recuperacion-password")
@CrossOrigin(origins = "http://localhost:5173")
public class PasswordResetController {
    
    @Autowired 
    private IPasswordResetService passwordResetService; 

    @PostMapping("/solicitar") 
    public ResponseEntity solicitarEnlace(@Valid @RequestBody SolicitudRecuperacionDTO dto) { 
        passwordResetService.procesarSolicitudRecuperacion(dto); 
        return ResponseEntity.ok(Map.of( "mensaje", "Si el correo electrónico está registrado en nuestro sistema, recibirás un enlace para restablecer tu contraseña en breve." )); 
    } 
    @PostMapping("/restablecer") 
    public ResponseEntity restablecerPassword(@Valid @RequestBody RestablecerPasswordDTO dto) { 
        passwordResetService.restablecerPassword(dto); 
        return ResponseEntity.ok(Map.of( "mensaje", "Tu contraseña ha sido restablecida exitosamente. Ya puedes iniciar sesión con tus nuevas credenciales." )); 
    }
}
