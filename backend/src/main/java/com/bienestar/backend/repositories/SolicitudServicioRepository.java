package com.bienestar.backend.repositories;

import com.bienestar.backend.entities.SolicitudServicio;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface SolicitudServicioRepository extends JpaRepository<SolicitudServicio, String> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT solicitud FROM SolicitudServicio solicitud WHERE solicitud.id = :id")
    Optional<SolicitudServicio> findByIdForUpdate(@Param("id") String id);

    List<SolicitudServicio> findByClienteId(String clienteId);
    List<SolicitudServicio> findByProveedorId(String proveedorId);
    Page<SolicitudServicio> findByClienteId(String clienteId, Pageable pageable);
    Page<SolicitudServicio> findByClienteIdAndEstado(String clienteId, String estado, Pageable pageable);
    @Query("SELECT solicitud FROM SolicitudServicio solicitud WHERE solicitud.proveedorId = :proveedorId AND solicitud.estado = 'Aceptada' AND (:inicio IS NULL OR solicitud.fechaHoraInicio >= :inicio) AND (:fin IS NULL OR solicitud.fechaHoraInicio < :fin) ORDER BY solicitud.fechaHoraInicio ASC")
    Page<SolicitudServicio> buscarAgendaProveedor(@Param("proveedorId") String proveedorId, @Param("inicio") LocalDateTime inicio, @Param("fin") LocalDateTime fin, Pageable pageable);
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
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<SolicitudServicio> findByProveedorIdAndEstadoInAndIdNotAndFechaHoraInicioLessThanAndFechaHoraFinGreaterThan(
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

    long countByClienteIdAndEstado(String clienteId, String estado);

    boolean existsByClienteIdAndEstadoInAndFechaHoraInicioLessThanAndFechaHoraFinGreaterThan(
            String clienteId,
            Collection<String> estados,
            LocalDateTime fechaHoraFin,
            LocalDateTime fechaHoraInicio
    );

    List<SolicitudServicio> findByProveedorIdAndEstadoInAndFechaHoraInicioLessThanAndFechaHoraFinGreaterThan(
            String proveedorId,
            Collection<String> estados,
            LocalDateTime finVentana,
            LocalDateTime inicioVentana
    );
}
