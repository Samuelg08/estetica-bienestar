package com.bienestar.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record ReordenarMultimediaRequestDTO(
        @NotEmpty(message = "Envía el orden de los recursos")
        List<@NotBlank(message = "Los identificadores no pueden estar vacíos") String> ids
) {
}
