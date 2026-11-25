package com.bienestar.backend.repositories;

import com.bienestar.backend.entities.Proveedor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ProveedorRepository extends JpaRepository<Proveedor, String> {
    @Query(value = "SELECT * FROM proveedores WHERE usuario_id = :proveedorId FOR UPDATE", nativeQuery = true)
    Optional<Proveedor> bloquearPorId(@Param("proveedorId") String proveedorId);
}
