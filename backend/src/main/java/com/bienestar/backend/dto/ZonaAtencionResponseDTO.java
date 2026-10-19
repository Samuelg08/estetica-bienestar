package com.bienestar.backend.dto;

import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class ZonaAtencionResponseDTO {
    String id;
    String nombre;
}
