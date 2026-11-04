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
    @Email(message = "El formato del correo electrónico no es válido")
    @Size(max = 50, message = "El correo no puede exceder 50 caracteres")
    private String correo;

    @NotBlank(message = "La contraseña es obligatoria")
    @Size(min = 8, max = 72, message = "La contraseña debe tener entre 8 y 72 caracteres")
    @Pattern(regexp = "^(?=.*\\p{L})(?=.*\\d).+$", message = "La contraseña debe incluir al menos una letra y un número")
    private String contrasena;

    @NotNull(message = "El tipo de usuario es obligatorio")
    private RolUsuario rol;

    @NotBlank(message = "El nombre es obligatorio")
    @Size(max = 30, message = "El nombre no puede exceder 30 caracteres")
    private String nombre;

    @NotBlank(message = "El apellido es obligatorio")
    @Size(max = 30, message = "El apellido no puede exceder 30 caracteres")
    private String apellido;

    @Size(max = 15, message = "El teléfono no puede exceder 15 caracteres")
    private String telefono;

    @Size(max = 60, message = "La dirección principal no puede exceder 60 caracteres")
    private String direccionPrincipal;

    @Size(max = 100, message = "La zona de atención no puede exceder 100 caracteres")
    private String zonaAtencion;

    private List<String> zonasAtencionIds;

    @Size(max = 500, message = "La descripción del perfil no puede exceder 500 caracteres")
    private String descripcionPerfil;

    public void setZonaAtencion(String zonaAtencion) {
        if (zonaAtencion == null) {
            this.zonaAtencion = null;
            return;
        }
        String limpia = zonaAtencion.trim();
        if (limpia.length() > 100) {
            this.zonaAtencion = limpia.substring(0, 97) + "...";
        } else {
            this.zonaAtencion = limpia;
        }
    }
}
