package com.bienestar.backend.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ServicioRequestDTO {

    @NotBlank(message = "El nombre del servicio es obligatorio")
    @Size(min = 3, max = 80, message = "El nombre debe tener entre 3 y 80 caracteres")
    @Pattern(regexp = ValidationPatterns.TEXTO_CON_LETRAS, message = "El nombre debe contener letras")
    private String nombre;

    @NotBlank(message = "La categoría es obligatoria")
    @Pattern(
            regexp = "Masajes Corporales|Cuidado Facial|Manicura & Pedicura|Depilación|Terapias Holísticas",
            message = "La categoría debe corresponder a una opción permitida de estética y bienestar"
    )
    private String categoria;

    @NotBlank(message = "La descripción es obligatoria")
    @Size(min = 20, max = 200, message = "La descripción debe tener entre 20 y 200 caracteres")
    private String descripcion;

    @NotNull(message = "La duración es obligatoria")
    @Min(value = 30, message = "La duración mínima es de 30 minutos")
    @Max(value = 360, message = "La duración máxima es de 360 minutos")
    private Integer duracionMinutos;

    @NotNull(message = "El precio es obligatorio")
    @DecimalMin(value = "10000", message = "El precio mínimo es de $10.000 COP")
    @DecimalMax(value = "5000000", message = "El precio máximo es de $5.000.000 COP")
    private BigDecimal precio;

    @NotBlank(message = "El estado es obligatorio")
    @Pattern(regexp = "ACTIVO|INACTIVO", message = "El estado debe ser ACTIVO o INACTIVO")
    private String estado;

    private String proveedorId;

    public void setNombre(String nombre) {
        this.nombre = nombre == null ? null : nombre.trim().replaceAll("\\s+", " ");
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion == null ? null : descripcion.trim();
    }

    @AssertTrue(message = "La duración debe ser múltiplo de 30 minutos (30, 60, 90…)")
    public boolean isDuracionMinutosMultiploDe30() {
        return duracionMinutos == null || duracionMinutos % 30 == 0;
    }

    @AssertTrue(message = "El precio debe ser un valor entero en pesos, sin centavos")
    public boolean isPrecioSinCentavos() {
        return precio == null || precio.stripTrailingZeros().scale() <= 0;
    }
}
