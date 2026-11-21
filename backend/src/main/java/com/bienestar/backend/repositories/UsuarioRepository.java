package com.bienestar.backend.repositories;

import com.bienestar.backend.entities.Usuario;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UsuarioRepository extends JpaRepository<Usuario, String> {
    boolean existsByCorreo(String correo);

    Optional<Usuario> findByCorreo(String correo);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT usuario FROM Usuario usuario WHERE usuario.id = :id")
    Optional<Usuario> findByIdForUpdate(@Param("id") String id);

    @Modifying
    @Query("UPDATE Usuario usuario SET usuario.versionSesion = usuario.versionSesion + 1 WHERE usuario.id = :id")
    int incrementarVersionSesion(@Param("id") String id);
}
