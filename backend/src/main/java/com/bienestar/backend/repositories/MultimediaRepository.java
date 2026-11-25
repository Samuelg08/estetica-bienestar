package com.bienestar.backend.repositories;

import com.bienestar.backend.entities.Multimedia;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MultimediaRepository extends JpaRepository<Multimedia, String> {
    List<Multimedia> findByServicioIdOrderByOrdenAscNombreAsc(String servicioId);

    boolean existsByServicioIdAndUrl(String servicioId, String url);

    Optional<Multimedia> findByIdAndServicioId(String id, String servicioId);
}
