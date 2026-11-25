package com.bienestar.backend.services;
import com.bienestar.backend.exceptions.ValidacionNegocioException;
import com.bienestar.backend.exceptions.ConflictoNegocioException;
import com.bienestar.backend.dto.InsumoRequestDTO;
import com.bienestar.backend.dto.InsumoResponseDTO;
import com.bienestar.backend.dto.MultimediaRequestDTO;
import com.bienestar.backend.dto.MultimediaResponseDTO;
import com.bienestar.backend.entities.Insumo;
import com.bienestar.backend.entities.Multimedia;
import com.bienestar.backend.entities.Servicio;
import com.bienestar.backend.exceptions.ServicioAjenoException;
import com.bienestar.backend.repositories.InsumoRepository;
import com.bienestar.backend.repositories.MultimediaRepository;
import com.bienestar.backend.repositories.ServicioRepository;
import com.bienestar.backend.services.impl.ContenidoServicioServiceImpl;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ContenidoServicioServiceTests {

    @Mock
    private ServicioRepository servicioRepository;

    @Mock
    private InsumoRepository insumoRepository;

    @Mock
    private MultimediaRepository multimediaRepository;

    private ContenidoServicioServiceImpl servicio;

    private Servicio servicioPropio;

    @BeforeEach
    void setUp() {
        servicio = new ContenidoServicioServiceImpl(servicioRepository, insumoRepository, multimediaRepository);
        servicioPropio = Servicio.builder()
                .id("serv-100")
                .nombre("Masaje Relajante")
                .categoria("Masajes Corporales")
                .duracionMinutos(60)
                .precio(new BigDecimal("90000.00"))
                .estado("ACTIVO")
                .proveedorId("prov-1")
                .build();
    }

    @Test
    void listarInsumosRetornaListaOrdenadaCuandoServicioEsPropio() {
        when(servicioRepository.findById("serv-100")).thenReturn(Optional.of(servicioPropio));
        when(insumoRepository.findByServicioIdOrderByNombreAsc("serv-100")).thenReturn(List.of(
                Insumo.builder().id("ins-1").nombre("Aceite corporal").servicioId("serv-100").build(),
                Insumo.builder().id("ins-2").nombre("Toallas desechables").servicioId("serv-100").build()
        ));

        List<InsumoResponseDTO> resultado = servicio.listarInsumos("serv-100", "prov-1");

        assertEquals(2, resultado.size());
        assertEquals("ins-1", resultado.get(0).id());
        assertEquals("Aceite corporal", resultado.get(0).nombre());
        assertEquals("ins-2", resultado.get(1).id());
    }

    @Test
    void agregarInsumoGuardaConNombreRecortadoYRetornaDTO() {
        when(servicioRepository.findById("serv-100")).thenReturn(Optional.of(servicioPropio));
        when(insumoRepository.save(any(Insumo.class))).thenAnswer(invocation -> invocation.getArgument(0));

        InsumoRequestDTO request = new InsumoRequestDTO("   Aceite de Lavanda   ");
        InsumoResponseDTO creado = servicio.agregarInsumo("serv-100", request, "prov-1");

        assertNotNull(creado.id());
        assertEquals("Aceite de Lavanda", creado.nombre());

        ArgumentCaptor<Insumo> captor = ArgumentCaptor.forClass(Insumo.class);
        verify(insumoRepository).save(captor.capture());
        assertEquals("Aceite de Lavanda", captor.getValue().getNombre());
        assertEquals("serv-100", captor.getValue().getServicioId());
    }

    @Test
    void eliminarInsumoEliminaRegistroCuandoExisteEnElServicio() {
        Insumo insumo = Insumo.builder().id("ins-1").nombre("Crema exfoliante").servicioId("serv-100").build();
        when(servicioRepository.findById("serv-100")).thenReturn(Optional.of(servicioPropio));
        when(insumoRepository.findByIdAndServicioId("ins-1", "serv-100")).thenReturn(Optional.of(insumo));

        servicio.eliminarInsumo("serv-100", "ins-1", "prov-1");

        verify(insumoRepository).delete(insumo);
    }

    @Test
    void eliminarInsumoLanzaExcepcionCuandoNoExiste() {
        when(servicioRepository.findById("serv-100")).thenReturn(Optional.of(servicioPropio));
        when(insumoRepository.findByIdAndServicioId("ins-inexistente", "serv-100")).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () ->
                servicio.eliminarInsumo("serv-100", "ins-inexistente", "prov-1"));
    }

    @Test
    void listarMultimediaRetornaListaOrdenadaCuandoServicioEsPropio() {
        when(servicioRepository.findById("serv-100")).thenReturn(Optional.of(servicioPropio));
        when(multimediaRepository.findByServicioIdOrderByOrdenAscNombreAsc("serv-100")).thenReturn(List.of(
                Multimedia.builder().id("med-1").nombre("Cabina").url("https://cdn.aura.com/cabina.jpg").tipo("F").servicioId("serv-100").build()
        ));

        List<MultimediaResponseDTO> resultado = servicio.listarMultimedia("serv-100", "prov-1");

        assertEquals(1, resultado.size());
        assertEquals("med-1", resultado.get(0).id());
        assertEquals("Cabina", resultado.get(0).nombre());
        assertEquals("https://cdn.aura.com/cabina.jpg", resultado.get(0).url());
        assertEquals("F", resultado.get(0).tipo());
    }

    @Test
    void agregarMultimediaGuardaRegistroConUrlValida() {
        when(servicioRepository.findById("serv-100")).thenReturn(Optional.of(servicioPropio));
        when(multimediaRepository.save(any(Multimedia.class))).thenAnswer(invocation -> invocation.getArgument(0));

        MultimediaRequestDTO request = new MultimediaRequestDTO("Demostración", "https://video.aura.com/demo.mp4", "V");
        MultimediaResponseDTO creado = servicio.agregarMultimedia("serv-100", request, "prov-1");

        assertNotNull(creado.id());
        assertEquals("Demostración", creado.nombre());
        assertEquals("https://video.aura.com/demo.mp4", creado.url());
        assertEquals("V", creado.tipo());

        ArgumentCaptor<Multimedia> captor = ArgumentCaptor.forClass(Multimedia.class);
        verify(multimediaRepository).save(captor.capture());
        assertEquals("Demostración", captor.getValue().getNombre());
        assertEquals("https://video.aura.com/demo.mp4", captor.getValue().getUrl());
        assertEquals("V", captor.getValue().getTipo());
    }

    @Test
    void agregarMultimediaLanzaExcepcionCuandoUrlNoEsHttpNiHttps() {
        when(servicioRepository.findById("serv-100")).thenReturn(Optional.of(servicioPropio));

        MultimediaRequestDTO request = new MultimediaRequestDTO("Foto", "ftp://servidor/archivo.jpg", "F");

        assertThrows(ValidacionNegocioException.class, () ->
                servicio.agregarMultimedia("serv-100", request, "prov-1"));
    }

    @Test
    void agregarMultimediaLanzaExcepcionCuandoUrlEsInvalida() {
        when(servicioRepository.findById("serv-100")).thenReturn(Optional.of(servicioPropio));

        MultimediaRequestDTO request = new MultimediaRequestDTO("Foto", "ruta/relativa/sin/protocolo", "F");

        assertThrows(ValidacionNegocioException.class, () ->
                servicio.agregarMultimedia("serv-100", request, "prov-1"));
    }

    @Test
    void eliminarMultimediaEliminaRegistroCuandoExiste() {
        Multimedia medio = Multimedia.builder().id("med-1").nombre("Foto 1").url("https://cdn.com/1.jpg").tipo("F").servicioId("serv-100").build();
        when(servicioRepository.findById("serv-100")).thenReturn(Optional.of(servicioPropio));
        when(multimediaRepository.findByIdAndServicioId("med-1", "serv-100")).thenReturn(Optional.of(medio));

        servicio.eliminarMultimedia("serv-100", "med-1", "prov-1");

        verify(multimediaRepository).delete(medio);
    }

    @Test
    void eliminarMultimediaLanzaExcepcionCuandoNoExiste() {
        when(servicioRepository.findById("serv-100")).thenReturn(Optional.of(servicioPropio));
        when(multimediaRepository.findByIdAndServicioId("med-inexistente", "serv-100")).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () ->
                servicio.eliminarMultimedia("serv-100", "med-inexistente", "prov-1"));
    }

    @Test
    void operacionesLanzanServicioAjenoExceptionCuandoServicioPerteneceAOtroProveedor() {
        Servicio servicioDeOtro = Servicio.builder()
                .id("serv-200")
                .nombre("Limpieza Facial")
                .categoria("Cuidado Facial")
                .duracionMinutos(45)
                .precio(new BigDecimal("70000.00"))
                .estado("ACTIVO")
                .proveedorId("prov-otro")
                .build();
        when(servicioRepository.findById("serv-200")).thenReturn(Optional.of(servicioDeOtro));

        assertThrows(ServicioAjenoException.class, () ->
                servicio.listarInsumos("serv-200", "prov-1"));

        InsumoRequestDTO requestInsumo = new InsumoRequestDTO("Crema");
        assertThrows(ServicioAjenoException.class, () ->
                servicio.agregarInsumo("serv-200", requestInsumo, "prov-1"));

        assertThrows(ServicioAjenoException.class, () ->
                servicio.eliminarInsumo("serv-200", "ins-1", "prov-1"));

        assertThrows(ServicioAjenoException.class, () ->
                servicio.listarMultimedia("serv-200", "prov-1"));

        MultimediaRequestDTO requestMultimedia = new MultimediaRequestDTO("Foto", "https://cdn.aura.com/foto.jpg", "F");
        assertThrows(ServicioAjenoException.class, () ->
                servicio.agregarMultimedia("serv-200", requestMultimedia, "prov-1"));

        assertThrows(ServicioAjenoException.class, () ->
                servicio.eliminarMultimedia("serv-200", "med-1", "prov-1"));
    }

    @Test
    void operacionesLanzanEntityNotFoundExceptionCuandoServicioNoExiste() {
        when(servicioRepository.findById("serv-999")).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () ->
                servicio.listarInsumos("serv-999", "prov-1"));
    }

    @Test
    void agregarInsumoRechazaNombreDuplicadoEnElServicio() {
        when(servicioRepository.findById("serv-100")).thenReturn(Optional.of(servicioPropio));
        when(insumoRepository.findByServicioIdOrderByNombreAsc("serv-100")).thenReturn(List.of(
                Insumo.builder().id("ins-1").nombre("Aceite corporal").servicioId("serv-100").build()));

        assertThrows(ConflictoNegocioException.class, () ->
                servicio.agregarInsumo("serv-100", new InsumoRequestDTO(" aceite   CORPORAL "), "prov-1"));

        verify(insumoRepository, never()).save(any(Insumo.class));
    }

    @Test
    void agregarMultimediaRechazaUrlDuplicadaEnElServicio() {
        when(servicioRepository.findById("serv-100")).thenReturn(Optional.of(servicioPropio));
        when(multimediaRepository.findByServicioIdOrderByOrdenAscNombreAsc("serv-100")).thenReturn(List.of(
                Multimedia.builder().id("mul-1").nombre("Foto").url("https://cdn.aura.com/foto.jpg").tipo("F").servicioId("serv-100").build()));

        assertThrows(ConflictoNegocioException.class, () ->
                servicio.agregarMultimedia("serv-100", new MultimediaRequestDTO("Foto", "HTTPS://CDN.AURA.COM/foto.jpg?v=1", "F"), "prov-1"));

        verify(multimediaRepository, never()).save(any(Multimedia.class));
    }

    @Test
    void agregarMultimediaRechazaExtensionQueNoCorrespondeAlTipo() {
        when(servicioRepository.findById("serv-100")).thenReturn(Optional.of(servicioPropio));

        assertThrows(ValidacionNegocioException.class, () ->
                servicio.agregarMultimedia("serv-100", new MultimediaRequestDTO("Foto", "https://cdn.aura.com/video.mp4", "F"), "prov-1"));

        verify(multimediaRepository, never()).save(any(Multimedia.class));
    }

    @Test
    void rechazaInsumosConTerminosMedicosYRespetaElMaximoPorServicio() {
        when(servicioRepository.findById("serv-100")).thenReturn(Optional.of(servicioPropio));

        assertThrows(ValidacionNegocioException.class, () ->
                servicio.agregarInsumo("serv-100", new InsumoRequestDTO("Toxina botulínica"), "prov-1"));

        List<Insumo> lleno = java.util.stream.IntStream.range(0, 30)
                .mapToObj(i -> Insumo.builder().id("ins-" + i).nombre("Insumo " + i).servicioId("serv-100").build())
                .toList();
        when(insumoRepository.findByServicioIdOrderByNombreAsc("serv-100")).thenReturn(lleno);
        assertThrows(ValidacionNegocioException.class, () ->
                servicio.agregarInsumo("serv-100", new InsumoRequestDTO("Aceite nuevo"), "prov-1"));
        verify(insumoRepository, never()).save(any(Insumo.class));
    }

    @Test
    void rechazaUrlsSinHttpsYAceptaFormatosDeVideoAlineadosConElReproductor() {
        when(servicioRepository.findById("serv-100")).thenReturn(Optional.of(servicioPropio));
        when(multimediaRepository.save(any(Multimedia.class))).thenAnswer(invocation -> invocation.getArgument(0));

        assertThrows(ValidacionNegocioException.class, () ->
                servicio.agregarMultimedia("serv-100", new MultimediaRequestDTO("Foto", "http://cdn.aura.com/foto.jpg", "F"), "prov-1"));

        MultimediaResponseDTO video = servicio.agregarMultimedia("serv-100",
                new MultimediaRequestDTO("Video demo", "https://CDN.Aura.com/Demo.MOV", "V"), "prov-1");
        assertEquals("https://cdn.aura.com/Demo.MOV", video.url());
    }

    @Test
    void editaInsumoYReordenaMultimedia() {
        when(servicioRepository.findById("serv-100")).thenReturn(Optional.of(servicioPropio));
        Insumo insumo = Insumo.builder().id("ins-1").nombre("Aciete").servicioId("serv-100").build();
        when(insumoRepository.findByIdAndServicioId("ins-1", "serv-100")).thenReturn(Optional.of(insumo));
        when(insumoRepository.findByServicioIdOrderByNombreAsc("serv-100")).thenReturn(List.of(insumo));
        when(insumoRepository.save(any(Insumo.class))).thenAnswer(invocation -> invocation.getArgument(0));

        assertEquals("Aceite esencial", servicio.actualizarInsumo("serv-100", "ins-1", new InsumoRequestDTO("Aceite  esencial"), "prov-1").nombre());

        Multimedia video = Multimedia.builder().id("mul-video").nombre("Video").url("https://cdn.aura.com/v.mp4").tipo("V").servicioId("serv-100").orden(0).build();
        Multimedia foto = Multimedia.builder().id("mul-foto").nombre("Foto").url("https://cdn.aura.com/f.jpg").tipo("F").servicioId("serv-100").orden(1).build();
        when(multimediaRepository.findByServicioIdOrderByOrdenAscNombreAsc("serv-100")).thenReturn(List.of(video, foto));

        List<MultimediaResponseDTO> orden = servicio.reordenarMultimedia("serv-100",
                new com.bienestar.backend.dto.ReordenarMultimediaRequestDTO(List.of("mul-foto", "mul-video")), "prov-1");
        assertEquals("mul-foto", orden.get(0).id());
        assertEquals(1, video.getOrden());

        assertThrows(ValidacionNegocioException.class, () -> servicio.reordenarMultimedia("serv-100",
                new com.bienestar.backend.dto.ReordenarMultimediaRequestDTO(List.of("mul-foto")), "prov-1"));
    }
}
