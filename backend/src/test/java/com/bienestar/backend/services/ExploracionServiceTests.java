package com.bienestar.backend.services;

import com.bienestar.backend.dto.DetalleProveedorPublicoDTO;
import com.bienestar.backend.dto.DetalleServicioPublicoDTO;
import com.bienestar.backend.entities.Insumo;
import com.bienestar.backend.entities.Multimedia;
import com.bienestar.backend.entities.PerfilProveedor;
import com.bienestar.backend.entities.Proveedor;
import com.bienestar.backend.entities.Servicio;
import com.bienestar.backend.entities.ZonaAtencion;
import com.bienestar.backend.repositories.InsumoRepository;
import com.bienestar.backend.repositories.MultimediaRepository;
import com.bienestar.backend.repositories.PerfilProveedorRepository;
import com.bienestar.backend.repositories.ProveedorRepository;
import com.bienestar.backend.repositories.ServicioRepository;
import com.bienestar.backend.repositories.SolicitudServicioRepository;
import com.bienestar.backend.services.impl.ExploracionServiceImpl;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ExploracionServiceTests {

    private ServicioRepository servicioRepository;
    private ProveedorRepository proveedorRepository;
    private PerfilProveedorRepository perfilProveedorRepository;
    private MultimediaRepository multimediaRepository;
    private InsumoRepository insumoRepository;
    private SolicitudServicioRepository solicitudServicioRepository;
    private com.bienestar.backend.repositories.DisponibilidadRepository disponibilidadRepository;
    private ExploracionServiceImpl exploracionService;

    @BeforeEach
    void setUp() {
        servicioRepository = mock(ServicioRepository.class);
        proveedorRepository = mock(ProveedorRepository.class);
        perfilProveedorRepository = mock(PerfilProveedorRepository.class);
        multimediaRepository = mock(MultimediaRepository.class);
        insumoRepository = mock(InsumoRepository.class);
        solicitudServicioRepository = mock(SolicitudServicioRepository.class);
        disponibilidadRepository = mock(com.bienestar.backend.repositories.DisponibilidadRepository.class);
        exploracionService = new ExploracionServiceImpl(
                servicioRepository,
                proveedorRepository,
                perfilProveedorRepository,
                multimediaRepository,
                insumoRepository,
                solicitudServicioRepository,
                disponibilidadRepository
        );
        when(disponibilidadRepository.existsByProveedorIdAndTipo(org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.eq("D"))).thenReturn(true);
    }

    @Test
    void obtenerPerfilProveedorConZonasYCatalogoActivo() {
        Proveedor proveedor = Proveedor.builder()
                .usuarioId("prov-1")
                .nombreCompleto("Laura Gómez")
                .tituloProfesional("Cosmetóloga integral")
                .aniosExperiencia(8)
                .telefono("3105551122")
                .build();

        PerfilProveedor perfil = PerfilProveedor.builder()
                .proveedorId("prov-1")
                .descripcionProfesional("Especialista certificada en estética facial y corporal")
                .especialidades("Drenaje, limpieza profunda")
                .zonasAtencion(Set.of(
                        new ZonaAtencion("z1", "Ciudad Jardín"),
                        new ZonaAtencion("z2", "Granada")
                ))
                .build();

        Servicio activo = Servicio.builder()
                .id("serv-1")
                .proveedorId("prov-1")
                .nombre("Masaje relajante")
                .categoria("Masajes Corporales")
                .descripcion("Sesión completa")
                .duracionMinutos(60)
                .precio(new BigDecimal("95000.00"))
                .estado("ACTIVO")
                .build();

        Servicio inactivo = Servicio.builder()
                .id("serv-2")
                .proveedorId("prov-1")
                .nombre("Servicio oculto")
                .categoria("Cuidado Facial")
                .descripcion("No disponible")
                .duracionMinutos(45)
                .precio(new BigDecimal("80000.00"))
                .estado("INACTIVO")
                .build();

        when(proveedorRepository.findById("prov-1")).thenReturn(Optional.of(proveedor));
        when(perfilProveedorRepository.findById("prov-1")).thenReturn(Optional.of(perfil));
        when(servicioRepository.findByProveedorId("prov-1")).thenReturn(List.of(inactivo, activo));

        DetalleProveedorPublicoDTO resultado = exploracionService.obtenerPerfilProveedor("prov-1");

        assertNotNull(resultado);
        assertEquals("prov-1", resultado.proveedorId());
        assertEquals("Laura Gómez", resultado.nombreCompleto());
        assertEquals("Cosmetóloga integral", resultado.tituloProfesional());
        assertEquals(8, resultado.aniosExperiencia());
        assertEquals("Especialista certificada en estética facial y corporal", resultado.descripcionProfesional());
        assertEquals("Drenaje, limpieza profunda", resultado.especialidades());
        assertEquals(List.of("Ciudad Jardín", "Granada"), resultado.zonasCobertura());
        assertEquals(1, resultado.catalogoDisponible().size());
        assertEquals("serv-1", resultado.catalogoDisponible().get(0).id());
    }

    @Test
    void obtenerPerfilProveedorSinZonasEnPerfilNoUsaZonaLegadaDeProveedor() {
        Proveedor proveedor = Proveedor.builder()
                .usuarioId("prov-e2")
                .nombreCompleto("Proveedor QA E2")
                .tituloProfesional("Proveedor de prueba QA")
                .aniosExperiencia(0)
                .telefono("3000000000")
                .build();

        PerfilProveedor perfilSinZonas = PerfilProveedor.builder()
                .proveedorId("prov-e2")
                .descripcionProfesional("Perfil QA para ejecutar E2; retirar cobertura tras el alta.")
                .zonasAtencion(Set.of())
                .build();

        Servicio activo = Servicio.builder()
                .id("serv-e2")
                .proveedorId("prov-e2")
                .nombre("QA E2 Masaje")
                .categoria("Masajes Corporales")
                .descripcion("Servicio de prueba QA para validar perfil sin zonas registradas.")
                .duracionMinutos(60)
                .precio(new BigDecimal("95000.00"))
                .estado("ACTIVO")
                .build();

        when(proveedorRepository.findById("prov-e2")).thenReturn(Optional.of(proveedor));
        when(perfilProveedorRepository.findById("prov-e2")).thenReturn(Optional.of(perfilSinZonas));
        when(servicioRepository.findByProveedorId("prov-e2")).thenReturn(List.of(activo));

        DetalleProveedorPublicoDTO resultado = exploracionService.obtenerPerfilProveedor("prov-e2");

        assertTrue(resultado.zonasCobertura().isEmpty());
        assertEquals(1, resultado.catalogoDisponible().size());
        assertTrue(resultado.catalogoDisponible().get(0).zonasCobertura().isEmpty());
    }

    @Test
    void obtenerPerfilProveedorInexistenteLanzaEntityNotFound() {
        when(proveedorRepository.findById("no-existe")).thenReturn(Optional.empty());

        EntityNotFoundException ex = assertThrows(
                EntityNotFoundException.class,
                () -> exploracionService.obtenerPerfilProveedor("no-existe")
        );
        assertEquals("El proveedor solicitado no fue encontrado.", ex.getMessage());

        assertThrows(
                EntityNotFoundException.class,
                () -> exploracionService.obtenerPerfilProveedor("   ")
        );
        assertThrows(
                EntityNotFoundException.class,
                () -> exploracionService.obtenerPerfilProveedor(null)
        );
    }

    @Test
    void obtenerPerfilProveedorOrdenaZonasPredeterminadasNaturalmente() {
        Proveedor proveedor = Proveedor.builder()
                .usuarioId("prov-orden")
                .nombreCompleto("Samuel Gallego")
                .tituloProfesional("Especialista")
                .aniosExperiencia(5)
                .telefono("3100000000")
                .build();

        PerfilProveedor perfil = PerfilProveedor.builder()
                .proveedorId("prov-orden")
                .zonasAtencion(Set.of(
                        new ZonaAtencion("z11", "Comuna 11"),
                        new ZonaAtencion("z2", "Comuna 2"),
                        new ZonaAtencion("zc", "La Castilla")
                ))
                .build();

        when(proveedorRepository.findById("prov-orden")).thenReturn(Optional.of(proveedor));
        when(perfilProveedorRepository.findById("prov-orden")).thenReturn(Optional.of(perfil));
        when(servicioRepository.findByProveedorId("prov-orden")).thenReturn(List.of());

        DetalleProveedorPublicoDTO resultado = exploracionService.obtenerPerfilProveedor("prov-orden");
        assertEquals(List.of("Comuna 2", "Comuna 11", "La Castilla"), resultado.zonasCobertura());
    }

    @Test
    void obtenerDetalleServicioIncluyeMultimediaEInsumosCuandoExisten() {
        Proveedor proveedor = Proveedor.builder()
                .usuarioId("prov-1")
                .nombreCompleto("Samuel Gallego")
                .tituloProfesional("Ingeniero en masajes")
                .aniosExperiencia(10)
                .telefono("312321")
                .build();

        PerfilProveedor perfil = PerfilProveedor.builder()
                .proveedorId("prov-1")
                .descripcionProfesional("Ingeniero")
                .zonasAtencion(Set.of(new ZonaAtencion("z1", "El Peñón")))
                .build();

        Servicio servicio = Servicio.builder()
                .id("serv-e4")
                .proveedorId("prov-1")
                .nombre("QA E4 Masaje")
                .categoria("Masajes Corporales")
                .descripcion("Servicio de prueba E4 con galería e insumos asociados.")
                .duracionMinutos(60)
                .precio(new BigDecimal("95000.00"))
                .estado("ACTIVO")
                .build();

        when(servicioRepository.findById("serv-e4")).thenReturn(Optional.of(servicio));
        when(proveedorRepository.findById("prov-1")).thenReturn(Optional.of(proveedor));
        when(perfilProveedorRepository.findById("prov-1")).thenReturn(Optional.of(perfil));
        when(multimediaRepository.findByServicioIdOrderByOrdenAscNombreAsc("serv-e4")).thenReturn(List.of(
                Multimedia.builder().id("m1").nombre("Aceite").url("https://ejemplo.com/aceite.jpg").tipo("F").servicioId("serv-e4").build(),
                Multimedia.builder().id("m2").nombre("Técnica").url("https://ejemplo.com/video.mp4").tipo("V").servicioId("serv-e4").build()
        ));
        when(insumoRepository.findByServicioIdOrderByNombreAsc("serv-e4")).thenReturn(List.of(
                Insumo.builder().id("i1").nombre("Aceite 3").servicioId("serv-e4").build()
        ));

        DetalleServicioPublicoDTO detalle = exploracionService.obtenerDetalleServicio("serv-e4");

        assertEquals("serv-e4", detalle.id());
        assertEquals("serv-e4", detalle.servicioId());
        assertEquals("QA E4 Masaje", detalle.nombre());
        assertEquals(2, detalle.multimedia().size());
        assertEquals("Aceite", detalle.multimedia().get(0).nombre());
        assertEquals("F", detalle.multimedia().get(0).tipo());
        assertEquals(1, detalle.insumos().size());
        assertEquals("Aceite 3", detalle.insumos().get(0).nombre());
    }

    @Test
    void obtenerDetalleServicioSinMultimediaNiInsumosRetornaListasVacias() {
        Proveedor proveedor = Proveedor.builder()
                .usuarioId("prov-1")
                .nombreCompleto("Samuel Gallego")
                .tituloProfesional("Especialista")
                .aniosExperiencia(3)
                .telefono("3001234567")
                .build();

        Servicio servicio = Servicio.builder()
                .id("serv-e5")
                .proveedorId("prov-1")
                .nombre("Masaje sencillo")
                .categoria("Masajes Corporales")
                .descripcion("Sin complementarios")
                .duracionMinutos(45)
                .precio(new BigDecimal("70000.00"))
                .estado("ACTIVO")
                .build();

        when(servicioRepository.findById("serv-e5")).thenReturn(Optional.of(servicio));
        when(proveedorRepository.findById("prov-1")).thenReturn(Optional.of(proveedor));
        when(perfilProveedorRepository.findById("prov-1")).thenReturn(Optional.empty());
        when(multimediaRepository.findByServicioIdOrderByOrdenAscNombreAsc("serv-e5")).thenReturn(List.of());
        when(insumoRepository.findByServicioIdOrderByNombreAsc("serv-e5")).thenReturn(List.of());

        DetalleServicioPublicoDTO detalle = exploracionService.obtenerDetalleServicio("serv-e5");

        assertTrue(detalle.multimedia().isEmpty());
        assertTrue(detalle.insumos().isEmpty());
    }

    @Test
    void clienteConSolicitudPuedeVerLaFichaDeUnServicioInactivo() {
        Servicio inactivo = Servicio.builder()
                .id("serv-historico")
                .nombre("Masaje antiguo")
                .categoria("Masajes Corporales")
                .descripcion("Servicio que el proveedor ya desactivó")
                .duracionMinutos(60)
                .precio(new java.math.BigDecimal("60000"))
                .estado("INACTIVO")
                .proveedorId("prov-1")
                .build();
        when(servicioRepository.findById("serv-historico")).thenReturn(java.util.Optional.of(inactivo));
        when(proveedorRepository.findById("prov-1")).thenReturn(java.util.Optional.of(
                com.bienestar.backend.entities.Proveedor.builder().usuarioId("prov-1").nombreCompleto("Laura").build()));
        when(solicitudServicioRepository.existsByClienteIdAndServicioId("cliente-1", "serv-historico")).thenReturn(true);

        assertEquals("Masaje antiguo", exploracionService.obtenerDetalleServicio("serv-historico", "cliente-1").nombre());
        assertThrows(EntityNotFoundException.class,
                () -> exploracionService.obtenerDetalleServicio("serv-historico", "otro-cliente"));
    }

    @Test
    void obtenerDetalleServicioInexistenteOInactivoLanzaEntityNotFound() {
        when(servicioRepository.findById("no-existe")).thenReturn(Optional.empty());
        EntityNotFoundException exNoExiste = assertThrows(
                EntityNotFoundException.class,
                () -> exploracionService.obtenerDetalleServicio("no-existe")
        );
        assertEquals("El servicio solicitado no fue encontrado.", exNoExiste.getMessage());

        Servicio inactivo = Servicio.builder()
                .id("serv-inactivo")
                .proveedorId("prov-1")
                .nombre("Inactivo")
                .categoria("Depilación")
                .duracionMinutos(30)
                .precio(new BigDecimal("40000.00"))
                .estado("INACTIVO")
                .build();
        when(servicioRepository.findById("serv-inactivo")).thenReturn(Optional.of(inactivo));
        assertThrows(
                EntityNotFoundException.class,
                () -> exploracionService.obtenerDetalleServicio("serv-inactivo")
        );
        assertThrows(
                EntityNotFoundException.class,
                () -> exploracionService.obtenerDetalleServicio("   ")
        );
        assertThrows(
                EntityNotFoundException.class,
                () -> exploracionService.obtenerDetalleServicio(null)
        );
    }

    @Test
    void categoriaSinImportarMayusculasYCategoriaInexistenteResponde400() {
        when(servicioRepository.buscarActivos(null, "Cuidado Facial")).thenReturn(List.of());

        exploracionService.buscarServicios(null, "cuidado FACIAL");
        org.mockito.Mockito.verify(servicioRepository).buscarActivos(null, "Cuidado Facial");

        assertThrows(com.bienestar.backend.exceptions.ValidacionNegocioException.class,
                () -> exploracionService.buscarServicios(null, "Peluquería"));
    }

    @Test
    void escapaComodinesDeLaBusquedaPorNombre() {
        when(servicioRepository.buscarActivos(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any())).thenReturn(List.of());

        exploracionService.buscarServicios("50%_off", null);

        org.mockito.Mockito.verify(servicioRepository).buscarActivos("50\\%\\_off", null);
    }

    @Test
    void ocultaElTelefonoHastaQueExistaUnaCitaAceptada() {
        com.bienestar.backend.entities.Proveedor proveedor = com.bienestar.backend.entities.Proveedor.builder()
                .usuarioId("prov-tel").nombreCompleto("Laura").telefono("3001234567").build();
        when(proveedorRepository.findById("prov-tel")).thenReturn(java.util.Optional.of(proveedor));
        when(servicioRepository.findByProveedorId("prov-tel")).thenReturn(List.of());
        when(solicitudServicioRepository.existsByClienteIdAndProveedorIdAndEstado("cliente-con-cita", "prov-tel", "Aceptada")).thenReturn(true);

        assertEquals(null, exploracionService.obtenerPerfilProveedor("prov-tel", "cliente-sin-cita").telefono());
        assertEquals("3001234567", exploracionService.obtenerPerfilProveedor("prov-tel", "cliente-con-cita").telefono());
    }
}
