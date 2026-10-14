package com.bienestar.backend.services.impl;

import com.bienestar.backend.entities.ZonaAtencion;
import com.bienestar.backend.repositories.ZonaAtencionRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
public class ZonaAtencionSeeder implements ApplicationRunner {

    private final ZonaAtencionRepository zonaRepository;

    public ZonaAtencionSeeder(ZonaAtencionRepository zonaRepository) {
        this.zonaRepository = zonaRepository;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        Set<String> existentes = zonaRepository.findAll().stream()
                .map(ZonaAtencion::getNombre)
                .collect(Collectors.toSet());
        List<ZonaAtencion> faltantes = zonasPredeterminadas().stream()
                .filter(nombre -> !existentes.contains(nombre))
                .map(nombre -> ZonaAtencion.builder()
                        .id(UUID.randomUUID().toString())
                        .nombre(nombre)
                        .build())
                .toList();
        zonaRepository.saveAll(faltantes);
    }

    static List<String> zonasPredeterminadas() {
        return List.of(
                "Comuna 1", "Comuna 2", "Comuna 3", "Comuna 4", "Comuna 5", "Comuna 6",
                "Comuna 7", "Comuna 8", "Comuna 9", "Comuna 10", "Comuna 11", "Comuna 12",
                "Comuna 13", "Comuna 14", "Comuna 15", "Comuna 16", "Comuna 17", "Comuna 18",
                "Comuna 19", "Comuna 20", "Comuna 21", "Comuna 22", "Pance", "La Buitrera",
                "El Saladito", "Felidia", "Villacarmelo", "Los Andes", "Pichindé", "La Leonera",
                "La Castilla", "La Elvira", "La Paz", "El Hormiguero", "Navarro", "Golondrinas",
                "Montebello"
        );
    }
}
