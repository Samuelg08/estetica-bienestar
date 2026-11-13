package com.bienestar.backend.repositories;

import com.bienestar.backend.entities.Insumo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface InsumoRepository extends JpaRepository<Insumo, String> {
    List<Insumo> findByServicioIdOrderByNombreAsc(String servicioId);

    boolean existsByServicioIdAndNombreIgnoreCase(String servicioId, String nombre);

    Optional<Insumo> findByIdAndServicioId(String id, String servicioId);
}
