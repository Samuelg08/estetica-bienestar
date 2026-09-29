package com.bienestar.backend.services;

import org.springframework.stereotype.Service;

import com.bienestar.backend.dto.RestablecerPasswordDTO;
import com.bienestar.backend.dto.SolicitudRecuperacionDTO;

@Service 
public interface IPasswordResetService {

    void procesarSolicitudRecuperacion(SolicitudRecuperacionDTO dto);

    void restablecerPassword(RestablecerPasswordDTO dto);
}
