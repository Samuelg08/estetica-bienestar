package com.bienestar.backend.dto;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

public final class CategoriasServicio {

    public static final String REGEX = "Masajes Corporales|Cuidado Facial|Manicura & Pedicura|Depilación|Terapias Holísticas";

    public static final List<String> TODAS = List.of(
            "Masajes Corporales",
            "Cuidado Facial",
            "Manicura & Pedicura",
            "Depilación",
            "Terapias Holísticas"
    );

    private CategoriasServicio() {
    }

    public static Optional<String> canonica(String valor) {
        if (valor == null || valor.isBlank()) {
            return Optional.empty();
        }
        String clave = clave(valor);
        return TODAS.stream().filter(categoria -> clave(categoria).equals(clave)).findFirst();
    }

    private static String clave(String valor) {
        return Normalizer.normalize(valor.trim().replaceAll("\\s+", " "), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT);
    }
}
