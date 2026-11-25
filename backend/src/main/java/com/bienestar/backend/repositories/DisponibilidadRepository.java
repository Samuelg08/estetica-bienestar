package com.bienestar.backend.repositories;

import com.bienestar.backend.entities.Disponibilidad;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface DisponibilidadRepository extends JpaRepository<Disponibilidad, String> {
    List<Disponibilidad> findByProveedorId(String proveedorId);
    List<Disponibilidad> findByProveedorIdAndTipo(String proveedorId, String tipo);

    boolean existsByProveedorIdAndTipo(String proveedorId, String tipo);

    @org.springframework.data.jpa.repository.Query("SELECT DISTINCT disponibilidad.proveedorId FROM Disponibilidad disponibilidad WHERE disponibilidad.tipo = 'D' AND disponibilidad.proveedorId IN :proveedorIds")
    List<String> proveedoresConHorario(@org.springframework.data.repository.query.Param("proveedorIds") java.util.Collection<String> proveedorIds);
    List<Disponibilidad> findByProveedorIdAndTipoAndDiaSemana(String proveedorId, String tipo, String diaSemana);
    boolean existsByProveedorIdAndTipoAndFechaInicioLessThanEqualAndFechaFinGreaterThanEqual(
            String proveedorId, String tipo, LocalDate fechaFin, LocalDate fechaInicio);
    java.util.Optional<com.bienestar.backend.entities.Disponibilidad> findByIdAndProveedorId(String id, String proveedorId);
}
