package com.bienestar.backend.repositories;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.bienestar.backend.entities.Usuario;


@Repository 
public interface IUsuarioRepository extends JpaRepository<Usuario, String> {

    Optional<Usuario> findByCorreoElectronico(String correoElectronico);

    boolean existsByCorreoElectronico(String correoElectronico);
}
