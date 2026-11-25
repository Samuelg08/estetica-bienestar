package com.bienestar.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record MultimediaRequestDTO(
        @NotBlank(message = "El nombre del recurso es obligatorio")
        @Size(min = 3, max = 50, message = "El nombre del recurso debe tener entre 3 y 50 caracteres")
        @Pattern(regexp = ValidationPatterns.TEXTO_CON_LETRAS, message = "El nombre del recurso debe contener letras")
        String nombre,

        @NotBlank(message = "La URL es obligatoria")
        @Size(max = 500, message = "La URL no puede exceder 500 caracteres")
        @Pattern(regexp = "(?i)^https://\\S+\\.(?:jpe?g|png|webp|mp4|webm|ogg|ogv|m4v|mov)(?:[?#]\\S*)?$",
                message = "La URL debe usar https:// y terminar en .jpg, .jpeg, .png, .webp, .mp4, .webm, .ogg, .ogv, .m4v o .mov")
        String url,

        @NotBlank(message = "El tipo de multimedia es obligatorio")
        @Pattern(regexp = "F|V", message = "El tipo debe ser F para foto o V para video")
        String tipo
) {
    public MultimediaRequestDTO {
        nombre = nombre == null ? null : nombre.trim().replaceAll("\\s+", " ");
        url = url == null ? null : url.trim();
    }
}
