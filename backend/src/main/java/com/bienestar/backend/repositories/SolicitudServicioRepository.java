package com.bienestar.backend.repositories;

import com.bienestar.backend.entities.SolicitudServicio;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface SolicitudServicioRepository extends JpaRepository<SolicitudServicio, String> {
    @Query(value = "SELECT * FROM solicitudes_servicio WHERE id = :id FOR UPDATE", nativeQuery = true)
    Optional<SolicitudServicio> findByIdForUpdate(@Param("id") String id);

    List<SolicitudServicio> findByClienteId(String clienteId);

    boolean existsByClienteIdAndServicioId(String clienteId, String servicioId);

    @Query("""
            SELECT solicitud FROM SolicitudServicio solicitud
            WHERE solicitud.proveedorId = :proveedorId
              AND solicitud.estado = 'Sugerida'
              AND solicitud.fechaContrapropuestaInicio > :ahora
              AND solicitud.fechaContrapropuestaInicio < :hasta
              AND solicitud.fechaContrapropuestaFin > :desde
            """)
    List<SolicitudServicio> buscarContrapropuestasVigentes(
            @Param("proveedorId") String proveedorId,
            @Param("desde") LocalDateTime desde,
            @Param("hasta") LocalDateTime hasta,
            @Param("ahora") LocalDateTime ahora
    );

    boolean existsByClienteIdAndProveedorIdAndEstado(String clienteId, String proveedorId, String estado);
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
    @Query(value = """
            SELECT * FROM solicitudes_servicio
            WHERE proveedor_id = :proveedorId
              AND estado IN (:estados)
              AND id <> :id
              AND fecha_hora_inicio < :fechaHoraFin
              AND fecha_hora_fin > :fechaHoraInicio
            FOR UPDATE
            """, nativeQuery = true)
    List<SolicitudServicio> findByProveedorIdAndEstadoInAndIdNotAndFechaHoraInicioLessThanAndFechaHoraFinGreaterThan(
            @Param("proveedorId") String proveedorId,
            @Param("estados") Collection<String> estados,
            @Param("id") String id,
            @Param("fechaHoraFin") LocalDateTime fechaHoraFin,
            @Param("fechaHoraInicio") LocalDateTime fechaHoraInicio
    );
    List<SolicitudServicio> findByProveedorIdAndEstadoInAndFechaHoraInicioBetween(
            String proveedorId,
            Collection<String> estados,
            LocalDateTime inicioDia,
            LocalDateTime finDia
    );
}
