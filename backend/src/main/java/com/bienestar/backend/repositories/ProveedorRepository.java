package com.bienestar.backend.repositories;

import com.bienestar.backend.entities.Proveedor;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProveedorRepository extends JpaRepository<Proveedor, String> {
    @Query("SELECT DISTINCT proveedor FROM Proveedor proveedor LEFT JOIN FETCH proveedor.usuario")
    List<Proveedor> findAllConUsuario();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT proveedor FROM Proveedor proveedor WHERE proveedor.usuarioId = :proveedorId")
    Optional<Proveedor> bloquearPorId(@Param("proveedorId") String proveedorId);
}
