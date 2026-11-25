package com.bienestar.backend.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FiltroSolicitudClienteDTO {

    @Pattern(regexp = "|Pendiente|Aceptada|Rechazada|Cancelada|Completada|Sugerida|Contrapropuesta", message = "El estado de filtro no es válido")
    private String estado;

    @Builder.Default
    @Min(value = 0, message = "La página no puede ser negativa")
    private int pagina = 0;

    @Builder.Default
    @Min(value = 1, message = "El tamaño de página debe ser al menos 1")
    @Max(value = 50, message = "El tamaño de página no puede superar 50")
    private int tamano = 10;

    @Builder.Default
    @Pattern(regexp = "fechaCreacion|fechaHoraInicio", message = "El orden debe ser fechaCreacion o fechaHoraInicio")
    private String orden = "fechaCreacion";

    @Builder.Default
    @Pattern(regexp = "(?i)asc|desc", message = "La dirección debe ser asc o desc")
    private String direccion = "desc";
}
