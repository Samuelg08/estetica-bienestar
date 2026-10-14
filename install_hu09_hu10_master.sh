#!/bin/bash
set -e
echo "Installing HU-09 and HU-10 Master Integration..."

mkdir -p backend/src/main/java/com/bienestar/backend/dto
mkdir -p backend/src/main/java/com/bienestar/backend/services/impl
mkdir -p backend/src/main/java/com/bienestar/backend/controllers
mkdir -p frontend/src/types
mkdir -p frontend/src/services
mkdir -p frontend/src/views

# 1. Backend DTOs
cat << 'EOT' > backend/src/main/java/com/bienestar/backend/dto/ProveedorDisponibleResponseDTO.java
package com.bienestar.backend.dto;
public record ProveedorDisponibleResponseDTO(String usuarioId, String nombreCompleto, String tituloProfesional, Integer aniosExperiencia, long serviciosActivos) {}
EOT

cat << 'EOT' > backend/src/main/java/com/bienestar/backend/dto/ServicioExploracionResponseDTO.java
package com.bienestar.backend.dto;
import java.math.BigDecimal;
public record ServicioExploracionResponseDTO(String id, String nombre, String categoria, String descripcion, Integer duracionMinutos, BigDecimal precio, String proveedorNombre, String proveedorTitulo) {}
EOT

cat << 'EOT' > backend/src/main/java/com/bienestar/backend/dto/DetalleServicioPublicoDTO.java
package com.bienestar.backend.dto;
import java.math.BigDecimal;
import java.util.List;
public record DetalleServicioPublicoDTO(
        String servicioId, String nombre, String categoria, String descripcion,
        Integer duracionMinutos, BigDecimal precio, String proveedorId,
        String proveedorNombre, String proveedorTitulo, Integer aniosExperiencia,
        String telefono, String descripcionProfesional, String especialidades,
        List<String> zonasCobertura) {}
EOT

# 2. Update ServicioRepository (Add buscarActivos)
cat << 'EOT' > backend/src/main/java/com/bienestar/backend/repositories/ServicioRepository.java
package com.bienestar.backend.repositories;
import com.bienestar.backend.entities.Servicio;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface ServicioRepository extends JpaRepository<Servicio, String> {
    List<Servicio> findByProveedorId(String proveedorId);

    @Query("""
            SELECT servicio FROM Servicio servicio
            WHERE servicio.estado = 'ACTIVO'
              AND (:nombre IS NULL OR LOWER(servicio.nombre) LIKE LOWER(CONCAT('%', :nombre, '%')))
              AND (:categoria IS NULL OR servicio.categoria = :categoria)
            ORDER BY servicio.nombre
            """)
    List<Servicio> buscarActivos(@Param("nombre") String nombre, @Param("categoria") String categoria);
}
EOT

# 3. Exploracion Service & Impl
cat << 'EOT' > backend/src/main/java/com/bienestar/backend/services/IExploracionService.java
package com.bienestar.backend.services;
import com.bienestar.backend.dto.DetalleServicioPublicoDTO;
import com.bienestar.backend.dto.ProveedorDisponibleResponseDTO;
import com.bienestar.backend.dto.ServicioExploracionResponseDTO;
import java.util.List;

public interface IExploracionService {
    List<ProveedorDisponibleResponseDTO> listarProveedoresDisponibles();
    List<ServicioExploracionResponseDTO> buscarServicios(String nombre, String categoria);
    DetalleServicioPublicoDTO obtenerDetalleServicio(String servicioId);
}
EOT

