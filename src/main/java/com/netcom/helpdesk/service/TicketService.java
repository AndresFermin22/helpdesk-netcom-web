package com.netcom.helpdesk.service;

import com.netcom.helpdesk.dto.TicketRegistroFormDto;
import com.netcom.helpdesk.entity.EstadoTicket;
import com.netcom.helpdesk.entity.EvidenciaTicket;
import com.netcom.helpdesk.entity.ParametroSla;
import com.netcom.helpdesk.entity.PrioridadTicket;
import com.netcom.helpdesk.entity.RolUsuario;
import com.netcom.helpdesk.entity.Ticket;
import com.netcom.helpdesk.entity.Usuario;
import com.netcom.helpdesk.repository.ParametroSlaRepository;
import com.netcom.helpdesk.repository.TicketRepository;
import com.netcom.helpdesk.repository.UsuarioRepository;
import java.text.Normalizer;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class TicketService {

    public static final int MINUTOS_VENTANA_DUPLICADOS = 30;

    public static final List<String> CATEGORIAS_OFICIALES = List.of(
            "Hardware (PC, Impresoras)",
            "Software (Historia Clínica)",
            "Redes (Sin Internet)",
            "Periféricos / Telefonía"
    );

    private static final List<EstadoTicket> ESTADOS_ACTIVOS = List.of(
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

    private static final Set<String> PALABRAS_COMUNES = Set.of(
            "para", "pero", "como", "esta", "este", "esto", "unos", "unas",
            "sobre", "desde", "tiene", "tengo", "puede", "puedo", "falla", "error", "problema"
    );

    private final TicketRepository ticketRepository;
    private final UsuarioRepository usuarioRepository;
    private final ParametroSlaRepository parametroSlaRepository;
    private final ValidadorArchivosService validadorArchivosService;
    private final EvidenciaService evidenciaService;
    private final BitacoraService bitacoraService;

    public TicketService(
            TicketRepository ticketRepository,
            UsuarioRepository usuarioRepository,
            ParametroSlaRepository parametroSlaRepository,
            ValidadorArchivosService validadorArchivosService,
            EvidenciaService evidenciaService,
            BitacoraService bitacoraService) {
        this.ticketRepository = ticketRepository;
        this.usuarioRepository = usuarioRepository;
        this.parametroSlaRepository = parametroSlaRepository;
        this.validadorArchivosService = validadorArchivosService;
        this.evidenciaService = evidenciaService;
        this.bitacoraService = bitacoraService;
    }

    public record BandejaPersonalResultado(
            List<Ticket> tickets,
            long totalSinAnulados,
            long totalAbiertos,
            long totalEnProceso,
            long totalResueltos
    ) {
    }

    public record ResumenTicketResultado(
            Ticket ticket,
            List<EvidenciaTicket> evidencias
    ) {
    }

    @Transactional(readOnly = true)
    public Usuario obtenerSolicitanteConUbicacion(String usuarioRed) {
        return usuarioRepository.findWithUbicacionByUsuarioRedIgnoreCase(usuarioRed)
                .orElseThrow(() -> new IllegalStateException("No se encontró el usuario autenticado."));
    }

    /**
     * Busca posibles tickets duplicados registrados en los últimos 30 minutos (RF-23)
     * para el mismo solicitante o la misma área, en la misma categoría y con asunto similar.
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
     * Registra un ticket de soporte de forma transaccional (RF-19 a RF-22, RNF-11, RNF-19, RNF-37, RNF-38).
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
            // Validación previa (peso, extensión y Magic Bytes) antes de persistir el ticket
            validadorArchivosService.validar(archivoEvidencia);
        }

        LocalDateTime ahora = LocalDateTime.now();
        int minutosResolucion = obtenerMinutosResolucionSla(dto.getPrioridadSugerida());

        Ticket ticket = new Ticket();
        ticket.setCodigoTicket(generarCodigoTicketConsecutivo());
        ticket.setSolicitante(solicitante);
        ticket.setSede(solicitante.getSede());
        ticket.setArea(solicitante.getArea());
        ticket.setCategoria(dto.getCategoria().trim());
        ticket.setPrioridadSugerida(dto.getPrioridadSugerida());
        ticket.setPrioridadAprobada(dto.getPrioridadSugerida());
        ticket.setAsunto(dto.getAsunto().trim());
        ticket.setDescripcion(dto.getDescripcion().trim());
        ticket.setEstado(EstadoTicket.ABIERTO);
        ticket.setFechaCreacion(ahora);
        ticket.setFechaLimiteSla(ahora.plusMinutes(minutosResolucion));

        Ticket guardado = ticketRepository.save(ticket);

        String detalleEvidencia = "sin evidencia adjunta";
        if (tieneEvidencia) {
            EvidenciaTicket evidenciaGuardada = evidenciaService.guardarEvidencia(guardado, solicitante, archivoEvidencia);
            detalleEvidencia = "con evidencia adjunta '" + evidenciaGuardada.getNombreOriginal() + "'";
        }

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
            PrioridadTicket prioridad) {
        Usuario solicitante = obtenerSolicitanteConUbicacion(usuarioRed);
        Long uid = solicitante.getId();

        String filtroTexto = (texto == null || texto.isBlank()) ? null : texto.trim();
        List<Ticket> tickets = ticketRepository.buscarTicketsSolicitante(uid, filtroTexto, estado, prioridad);

        long totalSinAnulados = ticketRepository.countBySolicitanteIdAndEstadoNot(uid, EstadoTicket.ANULADO);
        long totalAbiertos = ticketRepository.countBySolicitanteIdAndEstadoIn(uid, ESTADOS_ABIERTOS);
        long totalEnProceso = ticketRepository.countBySolicitanteIdAndEstadoIn(uid, ESTADOS_EN_PROCESO);
        long totalResueltos = ticketRepository.countBySolicitanteIdAndEstadoIn(uid, List.of(EstadoTicket.RESUELTO));

        return new BandejaPersonalResultado(tickets, totalSinAnulados, totalAbiertos, totalEnProceso, totalResueltos);
    }

    /**
     * Consulta segura del resumen/confirmación de un ticket validando que el usuario
     * sea el solicitante titular o personal de TI (RF-21, RF-24, RNF-31/RNF-32).
     */
    @Transactional(readOnly = true)
    public ResumenTicketResultado obtenerResumenTicketSeguro(Long ticketId, String usuarioRedAutenticado) {
        Ticket ticket = ticketRepository.findWithRelacionesById(ticketId)
                .orElseThrow(() -> new IllegalArgumentException("El ticket solicitado no existe."));

        Usuario usuario = usuarioRepository.findByUsuarioRedIgnoreCase(usuarioRedAutenticado)
                .orElseThrow(() -> new AccessDeniedException("Usuario no autorizado."));

        boolean esPersonalTi = usuario.getRol() == RolUsuario.ADMINISTRADOR_TI
                || usuario.getRol() == RolUsuario.INGENIERO_SOPORTE;
        boolean esTitular = ticket.getSolicitante() != null
                && ticket.getSolicitante().getId().equals(usuario.getId());

        if (!esPersonalTi && !esTitular) {
            throw new AccessDeniedException("No tiene permisos para consultar este ticket.");
        }

        List<EvidenciaTicket> evidencias = evidenciaService.listarPorTicket(ticketId);
        return new ResumenTicketResultado(ticket, evidencias);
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
}
