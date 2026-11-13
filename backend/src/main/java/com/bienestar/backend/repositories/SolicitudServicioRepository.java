package com.bienestar.backend.repositories;

import com.bienestar.backend.entities.SolicitudServicio;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

@Repository
public interface SolicitudServicioRepository extends JpaRepository<SolicitudServicio, String> {
    List<SolicitudServicio> findByClienteId(String clienteId);
    List<SolicitudServicio> findByProveedorId(String proveedorId);
    Page<SolicitudServicio> findByClienteId(String clienteId, Pageable pageable);
    Page<SolicitudServicio> findByClienteIdAndEstado(String clienteId, String estado, Pageable pageable);
    List<SolicitudServicio> findByProveedorIdOrderByFechaCreacionDesc(String proveedorId);
    boolean existsByProveedorIdAndEstadoInAndFechaHoraInicioLessThanAndFechaHoraFinGreaterThan(
            String proveedorId,
            Collection<String> estados,
            LocalDateTime fechaHoraFin,
            LocalDateTime fechaHoraInicio
    );
    boolean existsByProveedorIdAndEstadoInAndIdNotAndFechaHoraInicioLessThanAndFechaHoraFinGreaterThan(
            String proveedorId,
            Collection<String> estados,
            String id,
            LocalDateTime fechaHoraFin,
            LocalDateTime fechaHoraInicio
    );
    List<SolicitudServicio> findByProveedorIdAndEstadoInAndFechaHoraInicioBetween(
            String proveedorId,
            Collection<String> estados,
            LocalDateTime inicioDia,
            LocalDateTime finDia
    );
}
