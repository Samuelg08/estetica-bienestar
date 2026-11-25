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
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
public class SolicitudServicioServiceImpl implements ISolicitudServicioService {

    private static final String ESTADO_SUGERIDA = "Sugerida";
    private static final String ESTADO_CONTRAPROPUESTA_ANTERIOR = "Contrapropuesta";
    private static final Set<String> ESTADOS_SOLICITUD = Set.of("Pendiente", "Aceptada", "Rechazada", "Cancelada", "Completada", ESTADO_SUGERIDA, ESTADO_CONTRAPROPUESTA_ANTERIOR);
    private static final Set<String> ESTADOS_RESERVA_ACTIVA = Set.of("Pendiente", "Aceptada");
    private static final int ANTICIPACION_MINIMA_MINUTOS = 60;
    private static final int HORIZONTE_RESERVA_DIAS = 90;
    private static final int MAX_SOLICITUDES_ABIERTAS_CLIENTE = 3;
    private static final Set<String> ESTADOS_RESERVA_CONFIRMADA = Set.of("Aceptada");
    private static final Set<String> ORDENES_PERMITIDOS = Set.of("fechaCreacion", "fechaHoraInicio");
    private static final int TAMANO_MAXIMO_PAGINA = 50;
    private static final int PASO_SLOT_MINUTOS = 30;
    private static final int MARGEN_TRANSICION_MINUTOS = 30;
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
            PerfilProveedorRepository perfilProveedorRepository,
            Clock clock
    ) {
        this.solicitudServicioRepository = solicitudServicioRepository;
        this.disponibilidadRepository = disponibilidadRepository;
        this.proveedorRepository = proveedorRepository;
        this.servicioRepository = servicioRepository;
        this.usuarioRepository = usuarioRepository;
        this.perfilProveedorRepository = perfilProveedorRepository;
        this.clock = clock;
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

        Proveedor proveedor = proveedorRepository.findById(request.getProveedorId())
                .orElseThrow(() -> new EntityNotFoundException("El proveedor especificado no existe"));

        Servicio servicio = servicioRepository.findById(request.getServicioId())
                .orElseThrow(() -> new EntityNotFoundException("El servicio especificado no existe"));

        if (!servicio.getProveedorId().equals(proveedor.getId())) {
            throw new IllegalArgumentException("El servicio seleccionado no pertenece al proveedor especificado");
        }

        if (!"A".equalsIgnoreCase(servicio.getEstado()) && !"ACTIVO".equalsIgnoreCase(servicio.getEstado())) {
            throw new IllegalArgumentException("El servicio seleccionado no se encuentra activo");
        }

        LocalDateTime ahora = LocalDateTime.now(clock);
        LocalDateTime fechaHoraInicio = request.getFechaHora();
        if (fechaHoraInicio == null || fechaHoraInicio.isBefore(ahora) || fechaHoraInicio.isEqual(ahora)) {
            throw new IllegalArgumentException("La fecha de la cita debe ser futura");
        }
        if (fechaHoraInicio.isBefore(ahora.plusMinutes(ANTICIPACION_MINIMA_MINUTOS))) {
            throw new IllegalArgumentException("Las citas deben solicitarse con al menos " + ANTICIPACION_MINIMA_MINUTOS + " minutos de anticipación");
        }
        if (fechaHoraInicio.toLocalDate().isAfter(ahora.toLocalDate().plusDays(HORIZONTE_RESERVA_DIAS))) {
            throw new IllegalArgumentException("Solo se pueden solicitar citas dentro de los próximos " + HORIZONTE_RESERVA_DIAS + " días");
        }

        Integer duracionMinutos = servicio.getDuracionMinutos();
        LocalDateTime fechaHoraFin = fechaHoraInicio.plusMinutes(duracionMinutos);

        bloquearClienteYProveedor(usuarioAutenticadoId, proveedor.getId());
        validarAgendaCliente(usuarioAutenticadoId, fechaHoraInicio, fechaHoraFin, ahora);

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
                .direccionAtencion(request.getDireccion().trim())
                .barrio(request.getBarrio().trim())
                .informacionComplementaria(textoOpcional(request.getInformacionComplementaria()))
                .observaciones(textoOpcional(request.getObservaciones()))
                .estado("Pendiente")
                .fechaCreacion(ahora)
                .fechaUltimaActualizacion(ahora)
                .build();

        SolicitudServicio guardada = solicitudServicioRepository.saveAndFlush(solicitud);
        return mapearAResponseDTO(guardada, zonasOrientativas);
    }

    private void bloquearClienteYProveedor(String clienteId, String proveedorId) {
        for (String usuarioId : Stream.of(clienteId, proveedorId).distinct().sorted().toList()) {
            usuarioRepository.findByIdForUpdate(usuarioId)
                    .orElseThrow(() -> new EntityNotFoundException(usuarioId.equals(proveedorId)
                            ? "El proveedor especificado no existe"
                            : "El usuario autenticado no existe"));
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProveedorResumenDTO> listarProveedoresDisponibles() {
        Map<String, List<ServicioResponseDTO>> serviciosPorProveedor = servicioRepository.buscarActivos(null, null).stream()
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
                .collect(Collectors.groupingBy(ServicioResponseDTO::getProveedorId, LinkedHashMap::new, Collectors.toList()));
        if (serviciosPorProveedor.isEmpty()) {
            return List.of();
        }
        Set<String> conHorario = new HashSet<>(disponibilidadRepository.proveedoresConHorario(serviciosPorProveedor.keySet()));
        Map<String, PerfilProveedor> perfiles = perfilProveedorRepository == null ? Map.of()
                : perfilProveedorRepository.findAllById(serviciosPorProveedor.keySet()).stream()
                .collect(Collectors.toMap(PerfilProveedor::getProveedorId, perfil -> perfil));
        return proveedorRepository.findAllById(serviciosPorProveedor.keySet()).stream()
                .filter(proveedor -> conHorario.contains(proveedor.getId()))
                .map(proveedor -> {
                    PerfilProveedor perfil = perfiles.get(proveedor.getId());
                    List<String> zonas = perfil == null || perfil.getZonasAtencion() == null ? List.of()
                            : perfil.getZonasAtencion().stream()
                            .map(ZonaAtencion::getNombre)
                            .sorted(String.CASE_INSENSITIVE_ORDER)
                            .toList();
                    String descripcion = perfil != null && perfil.getDescripcionProfesional() != null
                            && !perfil.getDescripcionProfesional().isBlank() ? perfil.getDescripcionProfesional() : null;
                    return ProveedorResumenDTO.builder()
                            .id(proveedor.getId())
                            .nombreCompleto(proveedor.getNombreCompleto())
                            .zonaAtencion(zonas.isEmpty() ? null : String.join(", ", zonas))
                            .zonasAtencion(zonas)
                            .descripcionPerfil(descripcion)
                            .servicios(serviciosPorProveedor.get(proveedor.getId()))
                            .build();
                })
                .filter(resumen -> !resumen.getZonasAtencion().isEmpty())
                .sorted(Comparator.comparing(ProveedorResumenDTO::getNombreCompleto, String.CASE_INSENSITIVE_ORDER))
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

        if (!"A".equalsIgnoreCase(servicio.getEstado()) && !"ACTIVO".equalsIgnoreCase(servicio.getEstado())) {
            throw new IllegalArgumentException("El servicio seleccionado no se encuentra activo");
        }

        return calcularSlotsDisponibles(proveedorId, servicio.getDuracionMinutos(), fecha, null, ESTADOS_RESERVA_ACTIVA);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SlotHorarioDTO> consultarSlotsContrapropuesta(String solicitudId, String proveedorId, LocalDate fecha) {
        if (fecha == null) {
            throw new IllegalArgumentException("La fecha es obligatoria");
        }

        SolicitudServicio solicitud = buscarSolicitud(solicitudId);
        if (!solicitud.getProveedorId().equals(proveedorId)) {
            throw new AccesoDenegadoException("No tienes permiso para consultar horarios de esta solicitud");
        }
        if (!"Pendiente".equals(solicitud.getEstado()) && !esEstadoSugerido(solicitud.getEstado())) {
            throw new EstadoSolicitudInvalidoException("Solo se pueden consultar horarios para solicitudes pendientes o con una propuesta vigente");
        }

        return calcularSlotsContrapropuesta(solicitud, fecha);
    }

    private List<SlotHorarioDTO> calcularSlotsContrapropuesta(SolicitudServicio solicitud, LocalDate fecha) {
        return calcularSlotsDisponibles(
                solicitud.getProveedorId(),
                solicitud.getServicioDuracionMinutos(),
                fecha,
                solicitud.getId(),
                ESTADOS_RESERVA_CONFIRMADA
        ).stream()
                .filter(slot -> !LocalDateTime.of(fecha, LocalTime.parse(slot.getHoraInicio(), FORMATO_HORA))
                        .equals(solicitud.getFechaHoraInicio()))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<LocalDate> consultarFechasDisponiblesContrapropuesta(
            String solicitudId,
            String proveedorId,
            LocalDate desde,
            LocalDate hasta
    ) {
        if (desde == null || hasta == null || desde.isAfter(hasta)) {
            throw new IllegalArgumentException("El rango de fechas no es válido");
        }
        if (hasta.isAfter(desde.plusDays(30))) {
            throw new IllegalArgumentException("El rango máximo de consulta es de 31 días");
        }

        SolicitudServicio solicitud = buscarSolicitud(solicitudId);
        if (!solicitud.getProveedorId().equals(proveedorId)) {
            throw new AccesoDenegadoException("No tienes permiso para consultar horarios de esta solicitud");
        }
        if (!"Pendiente".equals(solicitud.getEstado()) && !esEstadoSugerido(solicitud.getEstado())) {
            throw new EstadoSolicitudInvalidoException("Solo se pueden consultar horarios para solicitudes pendientes o con una propuesta vigente");
        }

        List<LocalDate> fechasDisponibles = new ArrayList<>();
        for (LocalDate fecha = desde; !fecha.isAfter(hasta); fecha = fecha.plusDays(1)) {
            List<SlotHorarioDTO> slots = calcularSlotsContrapropuesta(solicitud, fecha);
            if (!slots.isEmpty()) {
                fechasDisponibles.add(fecha);
            }
        }
        return fechasDisponibles;
    }

    private List<SlotHorarioDTO> calcularSlotsDisponibles(
            String proveedorId,
            int duracionMinutos,
            LocalDate fecha,
            String solicitudIdExcluida,
            Set<String> estadosReserva
    ) {

        LocalDate hoy = LocalDate.now(clock);
        if (fecha.isBefore(hoy) || fecha.isAfter(hoy.plusDays(HORIZONTE_RESERVA_DIAS))) {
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

        List<SolicitudServicio> reservasActivas = solicitudServicioRepository
                .findByProveedorIdAndEstadoInAndFechaHoraInicioBetween(
                        proveedorId,
                        estadosReserva,
                        fecha.atStartOfDay().minusHours(24),
                        fecha.atTime(23, 59, 59)
                );
        if (reservasActivas == null) {
            reservasActivas = List.of();
        }
        if (solicitudIdExcluida != null) {
            reservasActivas = reservasActivas.stream()
                    .filter(reserva -> !solicitudIdExcluida.equals(reserva.getId()))
                    .toList();
        }
        LocalDateTime ahora = LocalDateTime.now(clock);
        List<SolicitudServicio> contrapropuestas = contrapropuestasVigentes(
                proveedorId, fecha.atStartOfDay().minusHours(24), fecha.plusDays(1).atStartOfDay(), solicitudIdExcluida);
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
                if (finPropuesto.toLocalDate().equals(fecha) && !cursor.isBefore(ahora.plusMinutes(ANTICIPACION_MINIMA_MINUTOS))) {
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
                    for (SolicitudServicio sugerida : contrapropuestas) {
                        if (sugerida.getFechaContrapropuestaInicio().isBefore(finConMargen)
                                && sugerida.getFechaContrapropuestaFin().isAfter(inicioConMargen)) {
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
        validarServicioSigueActivo(solicitud);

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
        if (!inicioReserva.isAfter(LocalDateTime.now(clock))) {
            throw new EstadoSolicitudInvalidoException("La propuesta de horario ya expiró. Puedes rechazarla o cancelar la solicitud.");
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

        LocalDateTime ahora = LocalDateTime.now(clock);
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
        SolicitudServicio solicitud = solicitudServicioRepository.findByIdForUpdate(solicitudId)
                .orElseThrow(() -> new EntityNotFoundException("La solicitud especificada no existe"));
        String estadoActual = solicitud.getEstado();
        if (esEstadoSugerido(estadoActual) && solicitud.getClienteId().equals(usuarioAutenticadoId)) {
            return cancelarPorRechazoContrapropuesta(solicitud, request != null ? request.motivoRechazo() : null);
        }
        if (request == null || request.motivoRechazo() == null || request.motivoRechazo().trim().isBlank()) {
            throw new IllegalArgumentException("El motivo de rechazo es obligatorio");
        }
        if (!"Pendiente".equals(estadoActual) && !esEstadoSugerido(estadoActual)) {
            throw new EstadoSolicitudInvalidoException("Solo se pueden rechazar solicitudes en estado 'Pendiente' o 'Sugerida'. Estado actual: " + estadoActual);
        }

        if ("Pendiente".equals(estadoActual)) {
            if (!solicitud.getProveedorId().equals(usuarioAutenticadoId)) {
                throw new AccesoDenegadoException("Solo el proveedor puede rechazar una solicitud en estado 'Pendiente'");
            }
            LocalDateTime ahora = LocalDateTime.now(clock);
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
        LocalDateTime ahora = LocalDateTime.now(clock);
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
        if (!"Pendiente".equals(solicitud.getEstado()) && !esEstadoSugerido(solicitud.getEstado())) {
            throw new EstadoSolicitudInvalidoException("Solo se pueden proponer o ajustar horarios en solicitudes 'Pendiente' o 'Sugerida'. Estado actual: " + solicitud.getEstado());
        }
        validarServicioSigueActivo(solicitud);

        if (!solicitud.getProveedorId().equals(usuarioAutenticadoId)) {
            throw new AccesoDenegadoException("Solo el proveedor puede realizar una contrapropuesta");
        }

        LocalDateTime nuevaInicio = request.nuevaFechaHora();
        LocalDateTime ahora = LocalDateTime.now(clock);
        if (!nuevaInicio.isAfter(ahora)) {
            throw new IllegalArgumentException("La fecha de la contrapropuesta debe ser futura");
        }
        if (nuevaInicio.equals(solicitud.getFechaHoraInicio())) {
            throw new IllegalArgumentException("El horario sugerido debe ser diferente del horario solicitado");
        }

        LocalDateTime nuevaFin = nuevaInicio.plusMinutes(solicitud.getServicioDuracionMinutos());
        validarDisponibilidadProveedor(
                solicitud.getProveedorId(),
                nuevaInicio,
                nuevaFin,
                solicitud.getId(),
                ESTADOS_RESERVA_CONFIRMADA
        );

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
        SolicitudServicio solicitud = solicitudServicioRepository.findByIdForUpdate(solicitudId)
                .orElseThrow(() -> new EntityNotFoundException("La solicitud especificada no existe"));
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
        if (esCliente) {
            if (!"Pendiente".equals(estadoActual) && !"Aceptada".equals(estadoActual) && !esEstadoSugerido(estadoActual)) {
                throw new EstadoSolicitudInvalidoException("Cliente solo puede cancelar solicitudes en estado 'Pendiente', 'Aceptada' o 'Sugerida'. Estado actual: " + estadoActual);
            }
        } else {
            if (!"Aceptada".equals(estadoActual)) {
                throw new EstadoSolicitudInvalidoException("Proveedor solo puede cancelar solicitudes en estado 'Aceptada'. Estado actual: " + estadoActual);
            }
        }

        LocalDateTime ahora = LocalDateTime.now(clock);
        if ("Aceptada".equals(estadoActual) && !solicitud.getFechaHoraInicio().isAfter(ahora)) {
            throw new EstadoSolicitudInvalidoException("La cita ya inició o pasó; no se puede cancelar. Si se prestó, márcala como completada.");
        }
        String canceladoPor = esCliente ? "CLIENTE" : "PROVEEDOR";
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

        LocalDateTime ahora = LocalDateTime.now(clock);
        if (solicitud.getFechaHoraInicio() != null && ahora.isBefore(solicitud.getFechaHoraInicio())) {
            throw new EstadoSolicitudInvalidoException("Solo puedes marcar la cita como completada a partir de su hora de inicio ("
                    + solicitud.getFechaHoraInicio().format(FORMATO_HORA) + " del " + solicitud.getFechaHoraInicio().toLocalDate() + ")");
        }
        solicitud.setEstado("Completada");
        solicitud.setFechaCompletada(ahora);
        solicitud.setFechaUltimaActualizacion(ahora);
        if (request != null && request.observaciones() != null && !request.observaciones().isBlank()) {
            solicitud.setObservacionesCierre(request.observaciones().trim());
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
        validarDisponibilidadProveedor(proveedorId, inicio, fin, solicitudIdExcluida, ESTADOS_RESERVA_ACTIVA);
    }

    private void validarDisponibilidadProveedor(
            String proveedorId,
            LocalDateTime inicio,
            LocalDateTime fin,
            String solicitudIdExcluida,
            Set<String> estadosReserva
    ) {
        validarFranjaDisponibilidadProveedor(proveedorId, inicio, fin);

        boolean tieneSolapamientoDirecto = existeSolapamiento(proveedorId, solicitudIdExcluida, estadosReserva, fin, inicio)
                || !contrapropuestasVigentes(proveedorId, inicio.minusMinutes(MARGEN_TRANSICION_MINUTOS),
                        fin.plusMinutes(MARGEN_TRANSICION_MINUTOS), solicitudIdExcluida).isEmpty();
        boolean tieneSolapamientoConMargen = existeSolapamiento(
                proveedorId,
                solicitudIdExcluida,
                estadosReserva,
                fin.plusMinutes(MARGEN_TRANSICION_MINUTOS),
                inicio.minusMinutes(MARGEN_TRANSICION_MINUTOS)
        );

        if (tieneSolapamientoDirecto || tieneSolapamientoConMargen) {
            throw new HorarioNoDisponibleException("El horario solicitado no se encuentra disponible. Debe existir un margen de transición de 30 minutos entre citas consecutivas.");
        }
    }

    private boolean existeSolapamiento(
            String proveedorId,
            String solicitudIdExcluida,
            Set<String> estadosReserva,
            LocalDateTime fin,
            LocalDateTime inicio
    ) {
        if (solicitudIdExcluida == null) {
            return solicitudServicioRepository.existsByProveedorIdAndEstadoInAndFechaHoraInicioLessThanAndFechaHoraFinGreaterThan(
                    proveedorId,
                    estadosReserva,
                    fin,
                    inicio
            );
        }
        return solicitudServicioRepository.existsByProveedorIdAndEstadoInAndIdNotAndFechaHoraInicioLessThanAndFechaHoraFinGreaterThan(
                proveedorId,
                estadosReserva,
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

    private void validarAgendaCliente(String clienteId, LocalDateTime inicio, LocalDateTime fin, LocalDateTime ahora) {
        List<SolicitudServicio> propias = solicitudServicioRepository.findByClienteId(clienteId);
        if (propias == null) {
            return;
        }
        boolean solapada = propias.stream()
                .filter(propia -> ESTADOS_RESERVA_ACTIVA.contains(propia.getEstado()) || esEstadoSugerido(propia.getEstado()))
                .anyMatch(propia -> propia.getFechaHoraInicio().isBefore(fin) && propia.getFechaHoraFin().isAfter(inicio));
        if (solapada) {
            throw new IllegalArgumentException("Ya tienes otra cita o solicitud activa que se cruza con ese horario");
        }
        long abiertas = propias.stream()
                .filter(propia -> "Pendiente".equals(propia.getEstado()) || esEstadoSugerido(propia.getEstado()))
                .filter(propia -> propia.getFechaHoraInicio().isAfter(ahora))
                .count();
        if (abiertas >= MAX_SOLICITUDES_ABIERTAS_CLIENTE) {
            throw new IllegalArgumentException("Puedes tener máximo " + MAX_SOLICITUDES_ABIERTAS_CLIENTE
                    + " solicitudes pendientes de respuesta a la vez. Espera la respuesta o cancela alguna.");
        }
    }

    private void validarServicioSigueActivo(SolicitudServicio solicitud) {
        servicioRepository.findById(solicitud.getServicioId())
                .filter(servicio -> !"ACTIVO".equalsIgnoreCase(servicio.getEstado()) && !"A".equalsIgnoreCase(servicio.getEstado()))
                .ifPresent(servicio -> {
                    throw new EstadoSolicitudInvalidoException("El servicio \"" + servicio.getNombre()
                            + "\" está inactivo: no se puede aceptar ni proponer otro horario. Puedes rechazar la solicitud.");
                });
    }

    private List<String> obtenerZonasOrientativasProveedor(String proveedorId, Proveedor proveedor) {
        if (perfilProveedorRepository != null) {
            PerfilProveedor perfil = perfilProveedorRepository.findById(proveedorId).orElse(null);
            if (perfil != null) {
                if (perfil.getZonasAtencion() == null || perfil.getZonasAtencion().isEmpty()) {
                    return List.of();
                }
                return perfil.getZonasAtencion().stream()
                        .map(ZonaAtencion::getNombre)
                        .sorted(String.CASE_INSENSITIVE_ORDER)
                        .toList();
            }
        }
        return List.of();
    }


    private SolicitudServicioResponseDTO mapearAResponseDTO(SolicitudServicio s) {
        List<String> zonas = obtenerZonasOrientativasProveedor(s.getProveedorId(), null);
        return mapearAResponseDTO(s, zonas);
    }

    private List<SolicitudServicio> contrapropuestasVigentes(String proveedorId, LocalDateTime desde, LocalDateTime hasta, String excluirId) {
        List<SolicitudServicio> encontradas = solicitudServicioRepository.buscarContrapropuestasVigentes(proveedorId, desde, hasta, LocalDateTime.now(clock));
        if (encontradas == null) {
            return List.of();
        }
        return encontradas.stream()
                .filter(sugerida -> excluirId == null || !excluirId.equals(sugerida.getId()))
                .filter(sugerida -> sugerida.getFechaContrapropuestaInicio() != null && sugerida.getFechaContrapropuestaFin() != null)
                .toList();
    }

    private SolicitudServicioResponseDTO mapearAResponseDTO(SolicitudServicio s, List<String> zonasOrientativas) {
        Proveedor proveedor = s.getProveedorId() == null ? null : proveedorRepository.findById(s.getProveedorId()).orElse(null);
        boolean citaConfirmada = "Aceptada".equals(s.getEstado()) || "Completada".equals(s.getEstado());
        return SolicitudServicioResponseDTO.builder()
                .id(s.getId())
                .clienteId(s.getClienteId())
                .proveedorId(s.getProveedorId())
                .proveedorNombre(proveedor != null ? proveedor.getNombreCompleto() : null)
                .proveedorTitulo(proveedor != null ? proveedor.getTituloProfesional() : null)
                .proveedorTelefono(proveedor != null && citaConfirmada ? proveedor.getTelefono() : null)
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
                .observacionesCierre(s.getObservacionesCierre())
                .zonasAtencionProveedor(zonasOrientativas)
                .notaOrientativaZona("Zonas de atención generales registradas por el especialista de carácter orientativo. No se calcula distancia ni se valida automáticamente cobertura geográfica.")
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
