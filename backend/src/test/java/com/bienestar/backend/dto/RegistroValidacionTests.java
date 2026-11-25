package com.bienestar.backend.dto;

import com.bienestar.backend.entities.RolUsuario;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RegistroValidacionTests {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void aceptaUnRegistroValidoConTelefonoInternacional() {
        assertTrue(validator.validate(registroValido()).isEmpty());
    }

    @Test
    void rechazaNombresSoloNumerosOSimbolos() {
        RegistroUsuarioRequestDTO request = registroValido();
        request.setNombre("12345");
        request.setApellido("@@@");

        assertEquals(Set.of("nombre", "apellido"), camposInvalidos(request));
    }

    @Test
    void rechazaTelefonosConPocosDigitosOSoloSimbolos() {
        RegistroUsuarioRequestDTO request = registroValido();
        request.setTelefono("ab");
        assertEquals(Set.of("telefono"), camposInvalidos(request));

        request.setTelefono("-------");
        assertEquals(Set.of("telefono"), camposInvalidos(request));

        request.setTelefono("12");
        assertEquals(Set.of("telefono"), camposInvalidos(request));
    }

    @Test
    void rechazaCorreoSinDominioConPunto() {
        RegistroUsuarioRequestDTO request = registroValido();
        request.setCorreo("prueba@localhost");

        assertEquals(Set.of("correo"), camposInvalidos(request));
    }

    @Test
    void rechazaContrasenasConEspaciosOTriviales() {
        RegistroUsuarioRequestDTO request = registroValido();
        request.setContrasena("       a1");
        assertEquals(Set.of("contrasena"), camposInvalidos(request));

        request.setContrasena("1234567a");
        assertEquals(Set.of("contrasena"), camposInvalidos(request));
    }

    private Set<String> camposInvalidos(RegistroUsuarioRequestDTO request) {
        return validator.validate(request).stream()
                .map(ConstraintViolation::getPropertyPath)
                .map(Object::toString)
                .collect(Collectors.toSet());
    }

    private static RegistroUsuarioRequestDTO registroValido() {
        RegistroUsuarioRequestDTO request = new RegistroUsuarioRequestDTO();
        request.setCorreo("ana.perez@example.com");
        request.setContrasena("ClaveSegura1");
        request.setRol(RolUsuario.CLIENTE);
        request.setNombre("María José");
        request.setApellido("O'Neil-Pérez");
        request.setTelefono("+57 300 123 4567");
        request.setDireccionPrincipal("Calle 5 # 38-20");
        return request;
    }
}
