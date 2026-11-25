package com.bienestar.backend.services.impl;

import com.bienestar.backend.dto.AceptarSolicitudDTO;
import com.bienestar.backend.dto.CancelarSolicitudDTO;
import com.bienestar.backend.dto.CompletarSolicitudDTO;
import com.bienestar.backend.dto.ContrapropuestaSolicitudDTO;
import com.bienestar.backend.dto.DisponibilidadDTO;
import com.bienestar.backend.dto.FiltroSolicitudClienteDTO;
import com.bienestar.backend.dto.PaginaResponseDTO;
import com.bienestar.backend.dto.ProveedorResumenDTO;
import com.bienestar.backend.dto.RechazarContrapropuestaDTO;
import com.bienestar.backend.dto.RechazarSolicitudDTO;
import com.bienestar.backend.dto.ServicioResponseDTO;
import com.bienestar.backend.dto.SlotHorarioDTO;
import com.bienestar.backend.dto.SolicitudServicioRequestDTO;
import com.bienestar.backend.dto.SolicitudServicioResponseDTO;
import com.bienestar.backend.entities.Disponibilidad;
import com.bienestar.backend.entities.PerfilProveedor;
import com.bienestar.backend.entities.Proveedor;
import com.bienestar.backend.entities.RolUsuario;
import com.bienestar.backend.entities.Servicio;
import com.bienestar.backend.entities.SolicitudServicio;
import com.bienestar.backend.entities.Usuario;
import com.bienestar.backend.entities.ZonaAtencion;
import com.bienestar.backend.exceptions.AccesoDenegadoException;
import com.bienestar.backend.exceptions.EstadoSolicitudInvalidoException;
import com.bienestar.backend.exceptions.HorarioNoDisponibleException;
import com.bienestar.backend.repositories.DisponibilidadRepository;
import com.bienestar.backend.repositories.PerfilProveedorRepository;
import com.bienestar.backend.repositories.ProveedorRepository;
import com.bienestar.backend.repositories.ServicioRepository;
import com.bienestar.backend.repositories.SolicitudServicioRepository;
import com.bienestar.backend.repositories.UsuarioRepository;
import com.bienestar.backend.services.ISolicitudServicioService;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class SolicitudServicioServiceImpl implements ISolicitudServicioService {

    private static final String ESTADO_SUGERIDA = "Sugerida";
    private static final String ESTADO_CONTRAPROPUESTA_ANTERIOR = "Contrapropuesta";
    private static final Set<String> ESTADOS_SOLICITUD = Set.of("Pendiente", "Aceptada", "Rechazada", "Cancelada", "Completada", ESTADO_SUGERIDA, ESTADO_CONTRAPROPUESTA_ANTERIOR);
    private static final Set<String> ESTADOS_RESERVA_ACTIVA = Set.of("Pendiente", "Aceptada");
    private static final Set<String> ORDENES_PERMITIDOS = Set.of("fechaCreacion", "fechaHoraInicio");
    private static final int TAMANO_MAXIMO_PAGINA = 50;
    private static final int PASO_SLOT_MINUTOS = 30;
    private static final int MARGEN_TRANSICION_MINUTOS = 30;
    private static final int ANTELACION_MINIMA_MINUTOS = 60;
    private static final int HORIZONTE_MAXIMO_DIAS = 90;
    private static final int MAX_SOLICITUDES_PENDIENTES_CLIENTE = 5;
    private static final ZoneId ZONA_COLOMBIA = ZoneId.of("America/Bogota");
    private static final Set<String> ESTADOS_SERVICIO_ACTIVO = Set.of("A", "ACTIVO");
    private static final Pattern PATRON_DIRECCION_LEGIBLE = Pattern.compile("^(?=.*[\\p{L}])[\\p{L}\\p{N}\\s#.,\\-/º°]+$");
    private static final Pattern PATRON_BARRIO_LEGIBLE = Pattern.compile("^(?=.*[\\p{L}])[\\p{L}\\p{N}\\s.,\\-/()]+$");
    private static final DateTimeFormatter FORMATO_HORA = DateTimeFormatter.ofPattern("HH:mm");

    private final SolicitudServicioRepository solicitudServicioRepository;
    private final DisponibilidadRepository disponibilidadRepository;
    private final ProveedorRepository proveedorRepository;
    private final ServicioRepository servicioRepository;
    private final UsuarioRepository usuarioRepository;
    private final PerfilProveedorRepository perfilProveedorRepository;
    private final Clock clock;

    public SolicitudServicioServiceImpl(
            SolicitudServicioRepository solicitudServicioRepository,
            DisponibilidadRepository disponibilidadRepository,
            ProveedorRepository proveedorRepository,
            ServicioRepository servicioRepository,
            UsuarioRepository usuarioRepository,
            PerfilProveedorRepository perfilProveedorRepository
    ) {
        this(
                solicitudServicioRepository,
                disponibilidadRepository,
                proveedorRepository,
                servicioRepository,
                usuarioRepository,
                perfilProveedorRepository,
                Clock.system(ZONA_COLOMBIA)
        );
    }

    @Autowired
    public SolicitudServicioServiceImpl(
            SolicitudServicioRepository solicitudServicioRepository,
            DisponibilidadRepository disponibilidadRepository,
            ProveedorRepository proveedorRepository,
            ServicioRepository servicioRepository,
            UsuarioRepository usuarioRepository,
            PerfilProveedorRepository perfilProveedorRepository,
            Clock clock
    ) {
        this.solicitudServicioRepository = solicitudServicioRepository;
        this.disponibilidadRepository = disponibilidadRepository;
        this.proveedorRepository = proveedorRepository;
        this.servicioRepository = servicioRepository;
        this.usuarioRepository = usuarioRepository;
        this.perfilProveedorRepository = perfilProveedorRepository;
        this.clock = clock != null ? clock : Clock.system(ZONA_COLOMBIA);
    }

    @Override
    @Transactional
    public SolicitudServicioResponseDTO crearSolicitud(SolicitudServicioRequestDTO request, String usuarioAutenticadoId) {
        Usuario usuario = usuarioRepository.findById(usuarioAutenticadoId)
                .orElseThrow(() -> new EntityNotFoundException("El usuario autenticado no existe"));

        if (usuario.getRol() != RolUsuario.CLIENTE) {
            throw new AccesoDenegadoException("Solo los clientes pueden crear solicitudes de servicio");
        }

        if (request.getClienteId() != null && !request.getClienteId().isBlank() && !request.getClienteId().equals(usuarioAutenticadoId)) {
            throw new AccesoDenegadoException("No está autorizado para crear solicitudes en nombre de otro cliente");
        }

        String direccionLimpia = validarTextoUbicacion(
                request.getDireccion(),
                5,
                100,
                PATRON_DIRECCION_LEGIBLE,
                "La dirección debe tener entre 5 y 100 caracteres",
                "La dirección debe contener caracteres alfabéticos legibles (ej. Calle 5 # 38 - 25)"
        );
        String barrioLimpio = validarTextoUbicacion(
                request.getBarrio(),
                3,
                50,
                PATRON_BARRIO_LEGIBLE,
                "El barrio o sector debe tener entre 3 y 50 caracteres",
                "El barrio o sector debe contener un nombre legible"
        );

        Proveedor proveedor = proveedorRepository.findById(request.getProveedorId())
                .orElseThrow(() -> new EntityNotFoundException("El proveedor especificado no existe"));

        Servicio servicio = servicioRepository.findById(request.getServicioId())
                .orElseThrow(() -> new EntityNotFoundException("El servicio especificado no existe"));

        if (!servicio.getProveedorId().equals(proveedor.getId())) {
            throw new IllegalArgumentException("El servicio seleccionado no pertenece al proveedor especificado");
        }

        if (!esServicioActivo(servicio)) {
            throw new IllegalArgumentException("El servicio seleccionado no se encuentra activo");
        }

        LocalDateTime ahora = LocalDateTime.now(clock);
        LocalDateTime fechaHoraInicio = request.getFechaHora();
        if (fechaHoraInicio == null || !fechaHoraInicio.isAfter(ahora)) {
            throw new IllegalArgumentException("La fecha de la cita debe ser futura");
        }
        if (fechaHoraInicio.toLocalDate().isAfter(ahora.toLocalDate().plusDays(HORIZONTE_MAXIMO_DIAS))) {
            throw new IllegalArgumentException("No es posible agendar citas con más de 90 días de anticipación");
        }
        if (fechaHoraInicio.isBefore(ahora.plusMinutes(ANTELACION_MINIMA_MINUTOS))) {
            throw new HorarioNoDisponibleException("Las solicitudes deben realizarse con al menos 60 minutos de antelación");
        }

        Integer duracionMinutos = servicio.getDuracionMinutos();
        LocalDateTime fechaHoraFin = fechaHoraInicio.plusMinutes(duracionMinutos);

        bloquearUsuariosEnOrden(usuarioAutenticadoId, proveedor.getId());

        if (solicitudServicioRepository.countByClienteIdAndEstado(usuarioAutenticadoId, "Pendiente") >= MAX_SOLICITUDES_PENDIENTES_CLIENTE) {
            throw new IllegalArgumentException("Has alcanzado el límite máximo de 5 solicitudes pendientes simultáneas. Espera respuesta o cancela alguna antes de crear una nueva.");
        }

        boolean clienteConCruce = solicitudServicioRepository
                .existsByClienteIdAndEstadoInAndFechaHoraInicioLessThanAndFechaHoraFinGreaterThan(
                        usuarioAutenticadoId,
                        ESTADOS_RESERVA_ACTIVA,
                        fechaHoraFin,
                        fechaHoraInicio
                );
        if (clienteConCruce) {
            throw new HorarioNoDisponibleException("Ya tienes una solicitud o reserva activa en ese mismo horario.");
        }

        validarDisponibilidadProveedor(proveedor.getId(), fechaHoraInicio, fechaHoraFin);

        List<String> zonasOrientativas = obtenerZonasOrientativasProveedor(proveedor.getId(), proveedor);

        SolicitudServicio solicitud = SolicitudServicio.builder()
                .clienteId(usuarioAutenticadoId)
                .proveedorId(proveedor.getId())
                .servicioId(servicio.getId())
                .servicioNombre(servicio.getNombre())
                .servicioPrecio(servicio.getPrecio())
                .servicioDuracionMinutos(duracionMinutos)
                .fechaHoraInicio(fechaHoraInicio)
                .fechaHoraFin(fechaHoraFin)
                .direccionAtencion(direccionLimpia)
                .barrio(barrioLimpio)
                .informacionComplementaria(textoOpcional(request.getInformacionComplementaria()))
                .observaciones(textoOpcional(request.getObservaciones()))
                .estado("Pendiente")
                .fechaCreacion(ahora)
                .fechaUltimaActualizacion(ahora)
                .build();

        SolicitudServicio guardada = solicitudServicioRepository.saveAndFlush(solicitud);
        return mapearAResponseDTO(guardada, zonasOrientativas);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProveedorResumenDTO> listarProveedoresDisponibles() {
        List<Proveedor> proveedores = proveedorRepository.findAllConUsuario();
        if (proveedores == null || proveedores.isEmpty()) {
            return List.of();
        }

        List<String> proveedorIds = proveedores.stream()
                .map(Proveedor::getId)
                .filter(id -> id != null && !id.isBlank())
                .distinct()
                .toList();

        Map<String, List<Servicio>> serviciosPorProveedor = proveedorIds.isEmpty()
                ? Map.of()
                : servicioRepository.findByProveedorIdInAndEstadoIn(proveedorIds, ESTADOS_SERVICIO_ACTIVO).stream()
                        .collect(Collectors.groupingBy(Servicio::getProveedorId));

        Map<String, PerfilProveedor> perfilesPorProveedor = (perfilProveedorRepository == null || proveedorIds.isEmpty())
                ? Map.of()
                : perfilProveedorRepository.findAllWithZonasByProveedorIdIn(proveedorIds).stream()
                        .collect(Collectors.toMap(PerfilProveedor::getProveedorId, Function.identity(), (a, b) -> a));

        return proveedores.stream()
                .map(proveedor -> {
                    List<ServicioResponseDTO> serviciosActivos = serviciosPorProveedor
                            .getOrDefault(proveedor.getId(), List.of())
                            .stream()
                            .filter(this::esServicioActivo)
                            .map(s -> new ServicioResponseDTO(
                                    s.getId(),
                                    s.getNombre(),
                                    s.getCategoria(),
                                    s.getDescripcion(),
                                    s.getDuracionMinutos(),
                                    s.getPrecio(),
                                    s.getEstado(),
                                    s.getProveedorId()
                            ))
                            .toList();

                    List<String> zonas = extraerZonasOrientativas(perfilesPorProveedor.get(proveedor.getId()), proveedor);
                    String zonaTexto = !zonas.isEmpty() ? String.join(", ", zonas) : null;

                    return ProveedorResumenDTO.builder()
                            .id(proveedor.getId())
                            .nombreCompleto(proveedor.getNombreCompleto())
                            .zonaAtencion(zonaTexto)
                            .zonasAtencion(zonas)
                            .descripcionPerfil(proveedor.getDescripcionPerfil())
                            .servicios(serviciosActivos)
                            .build();
                })
                .filter(resumen -> !resumen.getServicios().isEmpty())
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<DisponibilidadDTO> consultarDisponibilidadProveedor(String proveedorId) {
        return disponibilidadRepository.findByProveedorId(proveedorId).stream()
                .map(this::mapearADisponibilidadDTO)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<SlotHorarioDTO> consultarSlotsDisponibles(String proveedorId, String servicioId, LocalDate fecha) {
        if (proveedorId == null || proveedorId.isBlank()) {
            throw new IllegalArgumentException("El proveedor es obligatorio");
        }
        if (servicioId == null || servicioId.isBlank()) {
            throw new IllegalArgumentException("El servicio es obligatorio");
        }
        if (fecha == null) {
            throw new IllegalArgumentException("La fecha es obligatoria");
        }

        Proveedor proveedor = proveedorRepository.findById(proveedorId)
                .orElseThrow(() -> new EntityNotFoundException("El proveedor especificado no existe"));

        Servicio servicio = servicioRepository.findById(servicioId)
                .orElseThrow(() -> new EntityNotFoundException("El servicio especificado no existe"));

        if (!servicio.getProveedorId().equals(proveedor.getId())) {
            throw new IllegalArgumentException("El servicio seleccionado no pertenece al proveedor especificado");
        }

        if (!esServicioActivo(servicio)) {
            throw new IllegalArgumentException("El servicio seleccionado no se encuentra activo");
        }

        LocalDate hoy = LocalDate.now(clock);
        if (fecha.isBefore(hoy) || fecha.isAfter(hoy.plusDays(HORIZONTE_MAXIMO_DIAS))) {
            return List.of();
        }

        boolean periodoBloqueado = disponibilidadRepository
                .existsByProveedorIdAndTipoAndFechaInicioLessThanEqualAndFechaFinGreaterThanEqual(
                        proveedorId, "N", fecha, fecha);
        if (periodoBloqueado) {
            return List.of();
        }

        String diaCodigo = obtenerCodigoDiaSemana(fecha.getDayOfWeek().getValue());
        List<Disponibilidad> franjas = disponibilidadRepository
                .findByProveedorIdAndTipoAndDiaSemana(proveedorId, "D", diaCodigo);
        if (franjas == null || franjas.isEmpty()) {
            return List.of();
        }

        LocalDateTime inicioVentana = fecha.atStartOfDay().minusMinutes(MARGEN_TRANSICION_MINUTOS);
        LocalDateTime finVentana = fecha.plusDays(1).atStartOfDay().plusMinutes(MARGEN_TRANSICION_MINUTOS);
        List<SolicitudServicio> reservasActivas = solicitudServicioRepository
                .findByProveedorIdAndEstadoInAndFechaHoraInicioLessThanAndFechaHoraFinGreaterThan(
                        proveedorId,
                        ESTADOS_RESERVA_ACTIVA,
                        finVentana,
                        inicioVentana
                );
        if (reservasActivas == null) {
            reservasActivas = List.of();
        }

        int duracionMinutos = servicio.getDuracionMinutos();
        LocalDateTime ahora = LocalDateTime.now(clock);
        LocalDateTime limiteMinimoInicio = ahora.plusMinutes(ANTELACION_MINIMA_MINUTOS);
        Map<String, SlotHorarioDTO> slotsUnicos = new LinkedHashMap<>();

        List<Disponibilidad> franjasOrdenadas = new ArrayList<>(franjas);
        franjasOrdenadas.sort(Comparator.comparing(
                Disponibilidad::getHoraInicio,
                Comparator.nullsLast(Comparator.naturalOrder())
        ));

        for (Disponibilidad franja : franjasOrdenadas) {
            if (franja.getHoraInicio() == null || franja.getHoraFin() == null) {
                continue;
            }
            LocalDateTime franjaInicio = LocalDateTime.of(fecha, franja.getHoraInicio());
            LocalDateTime franjaFin = LocalDateTime.of(fecha, franja.getHoraFin());
            LocalDateTime cursor = alinearASlotDiscreto(franjaInicio);

            while (!cursor.plusMinutes(duracionMinutos).isAfter(franjaFin)) {
                LocalDateTime finPropuesto = cursor.plusMinutes(duracionMinutos);
                if (finPropuesto.toLocalDate().equals(fecha) && !cursor.isBefore(limiteMinimoInicio)) {
                    LocalDateTime inicioConMargen = cursor.minusMinutes(MARGEN_TRANSICION_MINUTOS);
                    LocalDateTime finConMargen = finPropuesto.plusMinutes(MARGEN_TRANSICION_MINUTOS);

                    boolean solapaConReserva = false;
                    for (SolicitudServicio reserva : reservasActivas) {
                        if (reserva.getFechaHoraInicio().isBefore(finConMargen)
                                && reserva.getFechaHoraFin().isAfter(inicioConMargen)) {
                            solapaConReserva = true;
                            break;
                        }
                    }

                    if (!solapaConReserva) {
                        String horaInicioTexto = cursor.toLocalTime().format(FORMATO_HORA);
                        String horaFinTexto = finPropuesto.toLocalTime().format(FORMATO_HORA);
                        slotsUnicos.putIfAbsent(horaInicioTexto, SlotHorarioDTO.builder()
                                .horaInicio(horaInicioTexto)
                                .horaFin(horaFinTexto)
                                .build());
                    }
                }
                cursor = cursor.plusMinutes(PASO_SLOT_MINUTOS);
            }
        }

        return new ArrayList<>(slotsUnicos.values());
    }

    private boolean esServicioActivo(Servicio servicio) {
        return "A".equalsIgnoreCase(servicio.getEstado()) || "ACTIVO".equalsIgnoreCase(servicio.getEstado());
    }

    private String validarTextoUbicacion(
            String valor,
            int longitudMinima,
            int longitudMaxima,
            Pattern patron,
            String mensajeLongitud,
            String mensajeFormato
    ) {
        String limpio = valor == null ? "" : valor.trim();
        if (limpio.length() < longitudMinima || limpio.length() > longitudMaxima) {
            throw new IllegalArgumentException(mensajeLongitud);
        }
        if (!patron.matcher(limpio).matches()) {
            throw new IllegalArgumentException(mensajeFormato);
        }
        return limpio;
    }

    private void bloquearUsuariosEnOrden(String primerUsuarioId, String segundoUsuarioId) {
        if (primerUsuarioId == null || segundoUsuarioId == null) {
            return;
        }
        if (primerUsuarioId.compareTo(segundoUsuarioId) <= 0) {
            usuarioRepository.findByIdForUpdate(primerUsuarioId);
            if (!primerUsuarioId.equals(segundoUsuarioId)) {
                usuarioRepository.findByIdForUpdate(segundoUsuarioId);
            }
        } else {
            usuarioRepository.findByIdForUpdate(segundoUsuarioId);
            usuarioRepository.findByIdForUpdate(primerUsuarioId);
        }
    }

    private static LocalDateTime alinearASlotDiscreto(LocalDateTime fechaHora) {
        LocalDateTime truncado = fechaHora.withSecond(0).withNano(0);
        int residuo = truncado.getMinute() % PASO_SLOT_MINUTOS;
        if (residuo == 0) {
            return truncado;
        }
        return truncado.plusMinutes(PASO_SLOT_MINUTOS - residuo);
    }

    @Override
    @Transactional(readOnly = true)
    public PaginaResponseDTO<SolicitudServicioResponseDTO> consultarSolicitudesCliente(String clienteId, FiltroSolicitudClienteDTO filtro) {
        validarUsuarioCliente(clienteId);

        FiltroSolicitudClienteDTO criterios = filtro != null ? filtro : new FiltroSolicitudClienteDTO();
        String estado = textoOpcional(criterios.getEstado());
        if (estado != null && !ESTADOS_SOLICITUD.contains(estado)) {
            throw new IllegalArgumentException("El estado de filtro no es válido");
        }
        String orden = criterios.getOrden() == null ? "fechaCreacion" : criterios.getOrden();
        if (!ORDENES_PERMITIDOS.contains(orden)) {
            throw new IllegalArgumentException("El campo de orden no es válido");
        }
        String direccionTexto = criterios.getDireccion() == null ? "desc" : criterios.getDireccion();
        if (!"asc".equalsIgnoreCase(direccionTexto) && !"desc".equalsIgnoreCase(direccionTexto)) {
            throw new IllegalArgumentException("La dirección de orden no es válida");
        }
        if (criterios.getPagina() < 0 || criterios.getTamano() < 1 || criterios.getTamano() > TAMANO_MAXIMO_PAGINA) {
            throw new IllegalArgumentException("Los parámetros de paginación no son válidos");
        }

        Sort.Direction direccion = Sort.Direction.fromString(direccionTexto);
        Pageable pageable = PageRequest.of(criterios.getPagina(), criterios.getTamano(), Sort.by(direccion, orden));
        Page<SolicitudServicio> pagina = estado == null
                ? solicitudServicioRepository.findByClienteId(clienteId, pageable)
                : solicitudServicioRepository.findByClienteIdAndEstado(clienteId, estado, pageable);

        Map<String, List<String>> zonasPorProveedor = new HashMap<>();
        List<SolicitudServicioResponseDTO> contenido = pagina.getContent().stream()
                .map(s -> mapearAResponseDTO(s, zonasPorProveedor.computeIfAbsent(
                        s.getProveedorId(), id -> obtenerZonasOrientativasProveedor(id, null))))
                .toList();

        return PaginaResponseDTO.<SolicitudServicioResponseDTO>builder()
                .contenido(contenido)
                .pagina(pagina.getNumber())
                .tamano(pagina.getSize())
                .totalElementos(pagina.getTotalElements())
                .totalPaginas(pagina.getTotalPages())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public SolicitudServicioResponseDTO consultarDetalleSolicitud(String solicitudId, String clienteId) {
        validarUsuarioCliente(clienteId);

        SolicitudServicio solicitud = buscarSolicitud(solicitudId);

        if (!solicitud.getClienteId().equals(clienteId)) {
            throw new AccesoDenegadoException("No tiene acceso a esta solicitud");
        }

        return mapearAResponseDTO(solicitud);
    }

    private void validarUsuarioCliente(String usuarioId) {
        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new EntityNotFoundException("El usuario autenticado no existe"));
        if (usuario.getRol() != RolUsuario.CLIENTE) {
            throw new AccesoDenegadoException("Solo los clientes pueden consultar sus solicitudes de servicio");
        }
    }

    @Override
    @Transactional
    public DisponibilidadDTO registrarDisponibilidad(DisponibilidadDTO dto, String proveedorId) {
        String tipo = dto.getTipo() != null ? dto.getTipo().trim().toUpperCase() : "D";
        if (!"D".equals(tipo) && !"N".equals(tipo)) {
            throw new IllegalArgumentException("El tipo debe ser 'D' o 'N'");
        }

        if ("D".equals(tipo)) {
            if (dto.getHoraInicio() == null || dto.getHoraFin() == null) {
                throw new IllegalArgumentException("Las horas de inicio y fin son obligatorias para disponibilidad de tipo 'D'");
            }
            if (!dto.getHoraInicio().isBefore(dto.getHoraFin())) {
                throw new IllegalArgumentException("La hora de inicio debe ser anterior a la hora de fin");
            }
            if (dto.getDiaSemana() == null || !List.of("L", "M", "W", "J", "V", "S", "D").contains(dto.getDiaSemana().trim().toUpperCase())) {
                throw new IllegalArgumentException("El día de la semana debe ser uno de: L, M, W, J, V, S, D");
            }
        } else {
            if (dto.getFechaInicio() == null || dto.getFechaFin() == null) {
                throw new IllegalArgumentException("Las fechas de inicio y fin son obligatorias para periodos de tipo 'N'");
            }
            if (dto.getFechaInicio().isAfter(dto.getFechaFin())) {
                throw new IllegalArgumentException("La fecha de inicio debe ser anterior o igual a la fecha de fin");
            }
        }

        Disponibilidad disponibilidad = Disponibilidad.builder()
                .proveedorId(proveedorId)
                .diaSemana(dto.getDiaSemana() != null ? dto.getDiaSemana().trim().toUpperCase() : null)
                .horaInicio(dto.getHoraInicio())
                .horaFin(dto.getHoraFin())
                .fechaInicio(dto.getFechaInicio())
                .fechaFin(dto.getFechaFin())
                .tipo(tipo)
                .build();

        Disponibilidad guardada = disponibilidadRepository.saveAndFlush(disponibilidad);
        return mapearADisponibilidadDTO(guardada);
    }

    @Override
    @Transactional
    public SolicitudServicioResponseDTO aceptarSolicitud(String solicitudId, String usuarioAutenticadoId, AceptarSolicitudDTO request) {
        SolicitudServicio solicitudInicial = solicitudServicioRepository.findById(solicitudId)
                .orElseThrow(() -> new EntityNotFoundException("La solicitud especificada no existe"));
        usuarioRepository.findByIdForUpdate(solicitudInicial.getProveedorId())
                .orElseThrow(() -> new EntityNotFoundException("El proveedor asociado a la solicitud no existe"));
        SolicitudServicio solicitud = solicitudServicioRepository.findByIdForUpdate(solicitudId)
                .orElseThrow(() -> new EntityNotFoundException("La solicitud especificada no existe"));
        String estadoActual = solicitud.getEstado();
        if (!"Pendiente".equals(estadoActual) && !esEstadoSugerido(estadoActual)) {
            throw new EstadoSolicitudInvalidoException("Solo se pueden aceptar solicitudes en estado 'Pendiente' o 'Sugerida'. Estado actual: " + estadoActual);
        }

        LocalDateTime inicioReserva;
        boolean esContrapropuesta = false;
        if ("Pendiente".equals(estadoActual)) {
            if (!solicitud.getProveedorId().equals(usuarioAutenticadoId)) {
                throw new AccesoDenegadoException("Solo el proveedor puede aceptar una solicitud en estado 'Pendiente'");
            }
            inicioReserva = solicitud.getFechaHoraInicio();
        } else {
            if (!solicitud.getClienteId().equals(usuarioAutenticadoId)) {
                throw new AccesoDenegadoException("Solo el cliente puede aceptar la contrapropuesta");
            }
            inicioReserva = solicitud.getFechaContrapropuestaInicio();
            if (inicioReserva == null) {
                throw new EstadoSolicitudInvalidoException("La solicitud sugerida no tiene un horario válido");
            }
            esContrapropuesta = true;
        }

        return confirmarReserva(solicitud, inicioReserva, request, esContrapropuesta);
    }

    @Override
    @Transactional
    public SolicitudServicioResponseDTO aceptarContrapropuesta(String solicitudId, String clienteAutenticadoId) {
        SolicitudServicio solicitudInicial = solicitudServicioRepository.findById(solicitudId)
                .orElseThrow(() -> new EntityNotFoundException("La solicitud especificada no existe"));
        usuarioRepository.findByIdForUpdate(solicitudInicial.getProveedorId())
                .orElseThrow(() -> new EntityNotFoundException("El proveedor asociado a la solicitud no existe"));
        SolicitudServicio solicitud = solicitudServicioRepository.findByIdForUpdate(solicitudId)
                .orElseThrow(() -> new EntityNotFoundException("La solicitud especificada no existe"));
        if (!solicitud.getClienteId().equals(clienteAutenticadoId)) {
            throw new AccesoDenegadoException("No tiene autorización para responder esta contrapropuesta");
        }
        if (!esEstadoSugerido(solicitud.getEstado())) {
            throw new EstadoSolicitudInvalidoException("La solicitud ya no se encuentra en estado Sugerida");
        }
        LocalDateTime inicioReserva = solicitud.getFechaContrapropuestaInicio();
        if (inicioReserva == null) {
            throw new EstadoSolicitudInvalidoException("La solicitud sugerida no tiene un horario propuesto válido");
        }

        return confirmarReserva(solicitud, inicioReserva, null, true);
    }

    private SolicitudServicioResponseDTO confirmarReserva(
            SolicitudServicio solicitud,
            LocalDateTime inicioReserva,
            AceptarSolicitudDTO request,
            boolean esContrapropuesta
    ) {
        LocalDateTime finReserva = inicioReserva.plusMinutes(solicitud.getServicioDuracionMinutos());
        try {
            validarFranjaDisponibilidadProveedor(solicitud.getProveedorId(), inicioReserva, finReserva);
        } catch (HorarioNoDisponibleException ex) {
            if (esContrapropuesta) {
                throw new HorarioNoDisponibleException("El horario sugerido ya no se encuentra disponible");
            }
            throw ex;
        }

        boolean solapa = !solicitudServicioRepository
                .findByProveedorIdAndEstadoInAndIdNotAndFechaHoraInicioLessThanAndFechaHoraFinGreaterThan(
                        solicitud.getProveedorId(),
                        List.of("Aceptada"),
                        solicitud.getId(),
                        finReserva.plusMinutes(MARGEN_TRANSICION_MINUTOS),
                        inicioReserva.minusMinutes(MARGEN_TRANSICION_MINUTOS)
                ).isEmpty();
        if (solapa) {
            String mensaje = esContrapropuesta
                    ? "El horario sugerido presenta un conflicto con otra reserva aceptada"
                    : "El horario presenta un conflicto con otra reserva aceptada o con su margen de transición";
            throw new HorarioNoDisponibleException(mensaje);
        }

        LocalDateTime ahora = LocalDateTime.now();
        solicitud.setFechaHoraInicio(inicioReserva);
        solicitud.setFechaHoraFin(finReserva);
        solicitud.setEstado("Aceptada");
        solicitud.setFechaRespuesta(ahora);
        solicitud.setFechaUltimaActualizacion(ahora);
        SolicitudServicio guardada = solicitudServicioRepository.saveAndFlush(solicitud);
        return mapearAResponseDTO(guardada);
    }

    @Override
    @Transactional
    public SolicitudServicioResponseDTO rechazarSolicitud(String solicitudId, String usuarioAutenticadoId, RechazarSolicitudDTO request) {
        if (request == null || request.motivoRechazo() == null || request.motivoRechazo().trim().isBlank()) {
            throw new IllegalArgumentException("El motivo de rechazo es obligatorio");
        }

        SolicitudServicio solicitud = buscarSolicitud(solicitudId);
        String estadoActual = solicitud.getEstado();
        if (!"Pendiente".equals(estadoActual) && !esEstadoSugerido(estadoActual)) {
            throw new EstadoSolicitudInvalidoException("Solo se pueden rechazar solicitudes en estado 'Pendiente' o 'Sugerida'. Estado actual: " + estadoActual);
        }

        if ("Pendiente".equals(estadoActual)) {
            if (!solicitud.getProveedorId().equals(usuarioAutenticadoId)) {
                throw new AccesoDenegadoException("Solo el proveedor puede rechazar una solicitud en estado 'Pendiente'");
            }
            LocalDateTime ahora = LocalDateTime.now();
            solicitud.setEstado("Rechazada");
            solicitud.setMotivoRechazo(request.motivoRechazo().trim());
            solicitud.setMotivoCierre(request.motivoRechazo().trim());
            solicitud.setFechaRespuesta(ahora);
            solicitud.setFechaUltimaActualizacion(ahora);

            SolicitudServicio guardada = solicitudServicioRepository.saveAndFlush(solicitud);
            return mapearAResponseDTO(guardada);
        }

        if (!solicitud.getClienteId().equals(usuarioAutenticadoId)) {
            throw new AccesoDenegadoException("Solo el cliente puede rechazar la contrapropuesta");
        }
        return cancelarPorRechazoContrapropuesta(solicitud, request.motivoRechazo());
    }

    @Override
    @Transactional
    public SolicitudServicioResponseDTO rechazarContrapropuesta(
            String solicitudId,
            String clienteAutenticadoId,
            RechazarContrapropuestaDTO request
    ) {
        SolicitudServicio solicitud = solicitudServicioRepository.findByIdForUpdate(solicitudId)
                .orElseThrow(() -> new EntityNotFoundException("La solicitud especificada no existe"));
        if (!solicitud.getClienteId().equals(clienteAutenticadoId)) {
            throw new AccesoDenegadoException("No tiene autorización para responder esta contrapropuesta");
        }
        if (!esEstadoSugerido(solicitud.getEstado())) {
            throw new EstadoSolicitudInvalidoException("La solicitud ya no se encuentra en estado Sugerida");
        }

        String motivoOpcional = request != null ? request.motivo() : null;
        return cancelarPorRechazoContrapropuesta(solicitud, motivoOpcional);
    }

    private SolicitudServicioResponseDTO cancelarPorRechazoContrapropuesta(SolicitudServicio solicitud, String motivoOpcional) {
        String motivo = textoOpcional(motivoOpcional);
        if (motivo != null && motivo.length() > 255) {
            throw new IllegalArgumentException("El motivo no puede superar los 255 caracteres");
        }
        if (motivo == null) {
            motivo = "Contrapropuesta rechazada por el cliente";
        }
        LocalDateTime ahora = LocalDateTime.now();
        solicitud.setEstado("Cancelada");
        solicitud.setCanceladoPor("CLIENTE");
        solicitud.setMotivoCancelacion(motivo);
        solicitud.setMotivoCierre(motivo);
        solicitud.setFechaCancelacion(ahora);
        solicitud.setFechaRespuesta(ahora);
        solicitud.setFechaUltimaActualizacion(ahora);

        SolicitudServicio guardada = solicitudServicioRepository.saveAndFlush(solicitud);
        return mapearAResponseDTO(guardada);
    }

    @Override
    @Transactional
    public SolicitudServicioResponseDTO proponerContrapropuesta(String solicitudId, String usuarioAutenticadoId, ContrapropuestaSolicitudDTO request) {
        if (request == null || request.nuevaFechaHora() == null) {
            throw new IllegalArgumentException("La nueva fecha y hora propuesta es obligatoria");
        }

        SolicitudServicio solicitudInicial = solicitudServicioRepository.findById(solicitudId)
                .orElseThrow(() -> new EntityNotFoundException("La solicitud especificada no existe"));
        usuarioRepository.findByIdForUpdate(solicitudInicial.getProveedorId())
                .orElseThrow(() -> new EntityNotFoundException("El proveedor asociado a la solicitud no existe"));
        SolicitudServicio solicitud = solicitudServicioRepository.findByIdForUpdate(solicitudId)
                .orElseThrow(() -> new EntityNotFoundException("La solicitud especificada no existe"));
        if (!"Pendiente".equals(solicitud.getEstado())) {
            throw new EstadoSolicitudInvalidoException("Solo se pueden realizar contrapropuestas a solicitudes en estado 'Pendiente'. Estado actual: " + solicitud.getEstado());
        }

        if (!solicitud.getProveedorId().equals(usuarioAutenticadoId)) {
            throw new AccesoDenegadoException("Solo el proveedor puede realizar una contrapropuesta");
        }

        LocalDateTime nuevaInicio = request.nuevaFechaHora();
        LocalDateTime ahora = LocalDateTime.now();
        if (!nuevaInicio.isAfter(ahora)) {
            throw new IllegalArgumentException("La fecha de la contrapropuesta debe ser futura");
        }
        if (nuevaInicio.equals(solicitud.getFechaHoraInicio())) {
            throw new IllegalArgumentException("El horario sugerido debe ser diferente del horario solicitado");
        }

        LocalDateTime nuevaFin = nuevaInicio.plusMinutes(solicitud.getServicioDuracionMinutos());
        validarDisponibilidadProveedor(solicitud.getProveedorId(), nuevaInicio, nuevaFin, solicitud.getId());

        solicitud.setEstado(ESTADO_SUGERIDA);
        solicitud.setFechaContrapropuestaInicio(nuevaInicio);
        solicitud.setFechaContrapropuestaFin(nuevaFin);
        if (request.nota() != null && !request.nota().isBlank()) {
            solicitud.setNotaContrapropuesta(request.nota().trim());
        }
        solicitud.setFechaRespuesta(ahora);
        solicitud.setFechaUltimaActualizacion(ahora);

        SolicitudServicio guardada = solicitudServicioRepository.saveAndFlush(solicitud);
        return mapearAResponseDTO(guardada);
    }

    @Override
    @Transactional
    public SolicitudServicioResponseDTO cancelarSolicitud(String solicitudId, String usuarioAutenticadoId, CancelarSolicitudDTO request) {
        SolicitudServicio solicitud = buscarSolicitud(solicitudId);

        boolean esCliente = solicitud.getClienteId().equals(usuarioAutenticadoId);
        boolean esProveedor = solicitud.getProveedorId().equals(usuarioAutenticadoId);
        if (!esCliente && !esProveedor) {
            throw new AccesoDenegadoException("No tiene autorización para cancelar esta solicitud");
        }

        if (request == null || request.motivoCancelacion() == null || request.motivoCancelacion().trim().isEmpty()) {
            throw new IllegalArgumentException("El motivo de cancelación es obligatorio");
        }

        String motivo = request.motivoCancelacion().trim();
        if (motivo.length() > 255) {
            throw new IllegalArgumentException("El motivo de cancelación no puede superar los 255 caracteres");
        }

        String estadoActual = solicitud.getEstado();
        if (!"Pendiente".equals(estadoActual) && !"Aceptada".equals(estadoActual) && !esEstadoSugerido(estadoActual)) {
            throw new EstadoSolicitudInvalidoException("Solo se pueden cancelar solicitudes en estado 'Pendiente', 'Aceptada' o 'Sugerida'. Estado actual: " + estadoActual);
        }

        String canceladoPor = esCliente ? "CLIENTE" : "PROVEEDOR";
        LocalDateTime ahora = LocalDateTime.now();
        solicitud.setEstado("Cancelada");
        solicitud.setCanceladoPor(canceladoPor);
        solicitud.setMotivoCancelacion(motivo);
        solicitud.setMotivoCierre(motivo);
        solicitud.setFechaCancelacion(ahora);
        solicitud.setFechaUltimaActualizacion(ahora);

        SolicitudServicio guardada = solicitudServicioRepository.saveAndFlush(solicitud);
        return mapearAResponseDTO(guardada);
    }

    @Override
    @Transactional
    public SolicitudServicioResponseDTO completarSolicitud(String solicitudId, String usuarioAutenticadoId, CompletarSolicitudDTO request) {
        SolicitudServicio solicitud = solicitudServicioRepository.findByIdForUpdate(solicitudId)
                .orElseThrow(() -> new EntityNotFoundException("La solicitud especificada no existe"));
        if (!solicitud.getProveedorId().equals(usuarioAutenticadoId)) {
            throw new AccesoDenegadoException("Solo el proveedor asignado puede marcar esta reserva como completada");
        }
        if (!"Aceptada".equals(solicitud.getEstado())) {
            throw new EstadoSolicitudInvalidoException("Solo se pueden marcar como completadas reservas en estado 'Aceptada'. Estado actual: " + solicitud.getEstado());
        }

        LocalDateTime ahora = LocalDateTime.now();
        solicitud.setEstado("Completada");
        solicitud.setFechaCompletada(ahora);
        solicitud.setFechaUltimaActualizacion(ahora);
        if (request != null && request.observaciones() != null && !request.observaciones().isBlank()) {
            solicitud.setObservaciones(request.observaciones().trim());
        }

        SolicitudServicio guardada = solicitudServicioRepository.saveAndFlush(solicitud);
        return mapearAResponseDTO(guardada);
    }

    private SolicitudServicio buscarSolicitud(String solicitudId) {
        return solicitudServicioRepository.findById(solicitudId)
                .orElseThrow(() -> new EntityNotFoundException("La solicitud especificada no existe"));
    }

    private void validarDisponibilidadProveedor(String proveedorId, LocalDateTime inicio, LocalDateTime fin) {
        validarDisponibilidadProveedor(proveedorId, inicio, fin, null);
    }

    private void validarDisponibilidadProveedor(String proveedorId, LocalDateTime inicio, LocalDateTime fin, String solicitudIdExcluida) {
        validarFranjaDisponibilidadProveedor(proveedorId, inicio, fin);

        boolean tieneSolapamientoDirecto = existeSolapamiento(proveedorId, solicitudIdExcluida, fin, inicio);
        boolean tieneSolapamientoConMargen = existeSolapamiento(
                proveedorId,
                solicitudIdExcluida,
                fin.plusMinutes(MARGEN_TRANSICION_MINUTOS),
                inicio.minusMinutes(MARGEN_TRANSICION_MINUTOS)
        );

        if (tieneSolapamientoDirecto || tieneSolapamientoConMargen) {
            throw new HorarioNoDisponibleException("El horario solicitado no se encuentra disponible. Debe existir un margen de transición de 30 minutos entre citas consecutivas.");
        }
    }

    private boolean existeSolapamiento(String proveedorId, String solicitudIdExcluida, LocalDateTime fin, LocalDateTime inicio) {
        if (solicitudIdExcluida == null) {
            return solicitudServicioRepository.existsByProveedorIdAndEstadoInAndFechaHoraInicioLessThanAndFechaHoraFinGreaterThan(
                    proveedorId,
                    ESTADOS_RESERVA_ACTIVA,
                    fin,
                    inicio
            );
        }
        return solicitudServicioRepository.existsByProveedorIdAndEstadoInAndIdNotAndFechaHoraInicioLessThanAndFechaHoraFinGreaterThan(
                proveedorId,
                ESTADOS_RESERVA_ACTIVA,
                solicitudIdExcluida,
                fin,
                inicio
        );
    }

    private void validarFranjaDisponibilidadProveedor(String proveedorId, LocalDateTime inicio, LocalDateTime fin) {
        LocalDate fecha = inicio.toLocalDate();
        if (!inicio.isAfter(LocalDateTime.now(clock))) {
            throw new HorarioNoDisponibleException("El horario solicitado debe ser futuro");
        }
        if (!fin.toLocalDate().equals(fecha) || !fin.isAfter(inicio)) {
            throw new HorarioNoDisponibleException("El horario solicitado no se encuentra disponible. El servicio no puede superar las 23:59 del mismo día.");
        }

        if (inicio.getMinute() % PASO_SLOT_MINUTOS != 0 || inicio.getSecond() != 0 || inicio.getNano() != 0) {
            throw new HorarioNoDisponibleException("La hora de inicio debe corresponder a bloques exactos de 30 minutos (ej. 09:00, 09:30, 10:00) para evitar fragmentación de horarios.");
        }

        boolean periodoBloqueado = disponibilidadRepository
                .existsByProveedorIdAndTipoAndFechaInicioLessThanEqualAndFechaFinGreaterThanEqual(
                        proveedorId, "N", fecha, fecha);
        if (periodoBloqueado) {
            throw new HorarioNoDisponibleException("El horario solicitado no se encuentra disponible. El proveedor tiene un periodo no disponible registrado.");
        }

        String diaCodigo = obtenerCodigoDiaSemana(inicio.getDayOfWeek().getValue());
        List<Disponibilidad> franjas = disponibilidadRepository
                .findByProveedorIdAndTipoAndDiaSemana(proveedorId, "D", diaCodigo);
        if (franjas.isEmpty()) {
            throw new HorarioNoDisponibleException("El horario solicitado no se encuentra disponible para el proveedor seleccionado.");
        }

        boolean dentroDeFranja = franjas.stream().anyMatch(slot -> {
            if (slot.getHoraInicio() == null || slot.getHoraFin() == null) {
                return false;
            }
            LocalDateTime franjaInicio = LocalDateTime.of(fecha, slot.getHoraInicio());
            LocalDateTime franjaFin = LocalDateTime.of(fecha, slot.getHoraFin());
            return !inicio.isBefore(franjaInicio) && !fin.isAfter(franjaFin);
        });
        if (!dentroDeFranja) {
            throw new HorarioNoDisponibleException("El horario solicitado no se encuentra disponible para el proveedor seleccionado.");
        }
    }

    private boolean esEstadoSugerido(String estado) {
        return ESTADO_SUGERIDA.equals(estado) || ESTADO_CONTRAPROPUESTA_ANTERIOR.equals(estado);
    }

    private static String obtenerCodigoDiaSemana(int dayOfWeekValue) {
        return switch (dayOfWeekValue) {
            case 1 -> "L";
            case 2 -> "M";
            case 3 -> "W";
            case 4 -> "J";
            case 5 -> "V";
            case 6 -> "S";
            case 7 -> "D";
            default -> throw new IllegalArgumentException("Día de la semana no válido: " + dayOfWeekValue);
        };
    }

    private List<String> obtenerZonasOrientativasProveedor(String proveedorId, Proveedor proveedor) {
        PerfilProveedor perfil = perfilProveedorRepository != null
                ? perfilProveedorRepository.findById(proveedorId).orElse(null)
                : null;
        return extraerZonasOrientativas(perfil, proveedor);
    }

    private List<String> extraerZonasOrientativas(PerfilProveedor perfil, Proveedor proveedor) {
        if (perfil != null) {
            if (perfil.getZonasAtencion() == null || perfil.getZonasAtencion().isEmpty()) {
                return List.of();
            }
            return perfil.getZonasAtencion().stream()
                    .map(ZonaAtencion::getNombre)
                    .sorted(String.CASE_INSENSITIVE_ORDER)
                    .toList();
        }
        if (proveedor != null && proveedor.getZonaAtencion() != null && !proveedor.getZonaAtencion().isBlank()) {
            return List.of(proveedor.getZonaAtencion().trim());
        }
        return List.of();
    }

    private SolicitudServicioResponseDTO mapearAResponseDTO(SolicitudServicio s) {
        List<String> zonas = obtenerZonasOrientativasProveedor(s.getProveedorId(), null);
        return mapearAResponseDTO(s, zonas);
    }

    private SolicitudServicioResponseDTO mapearAResponseDTO(SolicitudServicio s, List<String> zonasOrientativas) {
        return SolicitudServicioResponseDTO.builder()
                .id(s.getId())
                .clienteId(s.getClienteId())
                .proveedorId(s.getProveedorId())
                .servicioId(s.getServicioId())
                .servicioNombre(s.getServicioNombre())
                .servicioPrecio(s.getServicioPrecio())
                .servicioDuracionMinutos(s.getServicioDuracionMinutos())
                .fechaHoraInicio(s.getFechaHoraInicio())
                .fechaHoraFin(s.getFechaHoraFin())
                .direccionAtencion(s.getDireccionAtencion())
                .barrio(s.getBarrio())
                .informacionComplementaria(s.getInformacionComplementaria())
                .observaciones(s.getObservaciones())
                .estado(s.getEstado())
                .motivoRechazo("Rechazada".equals(s.getEstado()) ? s.getMotivoRechazo() : null)
                .motivoCancelacion("Cancelada".equals(s.getEstado()) ? s.getMotivoCancelacion() : null)
                .fechaRespuesta(s.getFechaRespuesta())
                .fechaContrapropuestaInicio(s.getFechaContrapropuestaInicio())
                .fechaContrapropuestaFin(s.getFechaContrapropuestaFin())
                .notaContrapropuesta(s.getNotaContrapropuesta())
                .canceladoPor(s.getCanceladoPor())
                .fechaCancelacion(s.getFechaCancelacion())
                .fechaCompletada(s.getFechaCompletada())
                .zonasAtencionProveedor(zonasOrientativas)
                .notaOrientativaZona("Zonas de atención generales registradas por el especialista de carácter orientativo. No se calcula distancia ni se valida automáticamente cobertura geográfica; los horarios incluyen un margen estándar de 30 minutos entre citas en Santiago de Cali.")
                .fechaCreacion(s.getFechaCreacion())
                .fechaUltimaActualizacion(s.getFechaUltimaActualizacion())
                .version(s.getVersion())
                .build();
    }

    private DisponibilidadDTO mapearADisponibilidadDTO(Disponibilidad d) {
        return DisponibilidadDTO.builder()
                .id(d.getId())
                .proveedorId(d.getProveedorId())
                .diaSemana(d.getDiaSemana())
                .horaInicio(d.getHoraInicio())
                .horaFin(d.getHoraFin())
                .fechaInicio(d.getFechaInicio())
                .fechaFin(d.getFechaFin())
                .tipo(d.getTipo())
                .build();
    }

    private static String textoOpcional(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }
}
