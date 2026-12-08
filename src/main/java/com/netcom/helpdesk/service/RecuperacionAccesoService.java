package com.netcom.helpdesk.service;

import com.netcom.helpdesk.entity.Area;
import com.netcom.helpdesk.entity.EstadoSolicitudRecuperacion;
import com.netcom.helpdesk.entity.EstadoUsuario;
import com.netcom.helpdesk.entity.SolicitudRecuperacion;
import com.netcom.helpdesk.entity.Usuario;
import com.netcom.helpdesk.repository.AreaRepository;
import com.netcom.helpdesk.repository.SolicitudRecuperacionRepository;
import com.netcom.helpdesk.repository.UsuarioRepository;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RecuperacionAccesoService {

    private static final int MINUTOS_VIGENCIA_CODIGO = 30;
    private static final int LONGITUD_CODIGO_TEMPORAL = 8;
    private static final String ALFABETO_CODIGO = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final DateTimeFormatter FORMATO_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy hh:mm a");

    private final SolicitudRecuperacionRepository solicitudRepository;
    private final UsuarioRepository usuarioRepository;
    private final AreaRepository areaRepository;
    private final PasswordEncoder passwordEncoder;
    private final CambioClaveService cambioClaveService;
    private final BitacoraService bitacoraService;

    public RecuperacionAccesoService(
            SolicitudRecuperacionRepository solicitudRepository,
            UsuarioRepository usuarioRepository,
            AreaRepository areaRepository,
            PasswordEncoder passwordEncoder,
            CambioClaveService cambioClaveService,
            BitacoraService bitacoraService) {
        this.solicitudRepository = solicitudRepository;
        this.usuarioRepository = usuarioRepository;
        this.areaRepository = areaRepository;
        this.passwordEncoder = passwordEncoder;
        this.cambioClaveService = cambioClaveService;
        this.bitacoraService = bitacoraService;
    }

    public record ResultadoAprobacion(
            String codigoSolicitud,
            String usuarioRedBeneficiario,
            String nombreBeneficiario,
            String correoBeneficiario,
            String codigoTemporalPlano,
            LocalDateTime expiraEn
    ) {
        public String getExpiraEnFormateado() {
            return expiraEn != null ? expiraEn.format(FORMATO_HORA) : "";
        }
    }

    @Transactional(readOnly = true)
    public List<Area> listarAreasActivas() {
        return areaRepository.findByActivaTrueOrderByNombreAsc();
    }

    /**
     * Registra una solicitud verificada de recuperación de acceso (RF-09).
     * Solo guarda el registro si el usuario existe, está ACTIVO, coinciden cédula y área,
     * y no tiene otra solicitud PENDIENTE. Nunca revela al solicitante si los datos coincidieron.
     */
    @Transactional
    public void registrarSolicitud(
            String usuarioRed,
            String cedula,
            String areaReportada,
            String ipOrigen) {

        if (usuarioRed == null || usuarioRed.isBlank()
                || cedula == null || cedula.isBlank()
                || areaReportada == null || areaReportada.isBlank()) {
            throw new IllegalArgumentException(
                    "Debe diligenciar su usuario de red institucional, número de cédula y área clínica.");
        }

        String usuarioLimpio = usuarioRed.trim();
        String cedulaLimpia = cedula.trim();
        String areaLimpia = areaReportada.trim();

        Optional<Usuario> usuarioOpt = usuarioRepository.findByUsuarioRedIgnoreCase(usuarioLimpio);
        if (usuarioOpt.isEmpty()) {
            return;
        }

        Usuario usuario = usuarioOpt.get();
        if (usuario.getEstado() != EstadoUsuario.ACTIVO) {
            return;
        }

        if (!normalizarCedula(usuario.getCedula()).equals(normalizarCedula(cedulaLimpia))) {
            return;
        }

        if (usuario.getArea() == null || !usuario.getArea().getNombre().equalsIgnoreCase(areaLimpia)) {
            return;
        }

        // RF-09: impedir acumular más de una solicitud pendiente para la misma cuenta
        if (solicitudRepository.existsByUsuarioIdAndEstado(usuario.getId(), EstadoSolicitudRecuperacion.PENDIENTE)) {
            return;
        }

        SolicitudRecuperacion solicitud = new SolicitudRecuperacion();
        solicitud.setCodigoSolicitud(generarCodigoSolicitudConsecutivo());
        solicitud.setUsuario(usuario);
        solicitud.setUsuarioRedReportado(usuarioLimpio);
        solicitud.setCedulaReportada(truncar(cedulaLimpia, 20));
        solicitud.setAreaReportada(truncar(areaLimpia, 140));
        solicitud.setEstado(EstadoSolicitudRecuperacion.PENDIENTE);

        SolicitudRecuperacion guardada = solicitudRepository.save(solicitud);

        bitacoraService.registrar(
                usuario,
                "SOLICITUD_RECUPERACION_CREADA",
                "SOLICITUD_RECUPERACION",
                guardada.getCodigoSolicitud(),
                "Solicitud de recuperación de acceso registrada para '" + usuario.getUsuarioRed()
                        + "' en el área '" + areaLimpia + "' (RF-09).",
                ipOrigen
        );
    }

    /**
     * Marca automáticamente como EXPIRADA las solicitudes ATENDIDA cuyo vencimiento ya pasó.
     */
    @Transactional
    public void expirarSolicitudesVencidas() {
        List<SolicitudRecuperacion> vencidas = solicitudRepository.findByEstadoAndExpiraEnLessThanEqual(
                EstadoSolicitudRecuperacion.ATENDIDA,
                LocalDateTime.now()
        );
        if (!vencidas.isEmpty()) {
            for (SolicitudRecuperacion solicitud : vencidas) {
                solicitud.setEstado(EstadoSolicitudRecuperacion.EXPIRADA);
            }
            solicitudRepository.saveAll(vencidas);
        }
    }

    @Transactional
    public List<SolicitudRecuperacion> listarTodasSolicitudes() {
        expirarSolicitudesVencidas();
        return solicitudRepository.findAllByOrderByCreadoEnDesc();
    }

    /**
     * Aprueba una solicitud PENDIENTE, genera código temporal aleatorio seguro de 8 caracteres,
     * guarda únicamente su hash BCrypt con vigencia de 30 minutos y audita la operación (RF-10, RF-11).
     */
    @Transactional
    public ResultadoAprobacion aprobarSolicitud(
            Long solicitudId,
            String usuarioRedAutorizador,
            String ipOrigen) {

        expirarSolicitudesVencidas();

        SolicitudRecuperacion solicitud = solicitudRepository.findWithRelacionesById(solicitudId)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró la solicitud indicada."));

        if (solicitud.getEstado() != EstadoSolicitudRecuperacion.PENDIENTE) {
            throw new IllegalArgumentException(
                    "Solo se pueden aprobar solicitudes en estado PENDIENTE (estado actual: "
                            + solicitud.getEstado().name() + ").");
        }

        Usuario autorizador = usuarioRepository.findByUsuarioRedIgnoreCase(usuarioRedAutorizador)
                .orElseThrow(() -> new IllegalStateException("No se encontró el usuario TI autenticado."));

        String codigoPlano = generarCodigoTemporalSeguro();
        LocalDateTime ahora = LocalDateTime.now();
        LocalDateTime expiraEn = ahora.plusMinutes(MINUTOS_VIGENCIA_CODIGO);

        solicitud.setCodigoTemporalHash(passwordEncoder.encode(codigoPlano));
        solicitud.setExpiraEn(expiraEn);
        solicitud.setAutorizadoPor(autorizador);
        solicitud.setProcesadoEn(ahora);
        solicitud.setEstado(EstadoSolicitudRecuperacion.ATENDIDA);
        solicitudRepository.save(solicitud);

        Usuario beneficiario = solicitud.getUsuario();
        bitacoraService.registrar(
                autorizador,
                "SOLICITUD_RECUPERACION_APROBADA",
                "SOLICITUD_RECUPERACION",
                solicitud.getCodigoSolicitud(),
                "Solicitud " + solicitud.getCodigoSolicitud() + " aprobada para '"
                        + beneficiario.getUsuarioRed() + "' por '" + autorizador.getUsuarioRed()
                        + "'. Código temporal de un solo uso válido hasta " + expiraEn.format(FORMATO_HORA) + " (RF-10).",
                ipOrigen
        );

        return new ResultadoAprobacion(
                solicitud.getCodigoSolicitud(),
                beneficiario.getUsuarioRed(),
                beneficiario.getNombresApellidos(),
                beneficiario.getCorreoInstitucional(),
                codigoPlano,
                expiraEn
        );
    }

    /**
     * Rechaza una solicitud PENDIENTE dejando registro del responsable y fecha en bitácora (RF-10).
     */
    @Transactional
    public String rechazarSolicitud(
            Long solicitudId,
            String usuarioRedAutorizador,
            String ipOrigen) {

        expirarSolicitudesVencidas();

        SolicitudRecuperacion solicitud = solicitudRepository.findWithRelacionesById(solicitudId)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró la solicitud indicada."));

        if (solicitud.getEstado() != EstadoSolicitudRecuperacion.PENDIENTE) {
            throw new IllegalArgumentException(
                    "Solo se pueden rechazar solicitudes en estado PENDIENTE (estado actual: "
                            + solicitud.getEstado().name() + ").");
        }

        Usuario autorizador = usuarioRepository.findByUsuarioRedIgnoreCase(usuarioRedAutorizador)
                .orElseThrow(() -> new IllegalStateException("No se encontró el usuario TI autenticado."));

        solicitud.setEstado(EstadoSolicitudRecuperacion.RECHAZADA);
        solicitud.setAutorizadoPor(autorizador);
        solicitud.setProcesadoEn(LocalDateTime.now());
        solicitudRepository.save(solicitud);

        bitacoraService.registrar(
                autorizador,
                "SOLICITUD_RECUPERACION_RECHAZADA",
                "SOLICITUD_RECUPERACION",
                solicitud.getCodigoSolicitud(),
                "Solicitud " + solicitud.getCodigoSolicitud() + " rechazada por '"
                        + autorizador.getUsuarioRed() + "'.",
                ipOrigen
        );

        return solicitud.getCodigoSolicitud();
    }

    /**
     * Restablece la contraseña personal utilizando un código temporal vigente de un solo uso (RF-11, RF-05).
     */
    @Transactional
    public void restablecerClaveConCodigo(
            String usuarioRed,
            String codigoTemporal,
            String nuevaClave,
            String confirmarClave,
            String ipOrigen) {

        if (usuarioRed == null || usuarioRed.isBlank()
                || codigoTemporal == null || codigoTemporal.isBlank()
                || nuevaClave == null || nuevaClave.isBlank()
                || confirmarClave == null || confirmarClave.isBlank()) {
            throw new IllegalArgumentException("Todos los campos son obligatorios para restablecer su contraseña.");
        }

        if (!nuevaClave.equals(confirmarClave)) {
            throw new IllegalArgumentException("La confirmación no coincide con la nueva contraseña.");
        }

        cambioClaveService.validarPoliticaClave(nuevaClave);
        expirarSolicitudesVencidas();

        Optional<Usuario> usuarioOpt = usuarioRepository.findByUsuarioRedIgnoreCase(usuarioRed.trim());
        if (usuarioOpt.isEmpty() || usuarioOpt.get().getEstado() != EstadoUsuario.ACTIVO) {
            throw new IllegalArgumentException("El usuario o código temporal no es válido o ha expirado.");
        }

        Usuario usuario = usuarioOpt.get();
        LocalDateTime ahora = LocalDateTime.now();
        String codigoNormalizado = codigoTemporal.trim().toUpperCase(Locale.ROOT);

        List<SolicitudRecuperacion> atendidas = solicitudRepository
                .findByUsuarioIdAndEstadoOrderByProcesadoEnDesc(
                        usuario.getId(),
                        EstadoSolicitudRecuperacion.ATENDIDA
                );

        SolicitudRecuperacion solicitudValida = null;
        for (SolicitudRecuperacion candidata : atendidas) {
            if (candidata.getExpiraEn() != null
                    && ahora.isBefore(candidata.getExpiraEn())
                    && candidata.getCodigoTemporalHash() != null
                    && passwordEncoder.matches(codigoNormalizado, candidata.getCodigoTemporalHash())) {
                solicitudValida = candidata;
                break;
            }
        }

        if (solicitudValida == null) {
            throw new IllegalArgumentException("El usuario o código temporal no es válido o ha expirado.");
        }

        if (passwordEncoder.matches(nuevaClave, usuario.getClaveHash())) {
            throw new IllegalArgumentException("La nueva contraseña debe ser distinta a la contraseña actual.");
        }

        usuario.setClaveHash(passwordEncoder.encode(nuevaClave));
        usuario.setIntentosFallidos(0);
        usuario.setBloqueadoHasta(null);
        usuario.setRequiereCambioClave(Boolean.FALSE);
        usuarioRepository.save(usuario);

        solicitudValida.setEstado(EstadoSolicitudRecuperacion.USADA);
        solicitudRepository.save(solicitudValida);

        bitacoraService.registrar(
                usuario,
                "CLAVE_RESTABLECIDA_CODIGO",
                "SOLICITUD_RECUPERACION",
                solicitudValida.getCodigoSolicitud(),
                "Contraseña restablecida exitosamente con código temporal de un solo uso ("
                        + solicitudValida.getCodigoSolicitud() + "). Bloqueos y contador de intentos limpiados (RF-11).",
                ipOrigen
        );
    }

    private synchronized String generarCodigoSolicitudConsecutivo() {
        long siguiente = (solicitudRepository.obtenerUltimoId() == null ? 0L : solicitudRepository.obtenerUltimoId()) + 1L;
        String codigo = String.format("REC-%03d", siguiente);
        while (solicitudRepository.existsByCodigoSolicitud(codigo)) {
            siguiente++;
            codigo = String.format("REC-%03d", siguiente);
        }
        return codigo;
    }

    private String generarCodigoTemporalSeguro() {
        StringBuilder sb = new StringBuilder(LONGITUD_CODIGO_TEMPORAL);
        for (int i = 0; i < LONGITUD_CODIGO_TEMPORAL; i++) {
            int idx = SECURE_RANDOM.nextInt(ALFABETO_CODIGO.length());
            sb.append(ALFABETO_CODIGO.charAt(idx));
        }
        return sb.toString();
    }

    private String normalizarCedula(String cedula) {
        if (cedula == null) {
            return "";
        }
        return cedula.replace(".", "").replace(" ", "").trim();
    }

    private String truncar(String valor, int max) {
        return valor.length() > max ? valor.substring(0, max) : valor;
    }
}
