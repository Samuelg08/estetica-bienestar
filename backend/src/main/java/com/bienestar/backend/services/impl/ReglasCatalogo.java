package com.bienestar.backend.services.impl;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

final class ReglasCatalogo {

    static final String MENSAJE_TERMINO_PROHIBIDO = "AURA solo admite servicios de estética y bienestar; no se permiten procedimientos médicos, clínicos o invasivos";

    private static final List<Pattern> TERMINOS_PROHIBIDOS = List.of(
            "botox", "toxina", "botulinic\\w*", "inyecc\\w*", "inyectab\\w*", "inyectar\\w*",
            "intraven\\w*", "intramuscular\\w*", "subcutane\\w*", "suero\\w*", "fisioterap\\w*",
            "clinic\\w*", "medic[oa]s?", "medicament\\w*", "farmac\\w*", "quirurg\\w*", "cirug\\w*",
            "bisturi\\w*", "anestes\\w*", "sutur\\w*", "diagnostic\\w*", "hialuronic\\w*",
            "relleno dermic\\w*", "mesoterap\\w*", "plasma rico", "hilos tensores", "liposucc\\w*",
            "receta medica", "terapia medica"
    ).stream().map(termino -> Pattern.compile("\\b" + termino + "\\b")).toList();

    private ReglasCatalogo() {
    }

    static String normalizarEspacios(String valor) {
        return valor == null ? null : valor.trim().replaceAll("\\s+", " ");
    }

    static String clave(String valor) {
        String sinTildes = Normalizer.normalize(normalizarEspacios(valor), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return sinTildes.toLowerCase(Locale.ROOT);
    }

    static Optional<String> terminoProhibido(String texto) {
        if (texto == null || texto.isBlank()) {
            return Optional.empty();
        }
        String normalizado = clave(texto);
        return TERMINOS_PROHIBIDOS.stream()
                .map(patron -> patron.matcher(normalizado))
                .filter(java.util.regex.Matcher::find)
                .map(java.util.regex.Matcher::group)
                .findFirst();
    }
}
