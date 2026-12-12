package com.netcom.helpdesk.service;

import com.netcom.helpdesk.dto.TicketRegistroFormDto;
import com.netcom.helpdesk.entity.ComentarioTicket;
import com.netcom.helpdesk.entity.EstadoTicket;
import com.netcom.helpdesk.entity.EstadoUsuario;
import com.netcom.helpdesk.entity.EvidenciaTicket;
import com.netcom.helpdesk.entity.ParametroSla;
import com.netcom.helpdesk.entity.PrioridadTicket;
import com.netcom.helpdesk.entity.RolUsuario;
import com.netcom.helpdesk.entity.Ticket;
import com.netcom.helpdesk.entity.Usuario;
import com.netcom.helpdesk.repository.ComentarioTicketRepository;
import com.netcom.helpdesk.repository.ParametroSlaRepository;
import com.netcom.helpdesk.repository.TicketRepository;
import com.netcom.helpdesk.repository.UsuarioRepository;
import java.text.Normalizer;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class TicketService {

    public static final int MINUTOS_VENTANA_DUPLICADOS = 30;
    public static final int DIAS_PLAZO_REAPERTURA = 5;

    public static final List<String> CATEGORIAS_OFICIALES = List.of(
            "Hardware",
            "Software",
            "Redes y Conectividad",
            "Periféricos y Telefonía",
            "Accesos y Correo"
    );

    public static final Map<String, String> CATEGORIAS_CON_DESCRIPCION;

    static {
        Map<String, String> mapa = new LinkedHashMap<>();
        mapa.put("Hardware", "Hardware (Computador, monitor, impresora, escáner, UPS, teclado, mouse, no enciende)");
        mapa.put("Software", "Software (Windows, Office, Adobe Reader, Historia Clínica / Sistema GD, drivers de impresora, antivirus)");
        mapa.put("Redes y Conectividad", "Redes y Conectividad (Cableado suelto o dañado, sin red por cable, sin Wi-Fi, red lenta, carpetas compartidas)");
        mapa.put("Periféricos y Telefonía", "Periféricos y Telefonía (Teléfono IP, extensión, diadema, lector de códigos, cámara web)");
        mapa.put("Accesos y Correo", "Accesos y Correo (Cuenta de red, correo institucional, permisos de carpetas, bloqueo de usuario)");
        CATEGORIAS_CON_DESCRIPCION = Collections.unmodifiableMap(mapa);
    }

    public static final List<EstadoTicket> ESTADOS_ACTIVOS = List.of(
            EstadoTicket.ABIERTO,
            EstadoTicket.EN_PROCESO,
            EstadoTicket.PENDIENTE_INFORMACION,
            EstadoTicket.REABIERTO
    );

    private static final List<EstadoTicket> ESTADOS_ABIERTOS = List.of(
            EstadoTicket.ABIERTO,
            EstadoTicket.REABIERTO
    );

    private static final List<EstadoTicket> ESTADOS_EN_PROCESO = List.of(
            EstadoTicket.EN_PROCESO,
            EstadoTicket.PENDIENTE_INFORMACION
    );

    private static final List<PrioridadTicket> PRIORIDADES_URGENTES = List.of(
            PrioridadTicket.ALTA,
            PrioridadTicket.CRITICA
    );

    private static final List<RolUsuario> ROLES_TI = List.of(
            RolUsuario.ADMINISTRADOR_TI,
            RolUsuario.INGENIERO_SOPORTE
    );

    private static final Set<String> PALABRAS_COMUNES = Set.of(
            "para", "pero", "como", "esta", "este", "esto", "unos", "unas",
            "sobre", "desde", "tiene", "tengo", "puede", "puedo", "falla", "error", "problema"
    );

    private static final Object BLOQUEO_CONSECUTIVO_TICKET = new Object();

    private final TicketRepository ticketRepository;
    private final UsuarioRepository usuarioRepository;
    private final ParametroSlaRepository parametroSlaRepository;
    private final ComentarioTicketRepository comentarioTicketRepository;
    private final ValidadorArchivosService validadorArchivosService;
    private final EvidenciaService evidenciaService;
    private final NotificacionService notificacionService;
    private final BitacoraService bitacoraService;

    public TicketService(
            TicketRepository ticketRepository,
            UsuarioRepository usuarioRepository,
            ParametroSlaRepository parametroSlaRepository,
            ComentarioTicketRepository comentarioTicketRepository,
            ValidadorArchivosService validadorArchivosService,
            EvidenciaService evidenciaService,
            NotificacionService notificacionService,
            BitacoraService bitacoraService) {
        this.ticketRepository = ticketRepository;
        this.usuarioRepository = usuarioRepository;
        this.parametroSlaRepository = parametroSlaRepository;
        this.comentarioTicketRepository = comentarioTicketRepository;
        this.validadorArchivosService = validadorArchivosService;
        this.evidenciaService = evidenciaService;
        this.notificacionService = notificacionService;
        this.bitacoraService = bitacoraService;
    }

    public record SlaEstadoInfo(
            String codigo,
            String etiqueta,
            int porcentaje
    ) {
    }

    public record BandejaPersonalResultado(
            List<Ticket> tickets,
            long totalSinAnulados,
            long totalAbiertos,
            long totalEnProceso,
            long totalResueltos
    ) {
    }

    public record BandejaGlobalResultado(
            List<Ticket> tickets,
            Map<Long, SlaEstadoInfo> semaforoSlaPorTicket,
            long totalRegistrados,
            long totalActivos,
            long totalSinIniciar,
            long totalUrgentesCriticos,
            long totalEnRiesgoOVencidos
    ) {
    }

    public record ResumenTicketResultado(
            Ticket ticket,
            List<EvidenciaTicket> evidencias
    ) {
    }

    public record ExpedienteTicketResultado(
            Ticket ticket,
            List<EvidenciaTicket> evidencias,
            List<ComentarioTicket> comentarios,
            SlaEstadoInfo slaInfo,
            boolean esPersonalTi,
            boolean esAdminTi,
            boolean esTitular,
            boolean puedeComentar,
            boolean puedeConfirmarEntregaInfo,
            boolean puedeResolver,
            boolean puedeAnular,
            boolean puedeReabrir,
            boolean plazoReaperturaVencido,
            List<EstadoTicket> estadosManualesPermitidos,
            List<Usuario> tecnicosActivos
    ) {
    }

    @Transactional(readOnly = true)
    public Usuario obtenerSolicitanteConUbicacion(String usuarioRed) {
        return usuarioRepository.findWithUbicacionByUsuarioRedIgnoreCase(usuarioRed)
                .orElseThrow(() -> new IllegalStateException("No se encontró el usuario autenticado."));
    }

    @Transactional(readOnly = true)
    public List<Usuario> listarTecnicosActivos() {
        return usuarioRepository.findByRolInAndEstadoOrderByNombresApellidosAsc(ROLES_TI, EstadoUsuario.ACTIVO);
    }

    /**
     * Busca posibles tickets duplicados registrados en los últimos 30 minutos (RF-23).
     */
    @Transactional(readOnly = true)
    public List<Ticket> buscarPosiblesDuplicados(
            Usuario solicitante,
            String categoria,
            String asunto) {
        if (solicitante == null || solicitante.getArea() == null
                || categoria == null || categoria.isBlank()
                || asunto == null || asunto.isBlank()) {
            return List.of();
        }

        LocalDateTime desde = LocalDateTime.now().minusMinutes(MINUTOS_VENTANA_DUPLICADOS);
        List<Ticket> candidatos = ticketRepository.buscarCandidatosDuplicados(
                solicitante.getId(),
                solicitante.getArea().getId(),
                categoria.trim(),
                ESTADOS_ACTIVOS,
                desde
        );

        return candidatos.stream()
                .filter(candidato -> esAsuntoSimilar(asunto, candidato.getAsunto()))
                .toList();
    }

    /**
     * Registra un ticket de soporte de forma transaccional (RF-19 a RF-22, RF-40, RNF-11, RNF-19, RNF-37, RNF-38).
     */
    @Transactional
    public Ticket crearTicket(
            String usuarioRedAutenticado,
            TicketRegistroFormDto dto,
            MultipartFile archivoEvidencia,
            String ipOrigen) {

        Usuario solicitante = obtenerSolicitanteConUbicacion(usuarioRedAutenticado);

        if (dto.getCategoria() == null || dto.getCategoria().isBlank()) {
            throw new IllegalArgumentException("Debe seleccionar una categoría técnica.");
        }
        String categoriaLimpia = dto.getCategoria().trim();
        if (!CATEGORIAS_OFICIALES.contains(categoriaLimpia)) {
            throw new IllegalArgumentException("La categoría técnica seleccionada no es válida.");
        }
        if (dto.getPrioridadSugerida() == null) {
            throw new IllegalArgumentException("Debe seleccionar una prioridad sugerida.");
        }
        if (dto.getAsunto() == null || dto.getAsunto().isBlank()) {
            throw new IllegalArgumentException("El asunto breve del incidente es obligatorio.");
        }
        if (dto.getDescripcion() == null || dto.getDescripcion().isBlank()) {
            throw new IllegalArgumentException("La descripción detallada del fallo es obligatoria.");
        }

        boolean tieneEvidencia = archivoEvidencia != null && !archivoEvidencia.isEmpty();
        if (tieneEvidencia) {
            validadorArchivosService.validar(archivoEvidencia);
        }

        LocalDateTime ahora = LocalDateTime.now();
        int minutosResolucion = obtenerMinutosResolucionSla(dto.getPrioridadSugerida());

        Ticket guardado;
        synchronized (BLOQUEO_CONSECUTIVO_TICKET) {
            Ticket ticket = new Ticket();
            ticket.setCodigoTicket(generarCodigoTicketConsecutivo());
            ticket.setSolicitante(solicitante);
            ticket.setSede(solicitante.getSede());
            ticket.setArea(solicitante.getArea());
            ticket.setCategoria(categoriaLimpia);
            ticket.setPrioridadSugerida(dto.getPrioridadSugerida());
            ticket.setPrioridadAprobada(dto.getPrioridadSugerida());
            ticket.setAsunto(dto.getAsunto().trim());
            ticket.setDescripcion(dto.getDescripcion().trim());
            ticket.setEstado(EstadoTicket.ABIERTO);
            ticket.setFechaCreacion(ahora);
            ticket.setFechaLimiteSla(ahora.plusMinutes(minutosResolucion));

            guardado = ticketRepository.saveAndFlush(ticket);
        }

        String detalleEvidencia = "sin evidencia adjunta";
        if (tieneEvidencia) {
            EvidenciaTicket evidenciaGuardada = evidenciaService.guardarEvidencia(guardado, solicitante, archivoEvidencia);
            detalleEvidencia = "con evidencia adjunta '" + evidenciaGuardada.getNombreOriginal() + "'";
        }

        // RF-39: Aviso interno de apertura al solicitante
        notificacionService.crearNotificacion(
                solicitante,
                guardado,
                "TICKET_CREADO",
                "Su ticket " + guardado.getCodigoTicket() + " (" + guardado.getAsunto()
                        + ") fue registrado con prioridad " + guardado.getPrioridadSugerida().name()
                        + " en estado ABIERTO."
        );

        // RF-40: Alerta interna a TI según prioridad del nuevo ticket
        notificacionService.notificarEquipoTiPorPrioridad(guardado);

        bitacoraService.registrar(
                solicitante,
                "TICKET_CREADO",
                "TICKET",
                guardado.getCodigoTicket(),
                "Ticket " + guardado.getCodigoTicket() + " creado por '" + solicitante.getUsuarioRed()
                        + "' en sede '" + solicitante.getSede().getNombre()
                        + "', área '" + solicitante.getArea().getNombre()
                        + "', categoría '" + guardado.getCategoria()
                        + "', prioridad sugerida " + guardado.getPrioridadSugerida().name()
                        + " (" + detalleEvidencia + ").",
                ipOrigen
        );

        return guardado;
    }

    @Transactional(readOnly = true)
    public BandejaPersonalResultado listarBandejaSolicitante(
            String usuarioRed,
            String texto,
            EstadoTicket estado,
            PrioridadTicket prioridad,
            LocalDate fechaInicio,
            LocalDate fechaFin) {
        Usuario solicitante = obtenerSolicitanteConUbicacion(usuarioRed);
        Long uid = solicitante.getId();

        String filtroTexto = (texto == null || texto.isBlank()) ? null : texto.trim();
        LocalDateTime desde = fechaInicio != null ? fechaInicio.atStartOfDay() : null;
        LocalDateTime hasta = fechaFin != null ? fechaFin.atTime(LocalTime.MAX) : null;
        List<Ticket> tickets = ticketRepository.buscarTicketsSolicitante(uid, filtroTexto, estado, prioridad, desde, hasta);

        long totalSinAnulados = ticketRepository.countBySolicitanteIdAndEstadoNot(uid, EstadoTicket.ANULADO);
        long totalAbiertos = ticketRepository.countBySolicitanteIdAndEstadoIn(uid, ESTADOS_ABIERTOS);
        long totalEnProceso = ticketRepository.countBySolicitanteIdAndEstadoIn(uid, ESTADOS_EN_PROCESO);
        long totalResueltos = ticketRepository.countBySolicitanteIdAndEstadoIn(uid, List.of(EstadoTicket.RESUELTO));

        return new BandejaPersonalResultado(tickets, totalSinAnulados, totalAbiertos, totalEnProceso, totalResueltos);
    }

    /**
     * Bandeja Global TI centralizada de las 3 sedes (RF-28, RF-29, RF-30).
     */
    @Transactional(readOnly = true)
    public BandejaGlobalResultado listarBandejaGlobal(
            String texto,
            EstadoTicket estado,
            PrioridadTicket prioridad,
            Long sedeId,
            Long areaId,
            Long tecnicoId,
            boolean sinAsignar,
            boolean incluirAnulados,
            String categoria,
            String codigoEquipo,
            LocalDate fechaInicio,
            LocalDate fechaFin) {

        String filtroTexto = (texto == null || texto.isBlank()) ? null : texto.trim();
        String filtroCategoria = (categoria == null || categoria.isBlank()) ? null : categoria.trim();
        String filtroEquipo = (codigoEquipo == null || codigoEquipo.isBlank()) ? null : codigoEquipo.trim();
        LocalDateTime desde = fechaInicio != null ? fechaInicio.atStartOfDay() : null;
        LocalDateTime hasta = fechaFin != null ? fechaFin.atTime(LocalTime.MAX) : null;
        boolean mostrarAnulados = incluirAnulados || estado == EstadoTicket.ANULADO;
        Long filtroTecnicoId = sinAsignar ? null : tecnicoId;

        List<Ticket> tickets = ticketRepository.buscarBandejaGlobal(
                filtroTexto,
                estado,
                mostrarAnulados,
                EstadoTicket.ANULADO,
                prioridad,
                sedeId,
                areaId,
                filtroTecnicoId,
                sinAsignar,
                filtroCategoria,
                filtroEquipo,
                desde,
                hasta
        );

        Map<PrioridadTicket, Integer> umbralesSla = obtenerMapaUmbralAlertaSla();
        LocalDateTime ahora = LocalDateTime.now();

        Map<Long, SlaEstadoInfo> semaforoPorTicket = new LinkedHashMap<>();
        for (Ticket t : tickets) {
            semaforoPorTicket.put(t.getId(), calcularEstadoSla(t, umbralesSla, ahora));
        }

        // RF-29: 4 totalizadores globales oficiales
        long totalRegistrados = ticketRepository.countByEstadoNot(EstadoTicket.ANULADO);
        long totalActivos = ticketRepository.countByEstadoIn(ESTADOS_ACTIVOS);
        long totalSinIniciar = ticketRepository.countByEstadoIn(ESTADOS_ABIERTOS);
        long totalUrgentesCriticos = ticketRepository.countByEstadoInAndPrioridadAprobadaIn(
                ESTADOS_ACTIVOS,
                PRIORIDADES_URGENTES
        );

        // Indicador operativo adicional: tickets activos en riesgo (>= umbral) o vencidos SLA
        List<Ticket> activosSla = ticketRepository.findActivosConSla(ESTADOS_ACTIVOS);
        long totalEnRiesgoOVencidos = activosSla.stream()
                .map(t -> calcularEstadoSla(t, umbralesSla, ahora))
                .filter(info -> "RIESGO".equals(info.codigo()) || "VENCIDO".equals(info.codigo()))
                .count();

        return new BandejaGlobalResultado(
                tickets,
                semaforoPorTicket,
                totalRegistrados,
                totalActivos,
                totalSinIniciar,
                totalUrgentesCriticos,
                totalEnRiesgoOVencidos
        );
    }

    @Transactional(readOnly = true)
    public ResumenTicketResultado obtenerResumenTicketSeguro(Long ticketId, String usuarioRedAutenticado) {
        Ticket ticket = obtenerTicketAutorizado(ticketId, usuarioRedAutenticado);
        List<EvidenciaTicket> evidencias = evidenciaService.listarPorTicket(ticketId);
        return new ResumenTicketResultado(ticket, evidencias);
    }

    /**
     * Valida control de acceso al ticket (dueño o personal TI; caso contrario HTTP 403 - RNF-32).
     */
    @Transactional(readOnly = true)
    public Ticket obtenerTicketAutorizado(Long ticketId, String usuarioRedAutenticado) {
        Ticket ticket = ticketRepository.findWithRelacionesById(ticketId)
                .orElseThrow(() -> new IllegalArgumentException("El ticket solicitado no existe."));

        Usuario actor = obtenerUsuarioAutenticado(usuarioRedAutenticado);
        boolean esPersonalTi = esPersonalTi(actor);
        boolean esTitular = esTitularTicket(ticket, actor);

        if (!esPersonalTi && !esTitular) {
            throw new AccessDeniedException("No tiene permisos para acceder a este ticket.");
        }
        return ticket;
    }

    /**
     * Carga el expediente completo adaptado al rol (aislamiento estricto de notas internas - RF-25, RF-35).
     */
    @Transactional(readOnly = true)
    public ExpedienteTicketResultado obtenerExpedienteCompleto(Long ticketId, String usuarioRedAutenticado) {
        Ticket ticket = obtenerTicketAutorizado(ticketId, usuarioRedAutenticado);
        Usuario actor = obtenerUsuarioAutenticado(usuarioRedAutenticado);

        boolean esTi = esPersonalTi(actor);
        boolean esAdmin = actor.getRol() == RolUsuario.ADMINISTRADOR_TI;
        boolean esTitular = esTitularTicket(ticket, actor);

        // RF-25 y RF-35: El solicitante NUNCA recibe notas internas desde el servidor
        List<ComentarioTicket> comentarios = esTi
                ? comentarioTicketRepository.findByTicketIdOrderByCreadoEnAsc(ticketId)
                : comentarioTicketRepository.findByTicketIdAndEsInternoFalseOrderByCreadoEnAsc(ticketId);

        List<EvidenciaTicket> evidencias = evidenciaService.listarPorTicket(ticketId);

        Map<PrioridadTicket, Integer> umbralesSla = obtenerMapaUmbralAlertaSla();
        SlaEstadoInfo slaInfo = calcularEstadoSla(ticket, umbralesSla, LocalDateTime.now());

        EstadoTicket estado = ticket.getEstado();
        boolean esActivo = ESTADOS_ACTIVOS.contains(estado);

        boolean puedeComentar = esActivo;
        boolean puedeConfirmarEntregaInfo = !esTi && esTitular && estado == EstadoTicket.PENDIENTE_INFORMACION;
        boolean puedeResolver = esTi && (estado == EstadoTicket.EN_PROCESO
                || estado == EstadoTicket.PENDIENTE_INFORMACION
                || estado == EstadoTicket.REABIERTO);
        boolean puedeAnular = esAdmin && estado != EstadoTicket.RESUELTO && estado != EstadoTicket.ANULADO;

        boolean dentroPlazoReapertura = ticket.getFechaResolucion() != null
                && !LocalDateTime.now().isAfter(ticket.getFechaResolucion().plusDays(DIAS_PLAZO_REAPERTURA));
        boolean puedeReabrir = esTitular && estado == EstadoTicket.RESUELTO && dentroPlazoReapertura;
        boolean plazoReaperturaVencido = esTitular && estado == EstadoTicket.RESUELTO && !dentroPlazoReapertura;

        List<EstadoTicket> estadosManualesPermitidos = esTi
                ? obtenerEstadosManualesPermitidos(estado)
                : List.of();

        List<Usuario> tecnicosActivos = esTi ? listarTecnicosActivos() : List.of();

        return new ExpedienteTicketResultado(
                ticket,
                evidencias,
                comentarios,
                slaInfo,
                esTi,
                esAdmin,
                esTitular,
                puedeComentar,
                puedeConfirmarEntregaInfo,
                puedeResolver,
                puedeAnular,
                puedeReabrir,
                plazoReaperturaVencido,
                estadosManualesPermitidos,
                tecnicosActivos
        );
    }

    // =========================================================================
    // RF-31: Asignar / Tomar / Reasignar ticket (Solo TI)
    // =========================================================================

    @Transactional
    public void asignarTicket(
            Long ticketId,
            Long tecnicoDestinoId,
            String usuarioRedActor,
            String ipOrigen) {
        Usuario actor = exigirPersonalTi(usuarioRedActor);
        Ticket ticket = obtenerTicketPorId(ticketId);
        exigirTicketNoCerrado(ticket);

        Usuario tecnicoDestino;
        if (tecnicoDestinoId == null) {
            tecnicoDestino = actor; // Autoasignación ("Tomarme ticket")
        } else {
            tecnicoDestino = usuarioRepository.findById(tecnicoDestinoId)
                    .orElseThrow(() -> new IllegalArgumentException("El técnico seleccionado no existe."));
            if (tecnicoDestino.getEstado() != EstadoUsuario.ACTIVO || !esPersonalTi(tecnicoDestino)) {
                throw new IllegalArgumentException(
                        "El técnico destino debe estar ACTIVO y pertenecer al área de Soporte TI.");
            }
        }

        boolean eraPrimeraAsignacion = (ticket.getTecnicoAsignado() == null);
        String tecnicoAnteriorNombre = ticket.getTecnicoAsignado() != null
                ? ticket.getTecnicoAsignado().getUsuarioRed()
                : "Sin asignar";

        ticket.setTecnicoAsignado(tecnicoDestino);
        if (ticket.getFechaAsignacion() == null) {
            ticket.setFechaAsignacion(LocalDateTime.now());
        }
        boolean cambioAEnProceso = false;
        if (ticket.getEstado() == EstadoTicket.ABIERTO) {
            ticket.setEstado(EstadoTicket.EN_PROCESO);
            cambioAEnProceso = true;
        }
        ticketRepository.save(ticket);

        // Notificar al técnico destino (si no fue autoasignado)
        notificacionService.crearNotificacion(
                tecnicoDestino,
                ticket,
                "TICKET_ASIGNADO",
                "Se le ha asignado el ticket " + ticket.getCodigoTicket() + " (" + ticket.getAsunto() + ").",
                actor.getId()
        );

        // Notificar al solicitante en la primera asignación
        if (eraPrimeraAsignacion) {
            notificacionService.crearNotificacion(
                    ticket.getSolicitante(),
                    ticket,
                    "TICKET_EN_PROCESO",
                    "Su ticket " + ticket.getCodigoTicket() + " fue asignado a "
                            + tecnicoDestino.getNombresApellidos()
                            + (cambioAEnProceso ? " y pasó a estado EN PROCESO." : "."),
                    actor.getId()
            );
        }

        bitacoraService.registrar(
                actor,
                "TICKET_ASIGNADO",
                "TICKET",
                ticket.getCodigoTicket(),
                "Ticket " + ticket.getCodigoTicket() + " asignado de '" + tecnicoAnteriorNombre
                        + "' a '" + tecnicoDestino.getUsuarioRed() + "' por '" + actor.getUsuarioRed()
                        + "'" + (cambioAEnProceso ? " (estado actualizado a EN_PROCESO)." : "."),
                ipOrigen
        );
    }

    // =========================================================================
    // RF-32: Cambio de prioridad justificado y recálculo SLA (Solo TI)
    // =========================================================================

    @Transactional
    public void cambiarPrioridad(
            Long ticketId,
            PrioridadTicket nuevaPrioridad,
            String motivoCambio,
            String usuarioRedActor,
            String ipOrigen) {
        Usuario actor = exigirPersonalTi(usuarioRedActor);
        Ticket ticket = obtenerTicketPorId(ticketId);
        exigirTicketNoCerrado(ticket);

        if (nuevaPrioridad == null) {
            throw new IllegalArgumentException("Debe seleccionar la nueva prioridad aprobada.");
        }
        if (motivoCambio == null || motivoCambio.isBlank()) {
            throw new IllegalArgumentException("Debe indicar obligatoriamente el motivo del cambio de prioridad.");
        }
        if (nuevaPrioridad == ticket.getPrioridadAprobada()) {
            throw new IllegalArgumentException("La prioridad seleccionada ya es la prioridad vigente del ticket.");
        }

        PrioridadTicket prioridadAnterior = ticket.getPrioridadAprobada();
        String motivoLimpio = truncar(motivoCambio.trim(), 300);

        // Conservar prioridadSugerida intacta y actualizar prioridadAprobada + SLA
        ticket.setPrioridadAprobada(nuevaPrioridad);
        ticket.setMotivoCambioPrioridad(motivoLimpio);

        int nuevosMinutosResolucion = obtenerMinutosResolucionSla(nuevaPrioridad);
        LocalDateTime nuevaFechaLimite = ticket.getFechaCreacion().plusMinutes(nuevosMinutosResolucion);
        ticket.setFechaLimiteSla(nuevaFechaLimite);

        // Reajustar banderas SLA si el nuevo límite vuelve a quedar por debajo del umbral
        LocalDateTime ahora = LocalDateTime.now();
        if (ahora.isBefore(nuevaFechaLimite)) {
            ticket.setAlertaSla100Enviada(Boolean.FALSE);
            int umbral = obtenerMapaUmbralAlertaSla().getOrDefault(nuevaPrioridad, 75);
            int porcentaje = calcularPorcentajeTranscurrido(ticket.getFechaCreacion(), nuevaFechaLimite, ahora);
            if (porcentaje < umbral) {
                ticket.setAlertaSla75Enviada(Boolean.FALSE);
            }
        }

        ticketRepository.save(ticket);

        notificacionService.crearNotificacion(
                ticket.getSolicitante(),
                ticket,
                "PRIORIDAD_ACTUALIZADA",
                "La prioridad aprobada de su ticket " + ticket.getCodigoTicket() + " cambió de "
                        + prioridadAnterior.name() + " a " + nuevaPrioridad.name()
                        + ". Motivo: " + motivoLimpio,
                actor.getId()
        );

        notificacionService.notificarCambioPrioridadTi(ticket, actor, prioridadAnterior, nuevaPrioridad);

        bitacoraService.registrar(
                actor,
                "TICKET_PRIORIDAD_CAMBIADA",
                "TICKET",
                ticket.getCodigoTicket(),
                "Prioridad aprobada del ticket " + ticket.getCodigoTicket() + " modificada de "
                        + prioridadAnterior.name() + " a " + nuevaPrioridad.name()
                        + " por '" + actor.getUsuarioRed() + "'. Motivo: " + motivoLimpio + " (RF-32).",
                ipOrigen
        );
    }

    /**
     * Corrección auditada de la categoría técnica de un ticket (RF-32).
     */
    @Transactional
    public void cambiarCategoria(
            Long ticketId,
            String nuevaCategoria,
            String motivoCambio,
            String usuarioRedActor,
            String ipOrigen) {
        Usuario actor = exigirPersonalTi(usuarioRedActor);
        Ticket ticket = obtenerTicketPorId(ticketId);
        exigirTicketNoCerrado(ticket);

        if (nuevaCategoria == null || nuevaCategoria.isBlank()) {
            throw new IllegalArgumentException("Debe seleccionar la nueva categoría técnica.");
        }
        String categoriaLimpia = nuevaCategoria.trim();
        if (!CATEGORIAS_OFICIALES.contains(categoriaLimpia)) {
            throw new IllegalArgumentException("La categoría técnica seleccionada no es válida.");
        }
        if (categoriaLimpia.equalsIgnoreCase(ticket.getCategoria())) {
            throw new IllegalArgumentException("La categoría seleccionada ya es la categoría vigente del ticket.");
        }
        if (motivoCambio == null || motivoCambio.isBlank()) {
            throw new IllegalArgumentException("Debe indicar obligatoriamente el motivo del cambio de categoría.");
        }

        String categoriaAnterior = ticket.getCategoria();
        String motivoLimpio = truncar(motivoCambio.trim(), 300);

        ticket.setCategoria(categoriaLimpia);
        ticketRepository.save(ticket);

        notificacionService.crearNotificacion(
                ticket.getSolicitante(),
                ticket,
                "CATEGORIA_ACTUALIZADA",
                "La categoría técnica de su ticket " + ticket.getCodigoTicket() + " cambió de '"
                        + categoriaAnterior + "' a '" + categoriaLimpia + "'. Motivo: " + motivoLimpio,
                actor.getId()
        );

        bitacoraService.registrar(
                actor,
                "TICKET_CATEGORIA_CAMBIADA",
                "TICKET",
                ticket.getCodigoTicket(),
                "Categoría del ticket " + ticket.getCodigoTicket() + " modificada de '"
                        + categoriaAnterior + "' a '" + categoriaLimpia
                        + "' por '" + actor.getUsuarioRed() + "'. Motivo: " + motivoLimpio + " (RF-32).",
                ipOrigen
        );
    }

    // =========================================================================
    // RF-34: Matriz estricta de cambios de estado operativos (Solo TI)
    // =========================================================================

    @Transactional
    public void cambiarEstado(
            Long ticketId,
            EstadoTicket nuevoEstado,
            String usuarioRedActor,
            String ipOrigen) {
        Usuario actor = exigirPersonalTi(usuarioRedActor);
        Ticket ticket = obtenerTicketPorId(ticketId);
        exigirTicketNoCerrado(ticket);

        if (nuevoEstado == null) {
            throw new IllegalArgumentException("Debe seleccionar un estado operativo válido.");
        }
        if (nuevoEstado == EstadoTicket.RESUELTO) {
            throw new IllegalArgumentException(
                    "Para resolver el ticket debe utilizar el formulario de Resolución documentando la solución aplicada.");
        }
        if (nuevoEstado == EstadoTicket.ANULADO) {
            throw new IllegalArgumentException(
                    "Para anular el ticket debe utilizar el flujo exclusivo de Anulación justificada.");
        }

        EstadoTicket estadoAnterior = ticket.getEstado();
        List<EstadoTicket> permitidos = obtenerEstadosManualesPermitidos(estadoAnterior);
        if (!permitidos.contains(nuevoEstado)) {
            throw new IllegalArgumentException(
                    "Transición de estado no autorizada: no es posible pasar de "
                            + estadoAnterior.name() + " a " + nuevoEstado.name() + ".");
        }

        // Si pasa a EN_PROCESO sin técnico asignado, autoasigna al técnico que inicia la atención (RF-31)
        if (nuevoEstado == EstadoTicket.EN_PROCESO && ticket.getTecnicoAsignado() == null) {
            ticket.setTecnicoAsignado(actor);
            if (ticket.getFechaAsignacion() == null) {
                ticket.setFechaAsignacion(LocalDateTime.now());
            }
        }

        ticket.setEstado(nuevoEstado);
        ticketRepository.save(ticket);

        String textoEstado = nuevoEstado == EstadoTicket.PENDIENTE_INFORMACION
                ? "PENDIENTE DE INFORMACIÓN (por favor revise el ticket y envíe los datos requeridos)"
                : nuevoEstado.name().replace("_", " ");

        notificacionService.crearNotificacion(
                ticket.getSolicitante(),
                ticket,
                "ESTADO_ACTUALIZADO",
                "Su ticket " + ticket.getCodigoTicket() + " cambió al estado " + textoEstado + ".",
                actor.getId()
        );

        bitacoraService.registrar(
                actor,
                "TICKET_ESTADO_CAMBIADO",
                "TICKET",
                ticket.getCodigoTicket(),
                "Estado del ticket " + ticket.getCodigoTicket() + " cambiado de "
                        + estadoAnterior.name() + " a " + nuevoEstado.name()
                        + " por '" + actor.getUsuarioRed() + "' (RF-34).",
                ipOrigen
        );
    }

    // =========================================================================
    // RF-36: Resolución con solución técnica obligatoria (Solo TI)
    // =========================================================================

    @Transactional
    public Ticket resolverTicket(
            Long ticketId,
            String solucionAplicada,
            String usuarioRedActor,
            String ipOrigen) {
        Usuario actor = exigirPersonalTi(usuarioRedActor);
        Ticket ticket = obtenerTicketPorId(ticketId);

        EstadoTicket estadoAnterior = ticket.getEstado();
        if (estadoAnterior != EstadoTicket.EN_PROCESO
                && estadoAnterior != EstadoTicket.PENDIENTE_INFORMACION
                && estadoAnterior != EstadoTicket.REABIERTO) {
            throw new IllegalArgumentException(
                    "No es posible marcar como RESUELTO un ticket en estado " + estadoAnterior.name()
                            + ". Debe estar asignado y En Proceso previamente.");
        }

        if (solucionAplicada == null || solucionAplicada.isBlank()) {
            throw new IllegalArgumentException(
                    "Debe documentar obligatoriamente el diagnóstico y la solución técnica aplicada.");
        }

        LocalDateTime ahora = LocalDateTime.now();
        if (ticket.getTecnicoAsignado() == null) {
            ticket.setTecnicoAsignado(actor);
            if (ticket.getFechaAsignacion() == null) {
                ticket.setFechaAsignacion(ahora);
            }
        }
        if (ticket.getFechaPrimeraRespuesta() == null) {
            ticket.setFechaPrimeraRespuesta(ahora);
        }

        String solucionLimpia = solucionAplicada.trim();
        ticket.setEstado(EstadoTicket.RESUELTO);
        ticket.setSolucionAplicada(solucionLimpia);
        ticket.setFechaResolucion(ahora);
        Ticket guardado = ticketRepository.save(ticket);

        // RF-41: Única notificación consolidada al solicitante con estado y solución aplicada
        notificacionService.crearNotificacion(
                ticket.getSolicitante(),
                ticket,
                "TICKET_RESUELTO",
                "Su ticket " + ticket.getCodigoTicket() + " fue marcado como RESUELTO por "
                        + actor.getNombresApellidos() + ". Solución: " + truncar(solucionLimpia, 180),
                actor.getId()
        );

        bitacoraService.registrar(
                actor,
                "TICKET_RESUELTO",
                "TICKET",
                ticket.getCodigoTicket(),
                "Ticket " + ticket.getCodigoTicket() + " resuelto por '" + actor.getUsuarioRed()
                        + "' (desde estado " + estadoAnterior.name() + "). Solución documentada (RF-36).",
                ipOrigen
        );

        return guardado;
    }

    // =========================================================================
    // RF-37: Anulación administrativa justificada (EXCLUSIVO ADMINISTRADOR_TI)
    // =========================================================================

    @Transactional
    public void anularTicket(
            Long ticketId,
            String motivoAnulacion,
            String usuarioRedActor,
            String ipOrigen) {
        Usuario actor = obtenerUsuarioAutenticado(usuarioRedActor);
        if (actor.getRol() != RolUsuario.ADMINISTRADOR_TI) {
            throw new AccessDeniedException(
                    "Únicamente el Administrador de TI está autorizado para anular tickets.");
        }

        Ticket ticket = obtenerTicketPorId(ticketId);
        exigirTicketNoCerrado(ticket);

        if (motivoAnulacion == null || motivoAnulacion.isBlank()) {
            throw new IllegalArgumentException("Debe escribir obligatoriamente la justificación para anular el ticket.");
        }

        String motivoLimpio = truncar(motivoAnulacion.trim(), 300);
        EstadoTicket estadoAnterior = ticket.getEstado();

        ticket.setEstado(EstadoTicket.ANULADO);
        ticket.setMotivoAnulacion(motivoLimpio);
        ticketRepository.save(ticket);

        notificacionService.crearNotificacion(
                ticket.getSolicitante(),
                ticket,
                "TICKET_ANULADO",
                "Su ticket " + ticket.getCodigoTicket() + " fue ANULADO por Administración TI. Motivo: " + motivoLimpio,
                actor.getId()
        );

        bitacoraService.registrar(
                actor,
                "TICKET_ANULADO",
                "TICKET",
                ticket.getCodigoTicket(),
                "Ticket " + ticket.getCodigoTicket() + " anulado por '" + actor.getUsuarioRed()
                        + "' (estado anterior: " + estadoAnterior.name() + "). Motivo: " + motivoLimpio + " (RF-37).",
                ipOrigen
        );
    }

    // =========================================================================
    // RF-26 y RF-35: Comentarios públicos / notas internas y entrega de información
    // =========================================================================

    @Transactional
    public void agregarComentario(
            Long ticketId,
            String mensaje,
            boolean esInternoSolicitado,
            boolean confirmarEntregaInfo,
            String usuarioRedActor,
            String ipOrigen) {
        Ticket ticket = obtenerTicketAutorizado(ticketId, usuarioRedActor);
        exigirTicketNoCerrado(ticket);

        if (mensaje == null || mensaje.isBlank()) {
            throw new IllegalArgumentException("El texto del comentario no puede estar vacío.");
        }

        Usuario actor = obtenerUsuarioAutenticado(usuarioRedActor);
        boolean esTi = esPersonalTi(actor);

        // RF-35: Para USUARIO_ESTANDAR forzar SIEMPRE esInterno = false en servidor
        boolean esInternoEfectivo = esTi && esInternoSolicitado;

        ComentarioTicket comentario = new ComentarioTicket();
        comentario.setTicket(ticket);
        comentario.setAutor(actor);
        comentario.setMensaje(mensaje.trim());
        comentario.setEsInterno(esInternoEfectivo);
        comentarioTicketRepository.save(comentario);

        // RF-31: Registrar fecha de Primera Respuesta Efectiva al primer comentario público del personal TI
        boolean actualizoTicket = false;
        if (esTi && !esInternoEfectivo && ticket.getFechaPrimeraRespuesta() == null) {
            ticket.setFechaPrimeraRespuesta(LocalDateTime.now());
            actualizoTicket = true;
        }

        // RF-26: Si el solicitante confirma entrega de información solicitada, pasa a EN_PROCESO
        boolean retomoEnProceso = false;
        if (!esTi && ticket.getEstado() == EstadoTicket.PENDIENTE_INFORMACION && confirmarEntregaInfo) {
            ticket.setEstado(EstadoTicket.EN_PROCESO);
            actualizoTicket = true;
            retomoEnProceso = true;
        }
        if (actualizoTicket) {
            ticketRepository.save(ticket);
        }

        // Notificaciones (RF-35 y RF-41): NUNCA notificar al solicitante por una nota interna
        if (!esInternoEfectivo) {
            if (esTi) {
                notificacionService.crearNotificacion(
                        ticket.getSolicitante(),
                        ticket,
                        "COMENTARIO_PUBLICO",
                        "Soporte TI (" + actor.getNombresApellidos() + ") comentó en su ticket "
                                + ticket.getCodigoTicket() + ": " + truncar(mensaje.trim(), 160),
                        actor.getId()
                );
            } else {
                String msgTi = retomoEnProceso
                        ? "El solicitante confirmó entrega de información en " + ticket.getCodigoTicket()
                                + " (estado actualizado a EN PROCESO): " + truncar(mensaje.trim(), 140)
                        : "Nueva respuesta del solicitante en el ticket " + ticket.getCodigoTicket()
                                + ": " + truncar(mensaje.trim(), 160);

                if (ticket.getTecnicoAsignado() != null) {
                    notificacionService.crearNotificacion(
                            ticket.getTecnicoAsignado(),
                            ticket,
                            retomoEnProceso ? "INFO_ENTREGADA" : "RESPUESTA_SOLICITANTE",
                            msgTi,
                            actor.getId()
                    );
                } else {
                    notificacionService.notificarAdministradores(
                            ticket,
                            retomoEnProceso ? "INFO_ENTREGADA" : "RESPUESTA_SOLICITANTE",
                            msgTi,
                            actor.getId()
                    );
                }
            }
        }

        bitacoraService.registrar(
                actor,
                esInternoEfectivo ? "TICKET_NOTA_INTERNA" : "TICKET_COMENTARIO_PUBLICO",
                "TICKET",
                ticket.getCodigoTicket(),
                (esInternoEfectivo ? "Nota interna TI" : "Comentario público")
                        + " registrado en " + ticket.getCodigoTicket() + " por '" + actor.getUsuarioRed() + "'"
                        + (retomoEnProceso ? " (confirmó entrega de información -> EN_PROCESO, RF-26)." : "."),
                ipOrigen
        );
    }

    @Transactional
    public void adjuntarEvidenciaEnDetalle(
            Long ticketId,
            MultipartFile archivo,
            String usuarioRedActor,
            String ipOrigen) {
        Ticket ticket = obtenerTicketAutorizado(ticketId, usuarioRedActor);
        exigirTicketNoCerrado(ticket);

        if (archivo == null || archivo.isEmpty()) {
            throw new IllegalArgumentException("Debe seleccionar un archivo de evidencia (.jpg, .jpeg, .png o .pdf).");
        }

        Usuario actor = obtenerUsuarioAutenticado(usuarioRedActor);
        EvidenciaTicket evidencia = evidenciaService.guardarEvidencia(ticket, actor, archivo);

        bitacoraService.registrar(
                actor,
                "TICKET_EVIDENCIA_ADJUNTADA",
                "TICKET",
                ticket.getCodigoTicket(),
                "Evidencia '" + evidencia.getNombreOriginal() + "' adjuntada al ticket "
                        + ticket.getCodigoTicket() + " por '" + actor.getUsuarioRed() + "' (RF-21).",
                ipOrigen
        );
    }

    // =========================================================================
    // RF-27: Reapertura justificada dentro de 5 días calendario (Solo Solicitante)
    // =========================================================================

    @Transactional
    public void reabrirTicket(
            Long ticketId,
            String motivoReapertura,
            String usuarioRedActor,
            String ipOrigen) {
        Ticket ticket = obtenerTicketPorId(ticketId);
        Usuario actor = obtenerUsuarioAutenticado(usuarioRedActor);

        if (!esTitularTicket(ticket, actor)) {
            throw new AccessDeniedException("Únicamente el titular del ticket puede solicitar su reapertura.");
        }
        if (ticket.getEstado() != EstadoTicket.RESUELTO) {
            throw new IllegalArgumentException("Solo se pueden reabrir tickets que se encuentren en estado RESUELTO.");
        }
        if (ticket.getFechaResolucion() == null
                || LocalDateTime.now().isAfter(ticket.getFechaResolucion().plusDays(DIAS_PLAZO_REAPERTURA))) {
            throw new IllegalArgumentException(
                    "El plazo máximo de " + DIAS_PLAZO_REAPERTURA
                            + " días calendario para reabrir este ticket ya ha vencido.");
        }
        if (motivoReapertura == null || motivoReapertura.isBlank()) {
            throw new IllegalArgumentException(
                    "Debe escribir obligatoriamente el motivo por el cual persiste la falla.");
        }

        String motivoLimpio = motivoReapertura.trim();
        ticket.setEstado(EstadoTicket.REABIERTO);
        ticketRepository.save(ticket);

        ComentarioTicket notaReapertura = new ComentarioTicket();
        notaReapertura.setTicket(ticket);
        notaReapertura.setAutor(actor);
        notaReapertura.setMensaje("REAPERTURA DEL TICKET: " + motivoLimpio);
        notaReapertura.setEsInterno(Boolean.FALSE);
        comentarioTicketRepository.save(notaReapertura);

        String mensajeNotif = "El solicitante reabrió el ticket " + ticket.getCodigoTicket()
                + ". Motivo: " + truncar(motivoLimpio, 170);

        if (ticket.getTecnicoAsignado() != null) {
            notificacionService.crearNotificacion(
                    ticket.getTecnicoAsignado(),
                    ticket,
                    "TICKET_REABIERTO",
                    mensajeNotif,
                    actor.getId()
            );
        } else {
            notificacionService.notificarAdministradores(
                    ticket,
                    "TICKET_REABIERTO",
                    mensajeNotif,
                    actor.getId()
            );
        }

        bitacoraService.registrar(
                actor,
                "TICKET_REABIERTO",
                "TICKET",
                ticket.getCodigoTicket(),
                "Ticket " + ticket.getCodigoTicket() + " reabierto por '" + actor.getUsuarioRed()
                        + "' dentro del plazo de " + DIAS_PLAZO_REAPERTURA
                        + " días. Motivo: " + truncar(motivoLimpio, 240) + " (RF-27).",
                ipOrigen
        );
    }

    // =========================================================================
    // Utilidades de SLA, matriz de estados y validaciones
    // =========================================================================

    public Map<PrioridadTicket, Integer> obtenerMapaUmbralAlertaSla() {
        Map<PrioridadTicket, Integer> mapa = new EnumMap<>(PrioridadTicket.class);
        for (ParametroSla param : parametroSlaRepository.findAll()) {
            mapa.put(param.getPrioridad(), param.getPorcentajeAlertaTemprana() != null ? param.getPorcentajeAlertaTemprana() : 75);
        }
        return mapa;
    }

    public SlaEstadoInfo calcularEstadoSla(
            Ticket ticket,
            Map<PrioridadTicket, Integer> umbrales,
            LocalDateTime ahora) {
        if (ticket.getEstado() == EstadoTicket.RESUELTO) {
            return new SlaEstadoInfo("CERRADO", "Resuelto", 0);
        }
        if (ticket.getEstado() == EstadoTicket.ANULADO) {
            return new SlaEstadoInfo("ANULADO", "Anulado", 0);
        }
        if (ticket.getFechaLimiteSla() == null || ticket.getFechaCreacion() == null) {
            return new SlaEstadoInfo("SIN_SLA", "Sin SLA", 0);
        }

        int porcentaje = calcularPorcentajeTranscurrido(ticket.getFechaCreacion(), ticket.getFechaLimiteSla(), ahora);
        int umbral = umbrales.getOrDefault(ticket.getPrioridadAprobada(), 75);

        if (!ahora.isBefore(ticket.getFechaLimiteSla())) {
            return new SlaEstadoInfo("VENCIDO", "Vencido (" + Math.max(100, porcentaje) + "%)", Math.max(100, porcentaje));
        }
        if (porcentaje >= umbral) {
            return new SlaEstadoInfo("RIESGO", "En riesgo (" + porcentaje + "%)", porcentaje);
        }
        return new SlaEstadoInfo("EN_TIEMPO", "En tiempo (" + porcentaje + "%)", porcentaje);
    }

    public int calcularPorcentajeTranscurrido(LocalDateTime inicio, LocalDateTime limite, LocalDateTime ahora) {
        long totalMs = Duration.between(inicio, limite).toMillis();
        if (totalMs <= 0) {
            return 100;
        }
        long transcurridoMs = Math.max(0L, Duration.between(inicio, ahora).toMillis());
        return (int) Math.min(999L, Math.round((transcurridoMs * 100.0) / totalMs));
    }

    private List<EstadoTicket> obtenerEstadosManualesPermitidos(EstadoTicket estadoActual) {
        return switch (estadoActual) {
            case ABIERTO -> List.of(EstadoTicket.EN_PROCESO);
            case EN_PROCESO -> List.of(EstadoTicket.PENDIENTE_INFORMACION);
            case PENDIENTE_INFORMACION -> List.of(EstadoTicket.EN_PROCESO);
            case REABIERTO -> List.of(EstadoTicket.EN_PROCESO, EstadoTicket.PENDIENTE_INFORMACION);
            case RESUELTO, ANULADO -> List.of();
        };
    }

    private Ticket obtenerTicketPorId(Long ticketId) {
        return ticketRepository.findWithRelacionesById(ticketId)
                .orElseThrow(() -> new IllegalArgumentException("El ticket solicitado no existe."));
    }

    private Usuario obtenerUsuarioAutenticado(String usuarioRed) {
        return usuarioRepository.findByUsuarioRedIgnoreCase(usuarioRed)
                .orElseThrow(() -> new AccessDeniedException("Usuario no autorizado."));
    }

    private Usuario exigirPersonalTi(String usuarioRed) {
        Usuario actor = obtenerUsuarioAutenticado(usuarioRed);
        if (!esPersonalTi(actor)) {
            throw new AccessDeniedException("Esta acción está reservada para el personal de Soporte TI.");
        }
        return actor;
    }

    private void exigirTicketNoCerrado(Ticket ticket) {
        if (ticket.getEstado() == EstadoTicket.ANULADO) {
            throw new IllegalArgumentException("El ticket está ANULADO y no admite modificaciones, comentarios ni adjuntos.");
        }
        if (ticket.getEstado() == EstadoTicket.RESUELTO) {
            throw new IllegalArgumentException("El ticket está RESUELTO y no admite esta operación.");
        }
    }

    private boolean esPersonalTi(Usuario usuario) {
        return usuario.getRol() == RolUsuario.ADMINISTRADOR_TI
                || usuario.getRol() == RolUsuario.INGENIERO_SOPORTE;
    }

    private boolean esTitularTicket(Ticket ticket, Usuario usuario) {
        return ticket.getSolicitante() != null
                && ticket.getSolicitante().getId().equals(usuario.getId());
    }

    private int obtenerMinutosResolucionSla(PrioridadTicket prioridad) {
        return parametroSlaRepository.findByPrioridad(prioridad)
                .map(ParametroSla::getMinutosResolucion)
                .orElseGet(() -> switch (prioridad) {
                    case CRITICA -> 120;
                    case ALTA -> 240;
                    case MEDIA -> 480;
                    case BAJA -> 1440;
                });
    }

    private String generarCodigoTicketConsecutivo() {
        long siguiente = (ticketRepository.obtenerUltimoId() == null ? 0L : ticketRepository.obtenerUltimoId()) + 1L;
        String codigo = String.format("TK-%04d", siguiente);
        while (ticketRepository.existsByCodigoTicket(codigo)) {
            siguiente++;
            codigo = String.format("TK-%04d", siguiente);
        }
        return codigo;
    }

    private boolean esAsuntoSimilar(String asuntoNuevo, String asuntoExistente) {
        String a = normalizarTexto(asuntoNuevo);
        String b = normalizarTexto(asuntoExistente);
        if (a.isEmpty() || b.isEmpty()) {
            return false;
        }
        if (a.equals(b)) {
            return true;
        }
        if (a.length() >= 4 && b.length() >= 4 && (a.contains(b) || b.contains(a))) {
            return true;
        }

        Set<String> tokensA = extraerPalabrasClave(a);
        Set<String> tokensB = extraerPalabrasClave(b);
        if (tokensA.isEmpty() || tokensB.isEmpty()) {
            return false;
        }

        long coincidencias = tokensA.stream().filter(tokensB::contains).count();
        int menorConjunto = Math.min(tokensA.size(), tokensB.size());
        return coincidencias >= Math.max(1, (menorConjunto + 1) / 2);
    }

    private String normalizarTexto(String texto) {
        if (texto == null) {
            return "";
        }
        String sinAcentos = Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
        return sinAcentos.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9\\s]", " ")
                .replaceAll("\\s+", " ")
                .trim();
    }

    private Set<String> extraerPalabrasClave(String textoNormalizado) {
        return Arrays.stream(textoNormalizado.split("\\s+"))
                .filter(p -> p.length() >= 4 && !PALABRAS_COMUNES.contains(p))
                .collect(Collectors.toSet());
    }

    private String truncar(String valor, int max) {
        return valor.length() > max ? valor.substring(0, max) : valor;
    }
}
