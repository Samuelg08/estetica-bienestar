package com.bienestar.backend.repositories;

import com.bienestar.backend.entities.PerfilProveedor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface PerfilProveedorRepository extends JpaRepository<PerfilProveedor, String> {
    @Query("SELECT DISTINCT perfil FROM PerfilProveedor perfil LEFT JOIN FETCH perfil.zonasAtencion WHERE perfil.proveedorId IN :proveedorIds")
    List<PerfilProveedor> findAllWithZonasByProveedorIdIn(@Param("proveedorIds") Collection<String> proveedorIds);
}
