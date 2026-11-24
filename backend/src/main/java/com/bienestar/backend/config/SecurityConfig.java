package com.bienestar.backend.config;

import java.io.IOException;
import java.time.Instant;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers(HttpMethod.POST,
                                "/api/auth/register",
                                "/api/auth/login",
                                "/api/v1/auth/recuperacion-password/solicitar",
                                "/api/v1/auth/recuperacion-password/restablecer").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/providers/profile/zones").permitAll()
                        .requestMatchers(
                                "/api/providers/profile",
                                "/api/providers/profile/**",
                                "/api/providers/availability",
                                "/api/providers/availability/**"
                        ).hasRole("PROVEEDOR")
                        .requestMatchers(HttpMethod.GET, "/api/providers", "/api/providers/*", "/api/services", "/api/catalog/**").hasAnyRole("CLIENTE", "PROVEEDOR")
                        .requestMatchers(HttpMethod.POST, "/api/solicitudes/disponibilidad").hasRole("PROVEEDOR")
                        .requestMatchers(HttpMethod.PATCH,
                                "/api/solicitudes/*/aceptar",
                                "/api/solicitudes/*/rechazar",
                                "/api/solicitudes/*/contrapropuesta").hasRole("PROVEEDOR")
                        .requestMatchers(HttpMethod.PATCH,
                                "/api/solicitudes/*/contrapropuesta/aceptar",
                                "/api/solicitudes/*/contrapropuesta/rechazar").hasRole("CLIENTE")
                        .requestMatchers(HttpMethod.PATCH, "/api/solicitudes/*/cancelar").hasAnyRole("CLIENTE", "PROVEEDOR")
                        .requestMatchers(HttpMethod.PATCH, "/api/solicitudes/*/completar").hasRole("PROVEEDOR")
                        .requestMatchers("/api/proveedor/solicitudes/**").hasRole("PROVEEDOR")
                        .requestMatchers(HttpMethod.PATCH,
                                "/api/solicitudes/*/aceptar",
                                "/api/solicitudes/*/rechazar",
                                "/api/solicitudes/*/cancelar",
                                "/api/solicitudes/*/completar").hasAnyRole("CLIENTE", "PROVEEDOR")
                        .requestMatchers(HttpMethod.PATCH, "/api/solicitudes/*/contrapropuesta").hasRole("PROVEEDOR")
                        .requestMatchers("/api/solicitudes/**").hasRole("CLIENTE")
                        .requestMatchers("/api/services", "/api/services/**", "/api/providers/**").hasRole("PROVEEDOR")
                        .requestMatchers("/api/clients/**").hasRole("CLIENTE")
                        .requestMatchers("/api/**").authenticated()
                        .anyRequest().permitAll()
                )
                .oauth2ResourceServer(resourceServer -> resourceServer
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter()))
                )
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint((request, response, exception) -> writeError(
                                response, 401, "Unauthorized",
                                "Debes iniciar sesión para acceder a este recurso"))
                        .accessDeniedHandler((request, response, exception) -> writeError(
                                response, 403, "Forbidden",
                                "No tienes permiso para realizar esta operación"))
                );
        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource(
            @Value("${app.cors.allowed-origin:http://localhost:5173}") String allowedOrigin
    ) {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOriginPatterns(List.of(
                "http://localhost:[*]",
                "http://127.0.0.1:[*]",
                "http://[::1]:[*]"
        ));
        configuration.setAllowedOrigins(List.of(
                allowedOrigin,
                "http://localhost:5173",
                "http://127.0.0.1:5173"
        ));
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS", "HEAD"));
        configuration.setAllowedHeaders(List.of("*"));
        configuration.setExposedHeaders(List.of("Authorization"));
        configuration.setAllowCredentials(false);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    private static JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter authoritiesConverter = new JwtGrantedAuthoritiesConverter();
        authoritiesConverter.setAuthoritiesClaimName("rol");
        authoritiesConverter.setAuthorityPrefix("ROLE_");

        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(authoritiesConverter);
        return converter;
    }

    private static void writeError(
            jakarta.servlet.http.HttpServletResponse response,
            int status,
            String error,
            String message
    ) throws IOException {
        response.setStatus(status);
        response.setCharacterEncoding("UTF-8");
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        String body = String.format(
                "{\"timestamp\":\"%s\",\"status\":%d,\"error\":\"%s\",\"message\":\"%s\"}",
                Instant.now(),
                status,
                error.replace("\"", "\\\""),
                message.replace("\"", "\\\"")
        );
        response.getWriter().write(body);
    }
}