cat << 'EOT' > backend/src/main/java/com/bienestar/backend/services/impl/ExploracionServiceImpl.java
package com.bienestar.backend.services.impl;
import com.bienestar.backend.dto.DetalleServicioPublicoDTO;
import com.bienestar.backend.dto.ProveedorDisponibleResponseDTO;
import com.bienestar.backend.dto.ServicioExploracionResponseDTO;
import com.bienestar.backend.entities.PerfilProveedor;
import com.bienestar.backend.entities.Proveedor;
import com.bienestar.backend.entities.Servicio;
import com.bienestar.backend.entities.ZonaAtencion;
import com.bienestar.backend.repositories.PerfilProveedorRepository;
import com.bienestar.backend.repositories.ProveedorRepository;
import com.bienestar.backend.repositories.ServicioRepository;
import com.bienestar.backend.repositories.ZonaAtencionRepository;
import com.bienestar.backend.services.IExploracionService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ExploracionServiceImpl implements IExploracionService {
    private final ServicioRepository servicioRepository;
    private final ProveedorRepository proveedorRepository;
    private final PerfilProveedorRepository perfilProveedorRepository;
    private final ZonaAtencionRepository zonaAtencionRepository;

    public ExploracionServiceImpl(ServicioRepository servicioRepository, ProveedorRepository proveedorRepository, PerfilProveedorRepository perfilProveedorRepository, ZonaAtencionRepository zonaAtencionRepository) {
        this.servicioRepository = servicioRepository;
        this.proveedorRepository = proveedorRepository;
        this.perfilProveedorRepository = perfilProveedorRepository;
        this.zonaAtencionRepository = zonaAtencionRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProveedorDisponibleResponseDTO> listarProveedoresDisponibles() {
        List<Servicio> serviciosActivos = servicioRepository.buscarActivos(null, null);
        Map<String, Long> cantidad = serviciosActivos.stream().collect(Collectors.groupingBy(Servicio::getProveedorId, Collectors.counting()));
        return proveedorRepository.findAllById(cantidad.keySet()).stream()
                .sorted(Comparator.comparing(Proveedor::getNombreCompleto, String.CASE_INSENSITIVE_ORDER))
                .map(p -> new ProveedorDisponibleResponseDTO(p.getUsuarioId(), p.getNombreCompleto(), p.getTituloProfesional(), p.getAniosExperiencia(), cantidad.getOrDefault(p.getUsuarioId(), 0L)))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ServicioExploracionResponseDTO> buscarServicios(String nombre, String categoria) {
        List<Servicio> servicios = servicioRepository.buscarActivos(normalizar(nombre), normalizar(categoria));
        Set<String> proveedorIds = servicios.stream().map(Servicio::getProveedorId).collect(Collectors.toSet());
        Map<String, Proveedor> proveedores = proveedorRepository.findAllById(proveedorIds).stream().collect(Collectors.toMap(Proveedor::getUsuarioId, Function.identity()));
        return servicios.stream().map(s -> {
            Proveedor p = proveedores.get(s.getProveedorId());
            return new ServicioExploracionResponseDTO(s.getId(), s.getNombre(), s.getCategoria(), s.getDescripcion(), s.getDuracionMinutos(), s.getPrecio(), p == null ? "Proveedor" : p.getNombreCompleto(), p == null ? "" : p.getTituloProfesional());
        }).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public DetalleServicioPublicoDTO obtenerDetalleServicio(String servicioId) {
        Servicio servicio = servicioRepository.findById(servicioId)
                .filter(s -> "ACTIVO".equalsIgnoreCase(s.getEstado()))
                .orElseThrow(() -> new IllegalArgumentException("El servicio solicitado no existe o no está activo."));
        Proveedor proveedor = proveedorRepository.findById(servicio.getProveedorId())
                .orElseThrow(() -> new IllegalArgumentException("No se encontró la información del proveedor."));
        
        PerfilProveedor perfil = perfilProveedorRepository.findById(proveedor.getUsuarioId()).orElse(null);
        List<String> zonas = zonaAtencionRepository.findByProveedorIdOrderByZonaAsc(proveedor.getUsuarioId())
                .stream().map(ZonaAtencion::getZona).toList();

        return new DetalleServicioPublicoDTO(servicio.getId(), servicio.getNombre(), servicio.getCategoria(), servicio.getDescripcion(), servicio.getDuracionMinutos(), servicio.getPrecio(), proveedor.getUsuarioId(), proveedor.getNombreCompleto(), proveedor.getTituloProfesional(), proveedor.getAniosExperiencia(), proveedor.getTelefono(), perfil != null ? perfil.getDescripcionProfesional() : null, perfil != null ? perfil.getEspecialidades() : null, zonas);
    }

    private String normalizar(String valor) { return valor == null || valor.isBlank() ? null : valor.trim(); }
}
EOT

# 4. Exploracion Controller
cat << 'EOT' > backend/src/main/java/com/bienestar/backend/controllers/ExploracionController.java
package com.bienestar.backend.controllers;
import com.bienestar.backend.dto.DetalleServicioPublicoDTO;
import com.bienestar.backend.dto.ProveedorDisponibleResponseDTO;
import com.bienestar.backend.dto.ServicioExploracionResponseDTO;
import com.bienestar.backend.services.IExploracionService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;

@RestController
@RequestMapping("/api")
public class ExploracionController {
    private final IExploracionService exploracionService;
    public ExploracionController(IExploracionService exploracionService) { this.exploracionService = exploracionService; }

    @GetMapping("/providers")
    public ResponseEntity<List<ProveedorDisponibleResponseDTO>> listarProveedores() { return ResponseEntity.ok(exploracionService.listarProveedoresDisponibles()); }

    @GetMapping("/services")
    public ResponseEntity<List<ServicioExploracionResponseDTO>> buscarServicios(@RequestParam(required = false) String nombre, @RequestParam(required = false) String categoria) {
        return ResponseEntity.ok(exploracionService.buscarServicios(nombre, categoria));
    }

    @GetMapping("/catalog/services/{id}")
    public ResponseEntity<DetalleServicioPublicoDTO> obtenerDetalleServicio(@PathVariable String id) {
        return ResponseEntity.ok(exploracionService.obtenerDetalleServicio(id));
    }
}
EOT

# 5. SecurityConfig Update
cat << 'EOT' > backend/src/main/java/com/bienestar/backend/config/SecurityConfig.java
package com.bienestar.backend.config;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import java.io.IOException;
import java.time.Instant;
import java.util.List;

@Configuration
public class SecurityConfig {
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http.csrf(AbstractHttpConfigurer::disable)
            .cors(Customizer.withDefaults())
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(authorize -> authorize
                .requestMatchers(HttpMethod.POST, "/api/auth/register", "/api/auth/login").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/providers", "/api/services", "/api/catalog/**").hasRole("CLIENTE")
                .requestMatchers("/api/providers/**", "/api/services/**").hasRole("PROVEEDOR")
                .requestMatchers("/api/clients/**").hasRole("CLIENTE")
                .requestMatchers("/api/**").authenticated()
                .anyRequest().permitAll()
            )
            .oauth2ResourceServer(rs -> rs.jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter())))
            .exceptionHandling(exceptions -> exceptions
                .authenticationEntryPoint((req, res, ex) -> writeError(res, 401, "Unauthorized", "Debes iniciar sesión para acceder a este recurso"))
                .accessDeniedHandler((req, res, ex) -> writeError(res, 403, "Forbidden", "No tienes permiso para realizar esta operación")));
        return http.build();
    }
    @Bean
    public CorsConfigurationSource corsConfigurationSource(@Value("${app.cors.allowed-origin:http://localhost:5173}") String allowedOrigin) {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOriginPatterns(List.of("http://localhost:[*]", "http://127.0.0.1:[*]", "http://[::1]:[*]"));
        configuration.setAllowedOrigins(List.of(allowedOrigin, "http://localhost:5173", "http://127.0.0.1:5173"));
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS", "HEAD"));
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
    private static void writeError(jakarta.servlet.http.HttpServletResponse response, int status, String error, String message) throws IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        String body = String.format("{\"timestamp\":\"%s\",\"status\":%d,\"error\":\"%s\",\"message\":\"%s\"}", Instant.now(), status, error, message);
        response.getWriter().write(body);
    }
}
EOT

# 6. Frontend Types & API Services
cat << 'EOT' > frontend/src/types/exploracion.ts
export interface ProveedorDisponible { usuarioId: string; nombreCompleto: string; tituloProfesional: string; aniosExperiencia: number; serviciosActivos: number; }
export interface ServicioExploracion { id: string; nombre: string; categoria: string; descripcion: string | null; duracionMinutos: number; precio: number; proveedorNombre: string; proveedorTitulo: string; }
EOT

cat << 'EOT' > frontend/src/types/catalog.ts
export interface DetalleServicioPublico { servicioId: string; nombre: string; categoria: string; descripcion: string | null; duracionMinutos: number; precio: number; proveedorId: string; proveedorNombre: string; proveedorTitulo: string; aniosExperiencia: number; telefono: string; descripcionProfesional: string | null; especialidades: string | null; zonasCobertura: string[]; }
EOT

cat << 'EOT' > frontend/src/services/exploracion.ts
import type { ProveedorDisponible, ServicioExploracion } from '../types/exploracion';
const API_URL = import.meta.env.VITE_API_URL || (import.meta.env.DEV ? '/api' : 'http://localhost:8080/api');

async function leerRespuesta<T>(response: Response): Promise<T[]> {
    const payload = await response.json().catch(() => null);
    if (!response.ok) throw new Error(payload?.message || 'Error al cargar catálogo');
    return payload as T[];
}
export async function listarProveedoresDisponibles(token: string): Promise<ProveedorDisponible[]> {
    const res = await fetch(`${API_URL}/providers`, { headers: { Authorization: `Bearer ${token}` } });
    return leerRespuesta(res);
}
export async function buscarServicios(token: string, filtros: { nombre: string; categoria: string }): Promise<ServicioExploracion[]> {
    const params = new URLSearchParams();
    if (filtros.nombre.trim()) params.set('nombre', filtros.nombre.trim());
    if (filtros.categoria) params.set('categoria', filtros.categoria);
    const query = params.toString();
    const res = await fetch(`${API_URL}/services${query ? `?${query}` : ''}`, { headers: { Authorization: `Bearer ${token}` } });
    return leerRespuesta(res);
}
EOT

cat << 'EOT' > frontend/src/services/catalog.ts
import type { DetalleServicioPublico } from '../types/catalog';
const API_URL = import.meta.env.VITE_API_URL || (import.meta.env.DEV ? '/api' : 'http://localhost:8080/api');
export async function obtenerDetalleServicio(id: string, token: string): Promise<DetalleServicioPublico> {
    const response = await fetch(`${API_URL}/catalog/services/${id}`, { headers: { Authorization: `Bearer ${token}` } });
    if (!response.ok) throw new Error(`No fue posible cargar el detalle del servicio (${response.status}).`);
    return await response.json();
}
EOT

# 7. Svelte Views (ExploracionCatalogo + ServiceDetailView)
cat << 'EOT' > frontend/src/views/ExploracionCatalogo.svelte
<script lang="ts">
    import { onMount } from 'svelte';
    import { buscarServicios, listarProveedoresDisponibles } from '../services/exploracion';
    import type { ProveedorDisponible, ServicioExploracion } from '../types/exploracion';
    let { accessToken, onSeleccionarServicio } = $props<{ accessToken: string; onSeleccionarServicio?: (id: string) => void; }>();
    
    let nombre = $state(''); let categoria =$state('');
    let proveedores = $state<ProveedorDisponible[]>([]); let servicios =$state<ServicioExploracion[]>([]);
    let cargandoProveedores = $state(true); let buscando =$state(true);
    let errorProveedores = $state<string \vert{} null>(null); let errorBusqueda =$state<string | null>(null);
    const categorias = ['Masajes Corporales', 'Cuidado Facial', 'Manicura & Pedicura', 'Depilación', 'Terapias Holísticas'];
    const formatoPrecio = new Intl.NumberFormat('es-CO', { style: 'currency', currency: 'COP', maximumFractionDigits: 2 });

    onMount(() => { void cargarProveedores(); void buscar(); });
    async function cargarProveedores() {
        cargandoProveedores = true; errorProveedores = null;
        try { proveedores = await listarProveedoresDisponibles(accessToken); } catch (e) { errorProveedores = e instanceof Error ? e.message : 'Error'; } finally { cargandoProveedores = false; }
    }
    async function buscar(event?: SubmitEvent) {
        event?.preventDefault(); buscando = true; errorBusqueda = null;
        try { servicios = await buscarServicios(accessToken, { nombre, categoria }); } catch (e) { servicios = []; errorBusqueda = e instanceof Error ? e.message : 'Error'; } finally { buscando = false; }
    }
    async function limpiarBusqueda() { nombre = ''; categoria = ''; await buscar(); }
</script>
<div class="max-w-6xl mx-auto w-full px-4 sm:px-6 space-y-8">
    <section class="bg-white border border-[#D8CCC3] rounded-3xl shadow-[0_4px_25px_-4px_rgba(11,21,40,0.08)] p-7 sm:p-9">
        <header class="mb-6"><span class="text-[10px] font-extrabold uppercase tracking-widest text-[#B8785E]">Exploración • HU-09</span>
            <h1 class="font-editorial text-3xl font-extrabold text-[#0B1528] tracking-tight mt-2">Encuentra tu próximo servicio</h1>
        </header>
        <form onsubmit={buscar} class="grid grid-cols-1 md:grid-cols-[1fr_1fr_auto_auto] gap-3 items-end">
            <div><label class="block text-[11px] font-bold uppercase tracking-wider text-[#151C28] mb-1.5">Nombre del servicio</label>
                <input bind:value={nombre} class="w-full px-4 py-2.5 bg-[#FAF8F5] border border-[#E6DED8] rounded-xl text-sm focus:outline-none focus:ring-1 focus:ring-[#B8785E]" /></div>
            <div><label class="block text-[11px] font-bold uppercase tracking-wider text-[#151C28] mb-1.5">Categoría</label>
                <select bind:value={categoria} class="w-full px-4 py-2.5 bg-[#FAF8F5] border border-[#E6DED8] rounded-xl text-sm focus:outline-none focus:ring-1 focus:ring-[#B8785E]"><option value="">Todas</option>{#each categorias as c}<option value={c}>{c}</option>{/each}</select></div>
            <button type="submit" disabled={buscando} class="py-2.5 px-5 bg-[#0B1528] text-[#FAF8F5] font-bold rounded-xl text-sm">Buscar</button>
            <button type="button" onclick={limpiarBusqueda} class="py-2.5 px-5 bg-white border border-[#D8CCC3] text-[#0B1528] font-bold rounded-xl text-sm">Limpiar</button>
        </form>
        {#if errorBusqueda}<p class="mt-5 p-4 bg-[#FAF8F5] border border-[#B8785E] rounded-2xl text-sm text-[#0B1528]">{errorBusqueda}</p>
        {:else if buscando}<p class="mt-5 text-sm text-[#657082]">Buscando servicios…</p>
        {:else if servicios.length === 0}<div class="mt-5 p-5 bg-[#FAF8F5] border border-[#E6DED8] rounded-2xl"><p class="font-semibold text-[#0B1528]">No encontramos servicios.</p></div>
        {:else}
            <div class="grid grid-cols-1 lg:grid-cols-2 gap-4 mt-6">
                {#each servicios as servicio (servicio.id)}
                    <article class="border border-[#E6DED8] rounded-2xl p-5 bg-[#FAF8F5]/60 flex flex-col justify-between">
                        <div>
                            <div class="flex justify-between items-start gap-3">
                                <div><span class="text-[10px] font-bold uppercase text-[#B8785E]">{servicio.categoria}</span><h2 class="font-editorial text-xl font-bold text-[#0B1528] mt-1">{servicio.nombre}</h2></div>
                                <span class="font-bold text-[#0B1528]">{formatoPrecio.format(servicio.precio)}</span>
                            </div>
                            <p class="text-sm text-[#657082] mt-3">{servicio.descripcion || 'Sin descripción disponible.'}</p>
                            <p class="text-xs text-[#657082] mt-2">Ofrecido por {servicio.proveedorNombre}</p>
                        </div>
                        <div class="flex justify-between items-center mt-4 border-t border-[#E6DED8] pt-3">
                            <span class="text-xs font-medium text-[#657082]">⏱ {servicio.duracionMinutos} mins</span>
                            <button type="button" onclick={() => onSeleccionarServicio?.(servicio.id)} class="py-1.5 px-4 bg-[#0B1528] hover:bg-[#182A4A] text-white font-bold rounded-xl text-xs transition-colors">Ver detalle</button>
                        </div>
                    </article>
                {/each}
            </div>
        {/if}
    </section>
</div>
EOT

cat << 'EOT' > frontend/src/views/ServiceDetailView.svelte
<script lang="ts">
    import { onMount } from 'svelte';
    import { obtenerDetalleServicio } from '../services/catalog';
    import type { DetalleServicioPublico } from '../types/catalog';
    let { servicioId, accessToken, onVolver } = $props<{ servicioId: string; accessToken: string; onVolver: () => void; }>();
    
    let detalle = $state<DetalleServicioPublico | null>(null);
    let cargando = $state(true); let error =$state<string | null>(null);
    const formatoPrecio = new Intl.NumberFormat('es-CO', { style: 'currency', currency: 'COP', maximumFractionDigits: 0 });
    
    onMount(() => { void cargarDetalle(); });
    async function cargarDetalle() {
        cargando = true; error = null;
        try { detalle = await obtenerDetalleServicio(servicioId, accessToken); } catch (e) { error = e instanceof Error ? e.message : 'Error al cargar.'; } finally { cargando = false; }
    }
</script>
<div class="max-w-4xl mx-auto w-full px-4 sm:px-6 space-y-6">
    <button type="button" onclick={onVolver} class="inline-flex items-center gap-2 text-xs font-bold uppercase tracking-wider text-[#0B1528] hover:text-[#B8785E]">← Volver al catálogo</button>
    {#if error}<div class="p-6 bg-white border border-[#B8785E] rounded-3xl text-sm text-[#0B1528]">{error}</div>
    {:else if cargando}<div class="p-12 text-center text-sm text-[#657082]">Cargando información…</div>
    {:else if detalle}
        <article class="bg-white border border-[#D8CCC3] rounded-3xl shadow-[0_4px_25px_-4px_rgba(11,21,40,0.08)] p-7 sm:p-9 space-y-6">
            <header class="flex flex-wrap justify-between items-start gap-4 border-b border-[#E6DED8] pb-6">
                <div><span class="text-[10px] font-extrabold uppercase tracking-widest text-[#B8785E]">{detalle.categoria} • HU-10</span><h1 class="font-editorial text-3xl font-extrabold text-[#0B1528] mt-1">{detalle.nombre}</h1></div>
                <div class="text-right"><span class="text-xs uppercase text-[#657082] block font-semibold">Precio</span><span class="font-editorial text-2xl font-bold text-[#0B1528]">{formatoPrecio.format(detalle.precio)}</span></div>
            </header>
            <div class="grid grid-cols-1 md:grid-cols-2 gap-6">
                <div><h2 class="text-[11px] font-bold uppercase tracking-wider text-[#151C28] mb-2">Descripción del Servicio</h2><p class="text-sm text-[#657082] leading-relaxed">{detalle.descripcion || 'No hay descripción.'}</p><div class="mt-4 inline-block px-3 py-1.5 bg-[#FAF8F5] border border-[#E6DED8] rounded-xl text-xs font-semibold text-[#0B1528]">⏱ Duración: {detalle.duracionMinutos} mins</div></div>
                <div class="bg-[#FAF8F5] border border-[#E6DED8] rounded-2xl p-5 space-y-3">
                    <span class="text-[10px] font-bold uppercase tracking-wider text-[#B8785E]">Especialista a cargo</span>
                    <div><h3 class="font-editorial text-xl font-bold text-[#0B1528]">{detalle.proveedorNombre}</h3><p class="text-xs text-[#657082] font-medium">{detalle.proveedorTitulo} • {detalle.aniosExperiencia} años exp.</p></div>
                    {#if detalle.descripcionProfesional}<p class="text-xs text-[#657082] italic border-t border-[#E6DED8] pt-3">"{detalle.descripcionProfesional}"</p>{/if}
                    {#if detalle.especialidades}<div class="pt-2"><span class="text-[10px] font-bold uppercase tracking-wider text-[#151C28] block mb-1">Especialidades</span><p class="text-xs text-[#657082]">{detalle.especialidades}</p></div>{/if}
                    <div class="pt-2 border-t border-[#E6DED8]"><span class="text-[10px] font-bold uppercase tracking-wider text-[#151C28] block">Contacto</span><span class="text-xs font-semibold text-[#0B1528]">📞 {detalle.telefono}</span></div>
                </div>
            </div>
            <section class="border-t border-[#E6DED8] pt-6"><h2 class="text-[11px] font-bold uppercase tracking-wider text-[#151C28] mb-3">Zonas de Cobertura en Cali</h2>
                {#if detalle.zonasCobertura.length === 0}<p class="text-xs text-[#657082]">Sin zonas registradas.</p>
                {:else}<div class="flex flex-wrap gap-2">{#each detalle.zonasCobertura as zona}<span class="px-3 py-1 bg-white border border-[#D8CCC3] rounded-full text-xs font-medium text-[#0B1528]">📍 {zona}</span>{/each}</div>{/if}
            </section>
        </article>
    {/if}
</div>
EOT

# 8. Svelte App Component (Router Updates for Cliente)
cat << 'EOT' > frontend/src/App.svelte
<script lang="ts">
  import { onMount } from 'svelte';
  import LoginForm from './views/LoginForm.svelte';
  import RegistrationForm from './views/RegistrationForm.svelte';
  import ProviderProfileForm from './views/ProviderProfileForm.svelte';
  import ServiceForm from './views/ServiceForm.svelte';
  import ClientProfileView from './views/ClientProfileView.svelte';
  import ExploracionCatalogo from './views/ExploracionCatalogo.svelte';
  import ServiceDetailView from './views/ServiceDetailView.svelte';
  import { cerrarSesion, consultarSesion } from './services/auth';
  import type { AuthResponse, SesionActiva } from './types/auth';

  const SESSION_TOKEN_KEY = 'aura.auth.token';
  let vista: 'login' | 'registro' | 'perfil' | 'catalogo' = 'login';
  let vistaCliente: 'perfil' | 'catalogo' | 'detalle' = 'perfil';
  let servicioSeleccionadoId: string | null = null;
  
  let sesion: SesionActiva | null = null;
  let cargandoSesion = true; let cerrandoSesion = false; let mensajeError: string | null = null;

  onMount(() => {
    const token = sessionStorage.getItem(SESSION_TOKEN_KEY);
    if (!token) { cargandoSesion = false; return; }
    void consultarSesion(token).then((usuario) => {
        sesion = { accessToken: token, usuario };
        if (usuario.rol === 'PROVEEDOR') vista = 'perfil';
      }).catch(() => sessionStorage.removeItem(SESSION_TOKEN_KEY)).finally(() => cargandoSesion = false);
  });

  function iniciarSesion(session: AuthResponse) {
    sessionStorage.setItem(SESSION_TOKEN_KEY, session.accessToken);
    sesion = { accessToken: session.accessToken, usuario: { id: session.id, correo: session.correo, rol: session.rol } };
    if (session.rol === 'PROVEEDOR') vista = 'perfil';
    if (session.rol === 'CLIENTE') vistaCliente = 'perfil';
    mensajeError = null;
  }

  async function cerrarSesionActual() {
    if (!sesion || cerrandoSesion) return;
    cerrandoSesion = true; mensajeError = null;
    try {
      await cerrarSesion(sesion.accessToken); sessionStorage.removeItem(SESSION_TOKEN_KEY);
      sesion = null; vista = 'login'; servicioSeleccionadoId = null;
    } catch (e) { mensajeError = 'Error cerrando sesión.'; } finally { cerrandoSesion = false; }
  }
</script>

<div class="min-h-screen bg-[#FAF8F5] text-[#151C28] flex flex-col justify-between">
  <header class="bg-[#FAF8F5]/90 backdrop-blur-md border-b border-[#D8CCC3] sticky top-0 z-30">
    <div class="max-w-5xl mx-auto px-4 sm:px-6 min-h-20 py-3 flex flex-col sm:flex-row items-center justify-between gap-4">
      <div class="flex items-center gap-3">
        <div class="w-10 h-10 rounded-full bg-[#0B1528] flex items-center justify-center text-[#DF9E7B] shadow-sm"><svg class="w-5 h-5" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"><path stroke-linecap="round" stroke-linejoin="round" d="M12 3v1m0 16v1m9-9h-1M4 12H3m15.364 6.364l-.707-.707M6.343 6.343l-.707-.707m12.728 0l-.707.707M6.343 17.657l-.707.707M16 12a4 4 0 11-8 0 4 4 0 018 0z" /></svg></div>
        <div><span class="font-editorial text-2xl font-extrabold text-[#0B1528] block leading-none">AURA</span></div>
      </div>
      {#if sesion}
        <div class="flex flex-wrap items-center justify-center gap-2">
          {#if sesion.usuario.rol === 'PROVEEDOR'}
            <button type="button" onclick={() => (vista = 'perfil')} class={`text-[11px] font-bold uppercase px-3 py-2 rounded-full border ${vista === 'perfil' ? 'bg-[#0B1528] text-white border-[#0B1528]' : 'bg-white text-[#0B1528] border-[#E6DED8]'}`}>Perfil</button>
            <button type="button" onclick={() => (vista = 'catalogo')} class={`text-[11px] font-bold uppercase px-3 py-2 rounded-full border ${vista === 'catalogo' ? 'bg-[#0B1528] text-white border-[#0B1528]' : 'bg-white text-[#0B1528] border-[#E6DED8]'}`}>Catálogo</button>
          {:else}
            <button type="button" onclick={() => (vistaCliente = 'perfil')} class={`text-[11px] font-bold uppercase px-3 py-2 rounded-full border ${vistaCliente === 'perfil' ? 'bg-[#0B1528] text-white border-[#0B1528]' : 'bg-white text-[#0B1528] border-[#E6DED8]'}`}>Mi Perfil</button>
            <button type="button" onclick={() => { vistaCliente = 'catalogo'; servicioSeleccionadoId = null; }} class={`text-[11px] font-bold uppercase px-3 py-2 rounded-full border ${vistaCliente === 'catalogo' || vistaCliente === 'detalle' ? 'bg-[#0B1528] text-white border-[#0B1528]' : 'bg-white text-[#0B1528] border-[#E6DED8]'}`}>Explorar Servicios</button>
          {/if}
          <button type="button" onclick={cerrarSesionActual} disabled={cerrandoSesion} class="text-sm font-semibold text-[#0B1528] ml-2">{cerrandoSesion ? 'Cerrando…' : 'Cerrar sesión'}</button>
        </div>
      {:else}
        <nav class="flex gap-2"><button type="button" onclick={() => (vista = 'login')} class="text-[11px] font-bold uppercase px-3 py-2 rounded-full border bg-[#0B1528] text-white">Iniciar sesión</button></nav>
      {/if}
    </div>
  </header>
  <main class="flex-1 flex items-center justify-center py-8">
    {#if cargandoSesion}<p class="text-sm text-[#657082]">Verificando sesión…</p>
    {:else if sesion}
      <div class="w-full py-4">
        {#if sesion.usuario.rol === 'PROVEEDOR'}
          {#if vista === 'perfil'}<ProviderProfileForm accessToken={sesion.accessToken} />{:else}<ServiceForm accessToken={sesion.accessToken} />{/if}
        {:else}
          {#if vistaCliente === 'perfil'}<ClientProfileView accessToken={sesion.accessToken} />
          {:else if vistaCliente === 'catalogo'}<ExploracionCatalogo accessToken={sesion.accessToken} onSeleccionarServicio={(id) => { servicioSeleccionadoId = id; vistaCliente = 'detalle'; }} />
          {:else if vistaCliente === 'detalle' && servicioSeleccionadoId}<ServiceDetailView servicioId={servicioSeleccionadoId} accessToken={sesion.accessToken} onVolver={() => (vistaCliente = 'catalogo')} />{/if}
        {/if}
      </div>
    {:else if vista === 'login'}<LoginForm onSuccess={iniciarSesion} />
    {:else}<RegistrationForm />{/if}
  </main>
</div>
EOT
echo "Integration Completed!"
