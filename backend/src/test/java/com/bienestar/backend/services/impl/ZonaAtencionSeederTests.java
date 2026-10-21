package com.bienestar.backend.services.impl;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ZonaAtencionSeederTests {

    @Test
    void incluyeLas22ComunasYLos15CorregimientosSolicitados() {
        List<String> zonas = ZonaAtencionSeeder.zonasPredeterminadas();

        assertEquals(37, zonas.size());
        assertEquals(37, new HashSet<>(zonas).size());
        for (int numero = 1; numero <= 22; numero++) {
            assertTrue(zonas.contains("Comuna " + numero));
        }
        assertTrue(zonas.indexOf("Comuna 2") < zonas.indexOf("Comuna 10"));
        assertEquals(22, zonas.indexOf("Pance"));
        assertTrue(zonas.containsAll(List.of(
                "Pance", "La Buitrera", "El Saladito", "Felidia", "Villacarmelo", "Los Andes",
                "Pichindé", "La Leonera", "La Castilla", "La Elvira", "La Paz", "El Hormiguero",
                "Navarro", "Golondrinas", "Montebello"
        )));
    }
}
