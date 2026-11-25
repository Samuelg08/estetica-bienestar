package com.bienestar.backend.repositories;

import com.bienestar.backend.entities.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UsuarioRepository extends JpaRepository<Usuario, String> {
    boolean existsByCorreo(String correo);

    Optional<Usuario> findByCorreo(String correo);

    @Query(value = "SELECT * FROM usuarios WHERE id = :id FOR UPDATE", nativeQuery = true)
    Optional<Usuario> findByIdForUpdate(@Param("id") String id);

    @Modifying
    @Query("UPDATE Usuario usuario SET usuario.versionSesion = usuario.versionSesion + 1 WHERE usuario.id = :id")
    int incrementarVersionSesion(@Param("id") String id);
}
