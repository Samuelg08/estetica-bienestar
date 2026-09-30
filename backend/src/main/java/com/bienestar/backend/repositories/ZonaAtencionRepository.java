package com.bienestar.backend.repositories;

import com.bienestar.backend.entities.ZonaAtencion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ZonaAtencionRepository extends JpaRepository<ZonaAtencion, String> {
    List<ZonaAtencion> findByProveedorIdOrderByZonaAsc(String proveedorId);
    void deleteByProveedorId(String proveedorId);
}
