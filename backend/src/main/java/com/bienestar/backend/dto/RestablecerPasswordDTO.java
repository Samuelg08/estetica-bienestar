package com.bienestar.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data 
public class RestablecerPasswordDTO {
    @NotBlank(message = "El token es obligatorio") 
    private String token;

    @NotBlank(message = "La nueva contraseña es obligatoria") 
    @Size(min = 8, message = "La contraseña debe tener al menos 8 caracteres") 
    @Pattern( regexp = "^(?=.*[0-9])(?=.*[a-z])(?=.*[A-Z]).*$", message = "La contraseña debe incluir al menos una mayúscula, una minúscula y un número" ) 
    private String nuevaContrasena;
}
