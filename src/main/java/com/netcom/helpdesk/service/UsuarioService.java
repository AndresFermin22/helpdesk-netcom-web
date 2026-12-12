package com.netcom.helpdesk.service;

import com.netcom.helpdesk.dto.PerfilUsuarioDto;
import com.netcom.helpdesk.dto.UsuarioFormDto;
import com.netcom.helpdesk.entity.Area;
import com.netcom.helpdesk.entity.EstadoSolicitudRecuperacion;
import com.netcom.helpdesk.entity.EstadoTicket;
import com.netcom.helpdesk.entity.EstadoUsuario;
import com.netcom.helpdesk.entity.RolUsuario;
import com.netcom.helpdesk.entity.Sede;
import com.netcom.helpdesk.entity.Usuario;
import com.netcom.helpdesk.repository.AreaRepository;
import com.netcom.helpdesk.repository.SedeRepository;
import com.netcom.helpdesk.repository.SolicitudRecuperacionRepository;
import com.netcom.helpdesk.repository.TicketRepository;
import com.netcom.helpdesk.repository.UsuarioRepository;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UsuarioService {

    public static final List<EstadoTicket> ESTADOS_TICKET_ACTIVOS = List.of(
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

    private static final List<EstadoTicket> ESTADOS_RESUELTOS = List.of(
            EstadoTicket.RESUELTO
    );

    private static final List<RolUsuario> ROLES_TECNICOS = List.of(
            RolUsuario.ADMINISTRADOR_TI,
            RolUsuario.INGENIERO_SOPORTE
    );

    private final UsuarioRepository usuarioRepository;
    private final SedeRepository sedeRepository;
    private final AreaRepository areaRepository;
    private final TicketRepository ticketRepository;
    private final SolicitudRecuperacionRepository solicitudRecuperacionRepository;
    private final PasswordEncoder passwordEncoder;
    private final CambioClaveService cambioClaveService;
    private final BitacoraService bitacoraService;

    public UsuarioService(
            UsuarioRepository usuarioRepository,
            SedeRepository sedeRepository,
            AreaRepository areaRepository,
            TicketRepository ticketRepository,
            SolicitudRecuperacionRepository solicitudRecuperacionRepository,
            PasswordEncoder passwordEncoder,
            CambioClaveService cambioClaveService,
            BitacoraService bitacoraService) {
        this.usuarioRepository = usuarioRepository;
        this.sedeRepository = sedeRepository;
        this.areaRepository = areaRepository;
        this.ticketRepository = ticketRepository;
        this.solicitudRecuperacionRepository = solicitudRecuperacionRepository;
        this.passwordEncoder = passwordEncoder;
        this.cambioClaveService = cambioClaveService;
        this.bitacoraService = bitacoraService;
    }

    public record ResumenBajaUsuario(
            Usuario usuario,
            long ticketsActivosAsignados,
            List<Usuario> tecnicosDisponibles
    ) {
    }

    public static class ValidacionUsuarioException extends RuntimeException {
        private static final long serialVersionUID = 1L;
        private final Map<String, String> erroresCampos;

        public ValidacionUsuarioException(Map<String, String> erroresCampos) {
            super("Existen errores de validación en los datos del usuario.");
            this.erroresCampos = erroresCampos;
        }

        public Map<String, String> getErroresCampos() {
            return erroresCampos;
        }
    }

    // =========================================================================
    // RF-12: Directorio y catálogos de apoyo
    // =========================================================================

    @Transactional(readOnly = true)
    public List<Usuario> buscarUsuarios(
            String texto,
            Long sedeId,
            RolUsuario rol,
            EstadoUsuario estado) {
        String filtroTexto = (texto == null || texto.isBlank()) ? null : texto.trim();
        return usuarioRepository.buscarConFiltros(filtroTexto, sedeId, rol, estado);
    }

    @Transactional(readOnly = true)
    public List<Sede> listarSedesActivas() {
        return sedeRepository.findByActivaTrueOrderByNombreAsc();
    }

    @Transactional(readOnly = true)
    public List<Area> listarAreasActivas() {
        return areaRepository.findByActivaTrueOrderByNombreAsc();
    }

    @Transactional(readOnly = true)
    public long contarRecuperacionesPendientes() {
        return solicitudRecuperacionRepository.countByEstado(EstadoSolicitudRecuperacion.PENDIENTE);
    }

    @Transactional(readOnly = true)
    public Usuario obtenerPorId(Long id) {
        return usuarioRepository.findWithUbicacionById(id)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró el colaborador solicitado."));
    }

    // =========================================================================
    // RF-13 y RF-14: Creación de colaborador con validación de unicidad y BCrypt
    // =========================================================================

    @Transactional
    public Usuario crearUsuario(
            UsuarioFormDto dto,
            String adminUsuarioRed,
            String ipOrigen) {

        Map<String, String> errores = new LinkedHashMap<>();

        String nombres = limpiar(dto.getNombresApellidos());
        String cedula = normalizarCedula(dto.getCedula());
        String usuarioRed = limpiar(dto.getUsuarioRed());
        String correo = limpiar(dto.getCorreoInstitucional());
        String cargo = limpiar(dto.getCargo());
        String jefe = limpiarOpcional(dto.getJefeInmediato());
        String claveTemporal = dto.getClaveTemporal() == null ? "" : dto.getClaveTemporal();

        if (!cedula.matches("\\d{6,12}")) {
            errores.put("cedula", "La cédula debe contener únicamente números (entre 6 y 12 dígitos).");
        } else if (usuarioRepository.existsByCedula(cedula)) {
            errores.put("cedula", "Ya existe un colaborador registrado con esta cédula.");
        }

        if (usuarioRed.contains(" ")) {
            errores.put("usuarioRed", "El usuario de red no debe contener espacios.");
        } else if (usuarioRepository.existsByUsuarioRedIgnoreCase(usuarioRed)) {
            errores.put("usuarioRed", "Ya existe un colaborador registrado con este usuario de red.");
        }

        if (usuarioRepository.existsByCorreoInstitucionalIgnoreCase(correo)) {
            errores.put("correoInstitucional", "Ya existe un colaborador registrado con este correo institucional.");
        }

        Sede sede = resolverSede(dto.getSedeId(), errores);
        Area area = resolverAreaPertenecienteASede(dto.getAreaId(), sede, errores);

        if (claveTemporal.isBlank()) {
            errores.put("claveTemporal", "Debe asignar una contraseña temporal inicial.");
        } else {
            try {
                cambioClaveService.validarPoliticaClave(claveTemporal);
            } catch (IllegalArgumentException ex) {
                errores.put("claveTemporal", ex.getMessage());
            }
        }

        if (!errores.isEmpty()) {
            throw new ValidacionUsuarioException(errores);
        }

        Usuario admin = obtenerActor(adminUsuarioRed);

        Usuario nuevo = new Usuario();
        nuevo.setNombresApellidos(nombres);
        nuevo.setCedula(cedula);
        nuevo.setUsuarioRed(usuarioRed);
        nuevo.setCorreoInstitucional(correo);
        nuevo.setSede(sede);
        nuevo.setArea(area);
        nuevo.setCargo(cargo);
        nuevo.setJefeInmediato(jefe);
        nuevo.setRol(dto.getRol());
        nuevo.setClaveHash(passwordEncoder.encode(claveTemporal));
        nuevo.setRequiereCambioClave(Boolean.TRUE); // RF-05 y RF-13
        nuevo.setIntentosFallidos(0);
        nuevo.setBloqueadoHasta(null);
        nuevo.setEstado(EstadoUsuario.ACTIVO);

        Usuario guardado = usuarioRepository.save(nuevo);

        bitacoraService.registrar(
                admin,
                "USUARIO_CREADO",
                "USUARIO",
                String.valueOf(guardado.getId()),
                "Usuario '" + guardado.getUsuarioRed() + "' (" + guardado.getNombresApellidos()
                        + ", rol " + guardado.getRol().name() + ", sede " + sede.getNombre()
                        + ", área " + area.getNombre() + ") creado por '" + admin.getUsuarioRed()
                        + "' con cambio de clave obligatorio en primer ingreso (RF-13).",
                ipOrigen
        );

        return guardado;
    }

    // =========================================================================
    // RF-14, RF-15 y RF-16: Edición laboral y cambio auditado de rol
    // =========================================================================

    @Transactional
    public Usuario actualizarUsuario(
            Long id,
            UsuarioFormDto dto,
            String adminUsuarioRed,
            String ipOrigen) {

        Usuario existente = usuarioRepository.findWithUbicacionById(id)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró el colaborador a editar."));

        Map<String, String> errores = new LinkedHashMap<>();

        String nombres = limpiar(dto.getNombresApellidos());
        String cedula = normalizarCedula(dto.getCedula());
        String usuarioRed = limpiar(dto.getUsuarioRed());
        String correo = limpiar(dto.getCorreoInstitucional());
        String cargo = limpiar(dto.getCargo());
        String jefe = limpiarOpcional(dto.getJefeInmediato());

        if (!cedula.matches("\\d{6,12}")) {
            errores.put("cedula", "La cédula debe contener únicamente números (entre 6 y 12 dígitos).");
        } else if (usuarioRepository.existsByCedulaAndIdNot(cedula, id)) {
            errores.put("cedula", "Ya existe otro colaborador registrado con esta cédula.");
        }

        if (usuarioRed.contains(" ")) {
            errores.put("usuarioRed", "El usuario de red no debe contener espacios.");
        } else if (usuarioRepository.existsByUsuarioRedIgnoreCaseAndIdNot(usuarioRed, id)) {
            errores.put("usuarioRed", "Ya existe otro colaborador registrado con este usuario de red.");
        }

        if (usuarioRepository.existsByCorreoInstitucionalIgnoreCaseAndIdNot(correo, id)) {
            errores.put("correoInstitucional", "Ya existe otro colaborador registrado con este correo institucional.");
        }

        Sede sede = resolverSede(dto.getSedeId(), errores);
        Area area = resolverAreaPertenecienteASede(dto.getAreaId(), sede, errores);

        RolUsuario rolAnterior = existente.getRol();
        RolUsuario rolNuevo = dto.getRol();
        boolean cambioRol = rolNuevo != null && rolAnterior != rolNuevo;

        if (cambioRol) {
            if (existente.getUsuarioRed().equalsIgnoreCase(adminUsuarioRed)
                    && rolNuevo != RolUsuario.ADMINISTRADOR_TI) {
                errores.put("rol", "No puede degradar su propio rol de Administrador de TI.");
            } else if (rolAnterior == RolUsuario.ADMINISTRADOR_TI
                    && rolNuevo != RolUsuario.ADMINISTRADOR_TI
                    && existente.getEstado() == EstadoUsuario.ACTIVO
                    && usuarioRepository.countByRolAndEstado(RolUsuario.ADMINISTRADOR_TI, EstadoUsuario.ACTIVO) <= 1) {
                errores.put("rol", "No puede cambiar el rol del último Administrador de TI activo del sistema.");
            }
        }

        if (!errores.isEmpty()) {
            throw new ValidacionUsuarioException(errores);
        }

        Usuario admin = obtenerActor(adminUsuarioRed);

        existente.setNombresApellidos(nombres);
        existente.setCedula(cedula);
        existente.setUsuarioRed(usuarioRed);
        existente.setCorreoInstitucional(correo);
        existente.setSede(sede);
        existente.setArea(area);
        existente.setCargo(cargo);
        existente.setJefeInmediato(jefe);
        existente.setRol(rolNuevo);

        Usuario actualizado = usuarioRepository.save(existente);

        bitacoraService.registrar(
                admin,
                "USUARIO_ACTUALIZADO",
                "USUARIO",
                String.valueOf(actualizado.getId()),
                "Datos laborales actualizados para '" + actualizado.getUsuarioRed()
                        + "' (sede: " + sede.getNombre() + ", área: " + area.getNombre()
                        + ", cargo: " + cargo + ") por '" + admin.getUsuarioRed() + "' (RF-15).",
                ipOrigen
        );

        if (cambioRol) {
            bitacoraService.registrar(
                    admin,
                    "CAMBIO_ROL_USUARIO",
                    "USUARIO",
                    String.valueOf(actualizado.getId()),
                    "Cambio de rol del usuario '" + actualizado.getUsuarioRed() + "': rol anterior = "
                            + rolAnterior.name() + ", rol nuevo = " + rolNuevo.name()
                            + ", responsable = '" + admin.getUsuarioRed() + "' (RF-16).",
                    ipOrigen
            );
        }

        return actualizado;
    }

    // =========================================================================
    // RF-17: Baja lógica controlada, reasignación de tickets y reactivación
    // =========================================================================

    @Transactional(readOnly = true)
    public ResumenBajaUsuario obtenerResumenBaja(Long id) {
        Usuario usuario = obtenerPorId(id);
        long ticketsActivos = ticketRepository.countByTecnicoAsignadoIdAndEstadoIn(id, ESTADOS_TICKET_ACTIVOS);
        List<Usuario> tecnicosDisponibles = usuarioRepository
                .findByRolInAndEstadoAndIdNotOrderByNombresApellidosAsc(ROLES_TECNICOS, EstadoUsuario.ACTIVO, id);
        return new ResumenBajaUsuario(usuario, ticketsActivos, tecnicosDisponibles);
    }

    @Transactional
    public int darDeBajaUsuario(
            Long id,
            Long tecnicoDestinoId,
            String adminUsuarioRed,
            String ipOrigen) {

        Usuario usuario = usuarioRepository.findWithUbicacionById(id)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró el colaborador indicado."));

        if (usuario.getEstado() == EstadoUsuario.INACTIVO) {
            throw new IllegalArgumentException("El usuario '" + usuario.getUsuarioRed() + "' ya se encuentra inactivo.");
        }

        if (usuario.getUsuarioRed().equalsIgnoreCase(adminUsuarioRed)) {
            throw new IllegalArgumentException("No puede inhabilitar su propia cuenta de Administrador de TI.");
        }

        if (usuario.getRol() == RolUsuario.ADMINISTRADOR_TI
                && usuarioRepository.countByRolAndEstado(RolUsuario.ADMINISTRADOR_TI, EstadoUsuario.ACTIVO) <= 1) {
            throw new IllegalArgumentException("No es posible inhabilitar al último Administrador de TI activo.");
        }

        Usuario admin = obtenerActor(adminUsuarioRed);
        long ticketsActivos = ticketRepository.countByTecnicoAsignadoIdAndEstadoIn(id, ESTADOS_TICKET_ACTIVOS);
        int reasignados = 0;

        if (ticketsActivos > 0) {
            if (tecnicoDestinoId == null) {
                throw new IllegalArgumentException(
                        "Este colaborador tiene " + ticketsActivos
                                + " ticket(s) activo(s) asignado(s). Debe seleccionar un técnico destino para reasignarlos antes de completar la baja.");
            }
            if (tecnicoDestinoId.equals(id)) {
                throw new IllegalArgumentException("El técnico destino debe ser distinto al usuario que se da de baja.");
            }

            Usuario tecnicoDestino = usuarioRepository.findById(tecnicoDestinoId)
                    .orElseThrow(() -> new IllegalArgumentException("El técnico destino seleccionado no existe."));

            if (tecnicoDestino.getEstado() != EstadoUsuario.ACTIVO
                    || !ROLES_TECNICOS.contains(tecnicoDestino.getRol())) {
                throw new IllegalArgumentException(
                        "El técnico destino debe estar ACTIVO y tener rol Ingeniero de Soporte o Administrador de TI.");
            }

            reasignados = ticketRepository.reasignarTicketsActivos(
                    id,
                    tecnicoDestino,
                    ESTADOS_TICKET_ACTIVOS,
                    LocalDateTime.now()
            );

            bitacoraService.registrar(
                    admin,
                    "REASIGNACION_TICKETS_BAJA",
                    "USUARIO",
                    String.valueOf(usuario.getId()),
                    "Se reasignaron " + reasignados + " ticket(s) activo(s) del técnico saliente '"
                            + usuario.getUsuarioRed() + "' al técnico '" + tecnicoDestino.getUsuarioRed()
                            + "' antes de su inhabilitación por '" + admin.getUsuarioRed() + "' (RF-17).",
                    ipOrigen
            );
        }

        // Baja lógica estricta: nunca se hace DELETE físico (RF-17)
        usuario.setEstado(EstadoUsuario.INACTIVO);
        usuarioRepository.save(usuario);

        bitacoraService.registrar(
                admin,
                "USUARIO_INHABILITADO",
                "USUARIO",
                String.valueOf(usuario.getId()),
                "Usuario '" + usuario.getUsuarioRed() + "' (" + usuario.getNombresApellidos()
                        + ") cambiado a estado INACTIVO por '" + admin.getUsuarioRed()
                        + "'. Historial de tickets conservado"
                        + (reasignados > 0 ? " (" + reasignados + " ticket(s) reasignado(s))." : "."),
                ipOrigen
        );

        return reasignados;
    }

    @Transactional
    public Usuario reactivarUsuario(
            Long id,
            String adminUsuarioRed,
            String ipOrigen) {

        Usuario usuario = usuarioRepository.findWithUbicacionById(id)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró el colaborador indicado."));

        if (usuario.getEstado() == EstadoUsuario.ACTIVO) {
            throw new IllegalArgumentException("El usuario '" + usuario.getUsuarioRed() + "' ya se encuentra activo.");
        }

        Usuario admin = obtenerActor(adminUsuarioRed);

        usuario.setEstado(EstadoUsuario.ACTIVO);
        usuario.setIntentosFallidos(0);
        usuario.setBloqueadoHasta(null);
        Usuario reactivado = usuarioRepository.save(usuario);

        bitacoraService.registrar(
                admin,
                "USUARIO_REACTIVADO",
                "USUARIO",
                String.valueOf(reactivado.getId()),
                "Usuario '" + reactivado.getUsuarioRed() + "' reactivado a estado ACTIVO por '"
                        + admin.getUsuarioRed() + "' (intentos fallidos y bloqueo reiniciados) (RF-17).",
                ipOrigen
        );

        return reactivado;
    }

    // =========================================================================
    // RF-18: Perfil Institucional y Totalizadores reales desde TicketRepository
    // =========================================================================

    @Transactional(readOnly = true)
    public PerfilUsuarioDto obtenerPerfilActual(String usuarioRed) {
        Usuario usuario = usuarioRepository.findWithUbicacionByUsuarioRedIgnoreCase(usuarioRed)
                .orElseThrow(() -> new IllegalStateException("No se encontró el usuario autenticado."));

        Long uid = usuario.getId();

        // RF-18: totalizadores de tickets propios (excluyendo ANULADO)
        long propiosAbiertos = ticketRepository.countBySolicitanteIdAndEstadoIn(uid, ESTADOS_ABIERTOS);
        long propiosEnProceso = ticketRepository.countBySolicitanteIdAndEstadoIn(uid, ESTADOS_EN_PROCESO);
        long propiosResueltos = ticketRepository.countBySolicitanteIdAndEstadoIn(uid, ESTADOS_RESUELTOS);
        long propiosTotal = ticketRepository.countBySolicitanteIdAndEstadoNot(uid, EstadoTicket.ANULADO);

        // Totalizadores como técnico asignado (para Ingeniero de Soporte y Administrador de TI)
        long asignadosTotal = 0;
        long asignadosEnProceso = 0;
        long asignadosResueltos = 0;
        if (ROLES_TECNICOS.contains(usuario.getRol())) {
            asignadosTotal = ticketRepository.countByTecnicoAsignadoIdAndEstadoNot(uid, EstadoTicket.ANULADO);
            asignadosEnProceso = ticketRepository.countByTecnicoAsignadoIdAndEstadoIn(uid, ESTADOS_TICKET_ACTIVOS);
            asignadosResueltos = ticketRepository.countByTecnicoAsignadoIdAndEstadoIn(uid, ESTADOS_RESUELTOS);
        }

        boolean tieneFoto = usuario.getFotoPerfil() != null && !usuario.getFotoPerfil().isBlank();
        String iniciales = FotoPerfilService.calcularIniciales(usuario.getNombresApellidos());

        return new PerfilUsuarioDto(
                usuario.getNombresApellidos(),
                iniciales,
                tieneFoto,
                usuario.getCedula(),
                usuario.getUsuarioRed(),
                usuario.getCorreoInstitucional(),
                usuario.getSede() != null ? usuario.getSede().getNombre() : "Sin asignar",
                usuario.getArea() != null ? usuario.getArea().getNombre() : "Sin asignar",
                usuario.getCargo(),
                usuario.getJefeInmediato(),
                usuario.getRol(),
                usuario.getEstado(),
                propiosTotal,
                propiosAbiertos,
                propiosEnProceso,
                propiosResueltos,
                asignadosTotal,
                asignadosEnProceso,
                asignadosResueltos
        );
    }

    // =========================================================================
    // Utilidades internas
    // =========================================================================

    private Usuario obtenerActor(String adminUsuarioRed) {
        return usuarioRepository.findByUsuarioRedIgnoreCase(adminUsuarioRed)
                .orElseThrow(() -> new IllegalStateException("No se encontró el administrador autenticado."));
    }

    private Sede resolverSede(Long sedeId, Map<String, String> errores) {
        if (sedeId == null) {
            errores.put("sedeId", "Debe seleccionar una sede institucional.");
            return null;
        }
        return sedeRepository.findById(sedeId)
                .filter(s -> Boolean.TRUE.equals(s.getActiva()))
                .orElseGet(() -> {
                    errores.put("sedeId", "La sede seleccionada no es válida o está inactiva.");
                    return null;
                });
    }

    private Area resolverAreaPertenecienteASede(Long areaId, Sede sede, Map<String, String> errores) {
        if (areaId == null) {
            errores.put("areaId", "Debe seleccionar un área o departamento.");
            return null;
        }
        Area area = areaRepository.findWithSedeById(areaId)
                .filter(a -> Boolean.TRUE.equals(a.getActiva()))
                .orElse(null);

        if (area == null) {
            errores.put("areaId", "El área seleccionada no es válida o está inactiva.");
            return null;
        }

        if (sede != null && (area.getSede() == null || !area.getSede().getId().equals(sede.getId()))) {
            errores.put("areaId", "El área seleccionada no pertenece a la sede institucional elegida.");
            return null;
        }

        return area;
    }

    private String limpiar(String valor) {
        return valor == null ? "" : valor.trim();
    }

    private String limpiarOpcional(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        return valor.trim();
    }

    private String normalizarCedula(String cedula) {
        if (cedula == null) {
            return "";
        }
        return cedula.replace(".", "").replace(" ", "").trim();
    }
}
