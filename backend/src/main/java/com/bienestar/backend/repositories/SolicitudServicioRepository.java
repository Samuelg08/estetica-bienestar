package com.bienestar.backend.repositories;

import com.bienestar.backend.entities.SolicitudServicio;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SolicitudServicioRepository extends JpaRepository<SolicitudServicio, String> {
    List<SolicitudServicio> findByClienteId(String clienteId);
    List<SolicitudServicio> findByProveedorId(String proveedorId);
    List<SolicitudServicio> findByProveedorIdOrderByFechaCreacionDesc(String proveedorId);
}
