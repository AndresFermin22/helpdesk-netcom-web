package com.netcom.helpdesk.service;

import com.netcom.helpdesk.dto.AgenteCatalogosResponseDto;
import com.netcom.helpdesk.dto.AgenteCatalogosResponseDto.AreaCatalogoDto;
import com.netcom.helpdesk.dto.AgenteCatalogosResponseDto.SedeCatalogoDto;
import com.netcom.helpdesk.dto.AgenteEstadoRequestDto;
import com.netcom.helpdesk.dto.AgenteSincronizacionRequestDto;
import com.netcom.helpdesk.dto.AgenteSincronizacionResponseDto;
import com.netcom.helpdesk.entity.Area;
import com.netcom.helpdesk.entity.Equipo;
import com.netcom.helpdesk.entity.EstadoSincronizacion;
import com.netcom.helpdesk.entity.EstadoTicket;
import com.netcom.helpdesk.entity.HistorialCambioEquipo;
import com.netcom.helpdesk.entity.PrioridadTicket;
import com.netcom.helpdesk.entity.RolUsuario;
import com.netcom.helpdesk.entity.Sede;
import com.netcom.helpdesk.entity.Ticket;
import com.netcom.helpdesk.entity.Usuario;
import com.netcom.helpdesk.repository.AreaRepository;
import com.netcom.helpdesk.repository.EquipoRepository;
import com.netcom.helpdesk.repository.HistorialCambioEquipoRepository;
import com.netcom.helpdesk.repository.SedeRepository;
import com.netcom.helpdesk.repository.TicketRepository;
import com.netcom.helpdesk.repository.UsuarioRepository;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InventarioService {

    public static final int DIAS_SIN_COMUNICACION_DEFECTO = 30;
    private static final String VALOR_NO_DISPONIBLE = "NO DISPONIBLE";

    private final EquipoRepository equipoRepository;
    private final HistorialCambioEquipoRepository historialRepository;
    private final SedeRepository sedeRepository;
    private final AreaRepository areaRepository;
    private final TicketRepository ticketRepository;
    private final UsuarioRepository usuarioRepository;
    private final BitacoraService bitacoraService;
    private final NotificacionService notificacionService;

    public InventarioService(
            EquipoRepository equipoRepository,
            HistorialCambioEquipoRepository historialRepository,
            SedeRepository sedeRepository,
            AreaRepository areaRepository,
            TicketRepository ticketRepository,
            UsuarioRepository usuarioRepository,
            BitacoraService bitacoraService,
            NotificacionService notificacionService) {
        this.equipoRepository = equipoRepository;
        this.historialRepository = historialRepository;
        this.sedeRepository = sedeRepository;
        this.areaRepository = areaRepository;
        this.ticketRepository = ticketRepository;
        this.usuarioRepository = usuarioRepository;
        this.bitacoraService = bitacoraService;
        this.notificacionService = notificacionService;
    }

    public record AreaFiltroDto(
            Long id,
            String nombre,
            Long sedeId
    ) {
    }

    public record EquipoListadoDto(
            Long id,
            String codigoActivo,
            String hostname,
            String direccionIp,
            String sedeNombre,
            String areaNombre,
            String procesador,
            String memoriaRam,
            String sistemaOperativo,
            LocalDateTime ultimaAuditoria,
            EstadoSincronizacion estadoSincronizacion
    ) {
    }

    public record EquipoDetalleDto(
            Long id,
            String codigoActivo,
            String hostname,
            String uuidSistema,
            String serialPlaca,
            String placaBase,
            String procesador,
            String memoriaRam,
            String almacenamiento,
            String sistemaOperativo,
            String direccionIp,
            String direccionMac,
            Long sedeId,
            String sedeNombre,
            Long areaId,
            String areaNombre,
            EstadoSincronizacion estadoSincronizacion,
            LocalDateTime ultimaAuditoria
    ) {
    }

    public record HistorialCambioDto(
            LocalDateTime detectadoEn,
            String componente,
            String valorAnterior,
            String valorNuevo
    ) {
    }

    public record TicketEquipoDto(
            Long id,
            String codigoTicket,
            LocalDateTime fechaCreacion,
            String asunto,
            String solicitanteNombre,
            PrioridadTicket prioridadAprobada,
            EstadoTicket estado
    ) {
    }

    public record DirectorioInventarioResultado(
            List<EquipoListadoDto> equipos,
            long totalEquipos,
            long sincronizadosAlDia,
            long auditoriaPendiente,
            long sinComunicacion,
            long auditoriaConError,
            long interrupcionReportada
    ) {
    }

    public record DetalleEquipoResultado(
            EquipoDetalleDto equipo,
            List<HistorialCambioDto> historialCambios,
            List<TicketEquipoDto> ticketsAsociados
    ) {
    }

    // =========================================================================
    // API REST PARA AGENTE LOCAL (RF-45 a RF-50)
    // =========================================================================

    @Transactional(readOnly = true)
    public AgenteCatalogosResponseDto obtenerCatalogosParaAgente() {
        List<Sede> sedesActivas = sedeRepository.findByActivaTrueOrderByNombreAsc();
        List<Area> areasActivas = areaRepository.findByActivaTrueOrderByNombreAsc();

        Map<Long, List<AreaCatalogoDto>> areasPorSede = areasActivas.stream()
                .filter(a -> a.getSede() != null)
                .collect(Collectors.groupingBy(
                        a -> a.getSede().getId(),
                        Collectors.mapping(
                                a -> new AreaCatalogoDto(a.getId(), a.getNombre()),
                                Collectors.toList()
                        )
                ));

        List<SedeCatalogoDto> sedesDto = sedesActivas.stream()
                .map(s -> new SedeCatalogoDto(
                        s.getId(),
                        s.getNombre(),
                        areasPorSede.getOrDefault(s.getId(), List.of())
                ))
                .toList();

        return new AgenteCatalogosResponseDto(sedesDto);
    }

    /**
     * Sincroniza la auditoría enviada por el agente Windows con deduplicación por UUID (RF-48, RF-49, RNF-41).
     */
    @Transactional
    public AgenteSincronizacionResponseDto sincronizarDesdeAgente(
            AgenteSincronizacionRequestDto dto,
            String usuarioRedActor,
            String ipOrigen) {

        Usuario actor = exigirPersonalTi(usuarioRedActor);

        String uuid = normalizarObligatorio(dto.getUuidSistema(), 120, "El UUID del sistema es obligatorio.");
        String hostname = normalizarObligatorio(dto.getHostname(), 100, "El hostname del equipo es obligatorio.");

        Sede sede = sedeRepository.findById(dto.getSedeId())
                .filter(s -> Boolean.TRUE.equals(s.getActiva()))
                .orElseThrow(() -> new IllegalArgumentException("La sede institucional indicada no existe o está inactiva."));

        Area area = resolverAreaOpcional(dto.getAreaId(), sede);

        String serialPlaca = normalizarHardware(dto.getSerialPlaca(), 120);
        String placaBase = normalizarHardware(dto.getPlacaBase(), 150);
        String procesador = normalizarHardware(dto.getProcesador(), 180);
        String memoriaRam = normalizarHardware(dto.getMemoriaRam(), 120);
        String almacenamiento = normalizarHardwareSinLimite(dto.getAlmacenamiento());
        String sistemaOperativo = normalizarHardware(dto.getSistemaOperativo(), 150);
        String direccionIp = normalizarHardware(dto.getDireccionIp(), 45);
        String direccionMac = normalizarHardware(dto.getDireccionMac(), 40);

        LocalDateTime ahora = LocalDateTime.now();
        Optional<Equipo> existenteOpt = equipoRepository.findByUuidSistemaIgnoreCase(uuid);

        if (existenteOpt.isEmpty()) {
            Equipo nuevo = new Equipo();
            nuevo.setCodigoActivo(generarCodigoActivoConsecutivo());
            nuevo.setUuidSistema(uuid);
            nuevo.setHostname(hostname);
            nuevo.setSerialPlaca(serialPlaca);
            nuevo.setPlacaBase(placaBase);
            nuevo.setProcesador(procesador);
            nuevo.setMemoriaRam(memoriaRam);
            nuevo.setAlmacenamiento(almacenamiento);
            nuevo.setSistemaOperativo(sistemaOperativo);
            nuevo.setDireccionIp(direccionIp);
            nuevo.setDireccionMac(direccionMac);
            nuevo.setSede(sede);
            nuevo.setArea(area);
            nuevo.setEstadoSincronizacion(EstadoSincronizacion.SINCRONIZADO_AL_DIA);
            nuevo.setUltimaAuditoria(ahora);

            Equipo guardado = equipoRepository.save(nuevo);

            bitacoraService.registrar(
                    actor,
                    "EQUIPO_REGISTRADO_AGENTE",
                    "EQUIPO",
                    guardado.getCodigoActivo(),
                    "Nuevo equipo " + guardado.getCodigoActivo() + " (" + hostname + ", UUID: " + uuid
                            + ") registrado desde agente en sede '" + sede.getNombre()
                            + (area != null ? "', área '" + area.getNombre() + "'." : "'."),
                    ipOrigen
            );

            return new AgenteSincronizacionResponseDto(
                    guardado.getCodigoActivo(),
                    "CREADO",
                    0,
                    ahora,
                    "Equipo registrado exitosamente en el inventario con código " + guardado.getCodigoActivo() + "."
            );
        }

        // Equipo ya existente: detectar y auditar cambios de hardware/red (RF-48 y RF-49)
        Equipo equipo = existenteOpt.get();
        List<HistorialCambioEquipo> cambios = new ArrayList<>();

        compararYRegistrarCambio(cambios, equipo, "Hostname", equipo.getHostname(), hostname);
        compararYRegistrarCambio(cambios, equipo, "Serial Placa", equipo.getSerialPlaca(), serialPlaca);
        compararYRegistrarCambio(cambios, equipo, "Placa Base", equipo.getPlacaBase(), placaBase);
        compararYRegistrarCambio(cambios, equipo, "Procesador", equipo.getProcesador(), procesador);
        compararYRegistrarCambio(cambios, equipo, "Memoria RAM", equipo.getMemoriaRam(), memoriaRam);
        compararYRegistrarCambio(cambios, equipo, "Almacenamiento", equipo.getAlmacenamiento(), almacenamiento);
        compararYRegistrarCambio(cambios, equipo, "Sistema Operativo", equipo.getSistemaOperativo(), sistemaOperativo);
        compararYRegistrarCambio(cambios, equipo, "Dirección IP", equipo.getDireccionIp(), direccionIp);
        compararYRegistrarCambio(cambios, equipo, "Dirección MAC", equipo.getDireccionMac(), direccionMac);

        String ubicacionAnterior = formatearUbicacion(equipo.getSede(), equipo.getArea());
        String ubicacionNueva = formatearUbicacion(sede, area);
        compararYRegistrarCambio(cambios, equipo, "Ubicación (Sede/Área)", ubicacionAnterior, ubicacionNueva);

        equipo.setHostname(hostname);
        equipo.setSerialPlaca(serialPlaca);
        equipo.setPlacaBase(placaBase);
        equipo.setProcesador(procesador);
        equipo.setMemoriaRam(memoriaRam);
        equipo.setAlmacenamiento(almacenamiento);
        equipo.setSistemaOperativo(sistemaOperativo);
        equipo.setDireccionIp(direccionIp);
        equipo.setDireccionMac(direccionMac);
        equipo.setSede(sede);
        equipo.setArea(area);
        equipo.setEstadoSincronizacion(EstadoSincronizacion.SINCRONIZADO_AL_DIA);
        equipo.setUltimaAuditoria(ahora);

        equipoRepository.save(equipo);

        if (!cambios.isEmpty()) {
            historialRepository.saveAll(cambios);

            String resumenComponentes = cambios.stream()
                    .map(HistorialCambioEquipo::getComponente)
                    .collect(Collectors.joining(", "));

            // RF-49: Notificar a Soporte TI / Admin TI para validar mantenimiento autorizado
            notificacionService.notificarAdministradores(
                    null,
                    "CAMBIO_HARDWARE",
                    "Auditoría detectó " + cambios.size() + " cambio(s) en equipo " + equipo.getCodigoActivo()
                            + " (" + equipo.getHostname() + "): " + resumenComponentes + ".",
                    null
            );
        }

        bitacoraService.registrar(
                actor,
                "EQUIPO_SINCRONIZADO_AGENTE",
                "EQUIPO",
                equipo.getCodigoActivo(),
                "Equipo " + equipo.getCodigoActivo() + " (" + hostname + ") sincronizado desde agente por '"
                        + actor.getUsuarioRed() + "'. Cambios detectados: " + cambios.size() + " (RF-49).",
                ipOrigen
        );

        return new AgenteSincronizacionResponseDto(
                equipo.getCodigoActivo(),
                "ACTUALIZADO",
                cambios.size(),
                ahora,
                cambios.isEmpty()
                        ? "Equipo " + equipo.getCodigoActivo() + " sincronizado sin cambios de hardware."
                        : "Equipo " + equipo.getCodigoActivo() + " actualizado con " + cambios.size()
                                + " cambio(s) registrados en historial."
        );
    }

    /**
     * Reporta estados de error o interrupción abrupta enviados por el agente (RF-46, RF-47, RF-50).
     */
    @Transactional
    public void reportarEstadoAgente(
            AgenteEstadoRequestDto dto,
            String usuarioRedActor,
            String ipOrigen) {
        Usuario actor = exigirPersonalTi(usuarioRedActor);

        if (dto.getEstado() != EstadoSincronizacion.AUDITORIA_CON_ERROR
                && dto.getEstado() != EstadoSincronizacion.INTERRUPCION_REPORTADA) {
            throw new IllegalArgumentException(
                    "Solo se permite reportar los estados AUDITORIA_CON_ERROR o INTERRUPCION_REPORTADA desde el agente.");
        }

        String uuid = normalizarObligatorio(dto.getUuidSistema(), 120, "El UUID del sistema es obligatorio.");
        String detalleLimpio = (dto.getDetalle() == null || dto.getDetalle().isBlank())
                ? "Sin detalle adicional reportado por el agente."
                : dto.getDetalle().trim();

        Optional<Equipo> equipoOpt = equipoRepository.findByUuidSistemaIgnoreCase(uuid);
        String identificador = uuid;

        if (equipoOpt.isPresent()) {
            Equipo equipo = equipoOpt.get();
            equipo.setEstadoSincronizacion(dto.getEstado());
            equipoRepository.save(equipo);
            identificador = equipo.getCodigoActivo();
        }

        notificacionService.notificarAdministradores(
                null,
                "ALERTA_INVENTARIO",
                "Agente reportó estado " + dto.getEstado().name() + " para equipo " + identificador + ": " + detalleLimpio,
                null
        );

        bitacoraService.registrar(
                actor,
                "EQUIPO_ESTADO_AGENTE",
                "EQUIPO",
                identificador,
                "Agente reportó estado " + dto.getEstado().name() + " (UUID: " + uuid + "). Detalle: " + detalleLimpio,
                ipOrigen
        );
    }

    /**
     * Marca como SIN_COMUNICACION los equipos en SINCRONIZADO_AL_DIA cuya última auditoría supera el umbral (RF-47).
     */
    @Transactional
    public int marcarEquiposSinComunicacion(int diasUmbral) {
        LocalDateTime limite = LocalDateTime.now().minusDays(Math.max(1, diasUmbral));
        List<Equipo> inactivos = equipoRepository.findByEstadoSincronizacionAndUltimaAuditoriaBefore(
                EstadoSincronizacion.SINCRONIZADO_AL_DIA,
                limite
        );
        if (inactivos.isEmpty()) {
            return 0;
        }

        for (Equipo equipo : inactivos) {
            equipo.setEstadoSincronizacion(EstadoSincronizacion.SIN_COMUNICACION);
            bitacoraService.registrar(
                    null,
                    "EQUIPO_SIN_COMUNICACION",
                    "EQUIPO",
                    equipo.getCodigoActivo(),
                    "Equipo " + equipo.getCodigoActivo() + " (" + equipo.getHostname()
                            + ") marcado automáticamente como SIN_COMUNICACION al superar " + diasUmbral
                            + " días sin auditoría (RF-47).",
                    "SYSTEM"
            );
        }
        equipoRepository.saveAll(inactivos);

        notificacionService.notificarAdministradores(
                null,
                "INVENTARIO_SIN_COMUNICACION",
                "Se marcaron " + inactivos.size() + " equipo(s) como SIN_COMUNICACION tras superar "
                        + diasUmbral + " días sin sincronizar.",
                null
        );

        return inactivos.size();
    }

    // =========================================================================
    // GESTIÓN WEB TI (RF-44, RF-47, RF-49, RF-51 y RF-33)
    // =========================================================================

    @Transactional(readOnly = true)
    public List<AreaFiltroDto> listarAreasFiltroActivas() {
        return areaRepository.findByActivaTrueOrderByNombreAsc().stream()
                .filter(a -> a.getSede() != null)
                .map(a -> new AreaFiltroDto(a.getId(), a.getNombre(), a.getSede().getId()))
                .toList();
    }

    @Transactional(readOnly = true)
    public DirectorioInventarioResultado listarDirectorio(
            String texto,
            Long sedeId,
            Long areaId,
            EstadoSincronizacion estado) {
        String filtroTexto = (texto == null || texto.isBlank()) ? null : texto.trim();
        List<EquipoListadoDto> equipos = equipoRepository.buscarConFiltros(filtroTexto, sedeId, areaId, estado)
                .stream()
                .map(e -> new EquipoListadoDto(
                        e.getId(),
                        e.getCodigoActivo(),
                        e.getHostname(),
                        e.getDireccionIp() != null ? e.getDireccionIp() : VALOR_NO_DISPONIBLE,
                        e.getSede() != null ? e.getSede().getNombre() : "Sin sede",
                        e.getArea() != null ? e.getArea().getNombre() : "Sin área asignada",
                        e.getProcesador() != null ? e.getProcesador() : VALOR_NO_DISPONIBLE,
                        e.getMemoriaRam() != null ? e.getMemoriaRam() : VALOR_NO_DISPONIBLE,
                        e.getSistemaOperativo() != null ? e.getSistemaOperativo() : VALOR_NO_DISPONIBLE,
                        e.getUltimaAuditoria(),
                        e.getEstadoSincronizacion()
                ))
                .toList();

        long sincronizados = equipoRepository.countByEstadoSincronizacion(EstadoSincronizacion.SINCRONIZADO_AL_DIA);
        long pendientes = equipoRepository.countByEstadoSincronizacion(EstadoSincronizacion.AUDITORIA_PENDIENTE);
        long sinCom = equipoRepository.countByEstadoSincronizacion(EstadoSincronizacion.SIN_COMUNICACION);
        long conError = equipoRepository.countByEstadoSincronizacion(EstadoSincronizacion.AUDITORIA_CON_ERROR);
        long interrumpidos = equipoRepository.countByEstadoSincronizacion(EstadoSincronizacion.INTERRUPCION_REPORTADA);
        long total = sincronizados + pendientes + sinCom + conError + interrumpidos;

        return new DirectorioInventarioResultado(
                equipos,
                total,
                sincronizados,
                pendientes,
                sinCom,
                conError,
                interrumpidos
        );
    }

    @Transactional(readOnly = true)
    public List<Equipo> listarTodosParaSelector() {
        return equipoRepository.findAllByOrderByCodigoActivoAsc();
    }

    @Transactional(readOnly = true)
    public DetalleEquipoResultado obtenerDetalleEquipo(Long equipoId) {
        Equipo equipo = equipoRepository.findWithUbicacionById(equipoId)
                .orElseThrow(() -> new IllegalArgumentException("El equipo solicitado no existe en el inventario."));

        EquipoDetalleDto equipoDto = new EquipoDetalleDto(
                equipo.getId(),
                equipo.getCodigoActivo(),
                equipo.getHostname(),
                equipo.getUuidSistema(),
                equipo.getSerialPlaca() != null ? equipo.getSerialPlaca() : VALOR_NO_DISPONIBLE,
                equipo.getPlacaBase() != null ? equipo.getPlacaBase() : VALOR_NO_DISPONIBLE,
                equipo.getProcesador() != null ? equipo.getProcesador() : VALOR_NO_DISPONIBLE,
                equipo.getMemoriaRam() != null ? equipo.getMemoriaRam() : VALOR_NO_DISPONIBLE,
                equipo.getAlmacenamiento() != null ? equipo.getAlmacenamiento() : VALOR_NO_DISPONIBLE,
                equipo.getSistemaOperativo() != null ? equipo.getSistemaOperativo() : VALOR_NO_DISPONIBLE,
                equipo.getDireccionIp() != null ? equipo.getDireccionIp() : VALOR_NO_DISPONIBLE,
                equipo.getDireccionMac() != null ? equipo.getDireccionMac() : VALOR_NO_DISPONIBLE,
                equipo.getSede() != null ? equipo.getSede().getId() : null,
                equipo.getSede() != null ? equipo.getSede().getNombre() : "Sin sede",
                equipo.getArea() != null ? equipo.getArea().getId() : null,
                equipo.getArea() != null ? equipo.getArea().getNombre() : "Sin área asignada",
                equipo.getEstadoSincronizacion(),
                equipo.getUltimaAuditoria()
        );

        List<HistorialCambioDto> historial = historialRepository.findByEquipoIdOrderByDetectadoEnDesc(equipoId)
                .stream()
                .map(h -> new HistorialCambioDto(
                        h.getDetectadoEn(),
                        h.getComponente(),
                        h.getValorAnterior() != null ? h.getValorAnterior() : VALOR_NO_DISPONIBLE,
                        h.getValorNuevo() != null ? h.getValorNuevo() : VALOR_NO_DISPONIBLE
                ))
                .toList();

        List<TicketEquipoDto> ticketsAsociados = ticketRepository.findByEquipoIdOrderByFechaCreacionDesc(equipoId)
                .stream()
                .map(t -> new TicketEquipoDto(
                        t.getId(),
                        t.getCodigoTicket(),
                        t.getFechaCreacion(),
                        t.getAsunto(),
                        t.getSolicitante() != null ? t.getSolicitante().getNombresApellidos() : "Solicitante",
                        t.getPrioridadAprobada(),
                        t.getEstado()
                ))
                .toList();

        return new DetalleEquipoResultado(equipoDto, historial, ticketsAsociados);
    }

    @Transactional
    public void actualizarUbicacionYEstado(
            Long equipoId,
            Long sedeId,
            Long areaId,
            EstadoSincronizacion estadoManual,
            String usuarioRedActor,
            String ipOrigen) {
        Usuario actor = exigirPersonalTi(usuarioRedActor);
        Equipo equipo = equipoRepository.findWithUbicacionById(equipoId)
                .orElseThrow(() -> new IllegalArgumentException("El equipo solicitado no existe."));

        Sede nuevaSede = sedeRepository.findById(sedeId)
                .filter(s -> Boolean.TRUE.equals(s.getActiva()))
                .orElseThrow(() -> new IllegalArgumentException("La sede seleccionada no es válida o está inactiva."));
        Area nuevaArea = resolverAreaOpcional(areaId, nuevaSede);

        String ubicacionAnterior = formatearUbicacion(equipo.getSede(), equipo.getArea());
        String ubicacionNueva = formatearUbicacion(nuevaSede, nuevaArea);
        EstadoSincronizacion estadoAnterior = equipo.getEstadoSincronizacion();

        if (!ubicacionAnterior.equals(ubicacionNueva)) {
            historialRepository.save(new HistorialCambioEquipo(
                    equipo,
                    "Ubicación (Sede/Área)",
                    truncar(ubicacionAnterior, 255),
                    truncar(ubicacionNueva, 255)
            ));
        }

        equipo.setSede(nuevaSede);
        equipo.setArea(nuevaArea);
        if (estadoManual != null) {
            equipo.setEstadoSincronizacion(estadoManual);
        }
        equipoRepository.save(equipo);

        bitacoraService.registrar(
                actor,
                "EQUIPO_ACTUALIZADO_WEB",
                "EQUIPO",
                equipo.getCodigoActivo(),
                "Equipo " + equipo.getCodigoActivo() + " actualizado por '" + actor.getUsuarioRed()
                        + "'. Ubicación: '" + ubicacionAnterior + "' -> '" + ubicacionNueva
                        + "'. Estado: " + estadoAnterior.name() + " -> " + equipo.getEstadoSincronizacion().name() + " (RF-51).",
                ipOrigen
        );
    }

    /**
     * Modificación auditada del Código de Activo Institucional (exclusivo ADMINISTRADOR_TI - RF-51).
     */
    @Transactional
    public void actualizarCodigoActivo(
            Long equipoId,
            String nuevoCodigoActivo,
            String justificacion,
            String usuarioRedActor,
            String ipOrigen) {
        Usuario actor = usuarioRepository.findByUsuarioRedIgnoreCase(usuarioRedActor)
                .orElseThrow(() -> new AccessDeniedException("Usuario no autorizado."));
        if (actor.getRol() != RolUsuario.ADMINISTRADOR_TI) {
            throw new AccessDeniedException("Únicamente el Administrador de TI puede modificar el Código de Activo Institucional.");
        }

        Equipo equipo = equipoRepository.findWithUbicacionById(equipoId)
                .orElseThrow(() -> new IllegalArgumentException("El equipo solicitado no existe."));

        if (nuevoCodigoActivo == null || nuevoCodigoActivo.isBlank()) {
            throw new IllegalArgumentException("Debe indicar el nuevo código de activo institucional.");
        }
        String codigoLimpio = nuevoCodigoActivo.trim().toUpperCase(java.util.Locale.ROOT);
        if (codigoLimpio.length() > 30 || !codigoLimpio.matches("[A-Z0-9_-]{3,30}")) {
            throw new IllegalArgumentException("El código de activo debe tener entre 3 y 30 caracteres (letras, números, guion o guion bajo).");
        }
        if (justificacion == null || justificacion.isBlank()) {
            throw new IllegalArgumentException("Debe escribir la justificación para modificar el código de activo.");
        }
        if (codigoLimpio.equalsIgnoreCase(equipo.getCodigoActivo())) {
            throw new IllegalArgumentException("El código ingresado coincide con el código de activo actual.");
        }
        if (equipoRepository.existsByCodigoActivoIgnoreCaseAndIdNot(codigoLimpio, equipo.getId())) {
            throw new IllegalArgumentException("Ya existe otro equipo registrado con el código de activo '" + codigoLimpio + "'.");
        }

        String codigoAnterior = equipo.getCodigoActivo();
        String justificacionLimpia = truncar(justificacion.trim(), 255);

        equipo.setCodigoActivo(codigoLimpio);
        equipoRepository.save(equipo);

        historialRepository.save(new HistorialCambioEquipo(
                equipo,
                "Código de Activo Institucional",
                codigoAnterior,
                codigoLimpio
        ));

        bitacoraService.registrar(
                actor,
                "EQUIPO_CODIGO_ACTIVO_MODIFICADO",
                "EQUIPO",
                codigoLimpio,
                "Código de activo modificado de '" + codigoAnterior + "' a '" + codigoLimpio
                        + "' por '" + actor.getUsuarioRed() + "'. Justificación: " + justificacionLimpia + " (RF-51).",
                ipOrigen
        );
    }

    /**
     * Vincula o desvincula un equipo del inventario a un ticket desde el expediente TI (RF-33 y RF-51).
     */
    @Transactional
    public void asociarEquipoATicket(
            Long ticketId,
            Long equipoId,
            String usuarioRedActor,
            String ipOrigen) {
        Usuario actor = exigirPersonalTi(usuarioRedActor);
        Ticket ticket = ticketRepository.findWithRelacionesById(ticketId)
                .orElseThrow(() -> new IllegalArgumentException("El ticket solicitado no existe."));

        if (ticket.getEstado() == EstadoTicket.ANULADO) {
            throw new IllegalArgumentException("No se puede modificar el equipo de un ticket ANULADO.");
        }

        String anterior = ticket.getEquipo() != null ? ticket.getEquipo().getCodigoActivo() : "Sin equipo";
        Equipo nuevoEquipo = null;
        if (equipoId != null) {
            nuevoEquipo = equipoRepository.findWithUbicacionById(equipoId)
                    .orElseThrow(() -> new IllegalArgumentException("El equipo seleccionado no existe en el inventario."));
        }

        ticket.setEquipo(nuevoEquipo);
        ticketRepository.save(ticket);

        String nuevo = nuevoEquipo != null ? nuevoEquipo.getCodigoActivo() : "Sin equipo";
        bitacoraService.registrar(
                actor,
                "TICKET_EQUIPO_VINCULADO",
                "TICKET",
                ticket.getCodigoTicket(),
                "Equipo vinculado al ticket " + ticket.getCodigoTicket() + " actualizado por '"
                        + actor.getUsuarioRed() + "': " + anterior + " -> " + nuevo + " (RF-33 / RF-51).",
                ipOrigen
        );
    }

    // =========================================================================
    // Utilidades internas
    // =========================================================================

    private Usuario exigirPersonalTi(String usuarioRed) {
        Usuario actor = usuarioRepository.findByUsuarioRedIgnoreCase(usuarioRed)
                .orElseThrow(() -> new AccessDeniedException("Usuario no autorizado."));
        if (actor.getRol() != RolUsuario.ADMINISTRADOR_TI && actor.getRol() != RolUsuario.INGENIERO_SOPORTE) {
            throw new AccessDeniedException("Esta operación está restringida al personal de Soporte TI.");
        }
        return actor;
    }

    private Area resolverAreaOpcional(Long areaId, Sede sede) {
        if (areaId == null) {
            return null;
        }
        Area area = areaRepository.findWithSedeById(areaId)
                .filter(a -> Boolean.TRUE.equals(a.getActiva()))
                .orElseThrow(() -> new IllegalArgumentException("El área seleccionada no es válida o está inactiva."));

        if (area.getSede() == null || !area.getSede().getId().equals(sede.getId())) {
            throw new IllegalArgumentException("El área seleccionada no pertenece a la sede institucional indicada.");
        }
        return area;
    }

    private synchronized String generarCodigoActivoConsecutivo() {
        long siguiente = (equipoRepository.obtenerUltimoId() == null ? 0L : equipoRepository.obtenerUltimoId()) + 1L;
        String codigo = String.format("EQ-%04d", siguiente);
        while (equipoRepository.existsByCodigoActivo(codigo)) {
            siguiente++;
            codigo = String.format("EQ-%04d", siguiente);
        }
        return codigo;
    }

    private void compararYRegistrarCambio(
            List<HistorialCambioEquipo> cambios,
            Equipo equipo,
            String componente,
            String valorAnterior,
            String valorNuevo) {
        String normAnt = normalizarComparacion(valorAnterior);
        String normNuevo = normalizarComparacion(valorNuevo);
        if (!Objects.equals(normAnt, normNuevo)) {
            cambios.add(new HistorialCambioEquipo(
                    equipo,
                    truncar(componente, 60),
                    truncar(normAnt.isEmpty() ? VALOR_NO_DISPONIBLE : normAnt, 255),
                    truncar(normNuevo.isEmpty() ? VALOR_NO_DISPONIBLE : normNuevo, 255)
            ));
        }
    }

    private String normalizarComparacion(String valor) {
        if (valor == null) {
            return "";
        }
        return valor.trim().replaceAll("\\s+", " ");
    }

    private String normalizarObligatorio(String valor, int maxLen, String mensajeError) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException(mensajeError);
        }
        return truncar(valor.trim(), maxLen);
    }

    private String normalizarHardware(String valor, int maxLen) {
        if (valor == null || valor.isBlank()) {
            return VALOR_NO_DISPONIBLE;
        }
        return truncar(valor.trim().replaceAll("\\s+", " "), maxLen);
    }

    private String normalizarHardwareSinLimite(String valor) {
        if (valor == null || valor.isBlank()) {
            return VALOR_NO_DISPONIBLE;
        }
        return valor.trim();
    }

    private String formatearUbicacion(Sede sede, Area area) {
        String s = sede != null ? sede.getNombre() : "Sin sede";
        String a = area != null ? area.getNombre() : "Sin área";
        return s + " - " + a;
    }

    private String truncar(String valor, int max) {
        if (valor == null) {
            return null;
        }
        return valor.length() > max ? valor.substring(0, max) : valor;
    }
}
