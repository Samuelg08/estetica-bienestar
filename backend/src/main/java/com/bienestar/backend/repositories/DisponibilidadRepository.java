package com.bienestar.backend.repositories;

import com.bienestar.backend.entities.Disponibilidad;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DisponibilidadRepository extends JpaRepository<Disponibilidad, String> {
    List<Disponibilidad> findByProveedorId(String proveedorId);

    Optional<Disponibilidad> findByIdAndProveedorId(String id, String proveedorId);
}
