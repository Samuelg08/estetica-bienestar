package com.bienestar.backend.dto;

import com.bienestar.backend.entities.RolUsuario;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class RegistroUsuarioRequestDTO {

    @NotBlank(message = "El correo electrónico es obligatorio")
    @Email(regexp = ValidationPatterns.CORREO, message = ValidationPatterns.CORREO_MESSAGE)
    @Size(max = 50, message = "El correo no puede exceder 50 caracteres")
    private String correo;

    @NotBlank(message = "La contraseña es obligatoria")
    @Size(min = 8, max = 70, message = "La contraseña debe tener entre 8 y 70 caracteres")
    @Pattern(regexp = PasswordPolicy.REGEX, message = PasswordPolicy.MESSAGE)
    private String contrasena;

    @NotNull(message = "El tipo de usuario es obligatorio")
    private RolUsuario rol;

    @NotBlank(message = "El nombre es obligatorio")
    @Size(max = 50, message = "El nombre no puede exceder 50 caracteres")
    @Pattern(regexp = ValidationPatterns.NOMBRE, message = ValidationPatterns.NOMBRE_MESSAGE)
    private String nombre;

    @NotBlank(message = "El apellido es obligatorio")
    @Size(max = 50, message = "El apellido no puede exceder 50 caracteres")
    @Pattern(regexp = ValidationPatterns.NOMBRE, message = ValidationPatterns.NOMBRE_MESSAGE)
    private String apellido;

    @NotBlank(message = "El teléfono es obligatorio")
    @Pattern(regexp = ValidationPatterns.TELEFONO, message = ValidationPatterns.TELEFONO_MESSAGE)
    private String telefono;

    @Size(max = 100, message = "La dirección principal no puede exceder 100 caracteres")
    @Pattern(regexp = ValidationPatterns.TEXTO_CON_LETRAS, message = ValidationPatterns.TEXTO_CON_LETRAS_MESSAGE)
    private String direccionPrincipal;

    private List<String> zonasAtencionIds;

    @Size(max = 500, message = "La descripción del perfil no puede exceder 500 caracteres")
    private String descripcionPerfil;
}
