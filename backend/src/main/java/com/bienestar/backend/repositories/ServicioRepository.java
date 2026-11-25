package com.bienestar.backend.repositories;
import com.bienestar.backend.entities.Servicio;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.Collection;
import java.util.List;

@Repository
public interface ServicioRepository extends JpaRepository<Servicio, String> {
    List<Servicio> findByProveedorId(String proveedorId);

    List<Servicio> findByProveedorIdInAndEstadoIn(Collection<String> proveedorIds, Collection<String> estados);

    @Query("""
            SELECT servicio FROM Servicio servicio
            WHERE servicio.estado IN ('ACTIVO', 'A')
              AND (:nombre IS NULL OR LOWER(servicio.nombre) LIKE LOWER(CONCAT('%', :nombre, '%')))
              AND (:categoria IS NULL OR servicio.categoria = :categoria)
            ORDER BY servicio.nombre
            """)
    List<Servicio> buscarActivos(@Param("nombre") String nombre, @Param("categoria") String categoria);
}
