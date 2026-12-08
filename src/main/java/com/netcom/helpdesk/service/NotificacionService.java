package com.netcom.helpdesk.service;

import com.netcom.helpdesk.entity.EstadoUsuario;
import com.netcom.helpdesk.entity.Notificacion;
import com.netcom.helpdesk.entity.PrioridadTicket;
import com.netcom.helpdesk.entity.RolUsuario;
import com.netcom.helpdesk.entity.Ticket;
import com.netcom.helpdesk.entity.Usuario;
import com.netcom.helpdesk.repository.NotificacionRepository;
import com.netcom.helpdesk.repository.UsuarioRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificacionService {

    private final NotificacionRepository notificacionRepository;
    private final UsuarioRepository usuarioRepository;

    public NotificacionService(
            NotificacionRepository notificacionRepository,
            UsuarioRepository usuarioRepository) {
        this.notificacionRepository = notificacionRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Transactional
    public void crearNotificacion(Usuario destino, Ticket ticket, String tipo, String mensaje) {
        crearNotificacion(destino, ticket, tipo, mensaje, null);
    }

    @Transactional
    public void crearNotificacion(
            Usuario destino,
            Ticket ticket,
            String tipo,
            String mensaje,
            Long autorIdExcluir) {
        if (destino == null || mensaje == null || mensaje.isBlank()) {
            return;
        }
        if (autorIdExcluir != null && destino.getId() != null && destino.getId().equals(autorIdExcluir)) {
            return;
        }

        Notificacion notificacion = new Notificacion();
        notificacion.setUsuarioDestino(destino);
        notificacion.setTicket(ticket);
        notificacion.setTipo(truncar(tipo == null ? "SISTEMA" : tipo.trim(), 50));
        notificacion.setMensaje(truncar(mensaje.trim(), 300));
        notificacion.setLeida(Boolean.FALSE);
        notificacionRepository.save(notificacion);
    }

    @Transactional
    public void notificarAdministradores(
            Ticket ticket,
            String tipo,
            String mensaje,
            Long excluirUsuarioId) {
        List<Usuario> admins = usuarioRepository.findByRolInAndEstadoOrderByNombresApellidosAsc(
                List.of(RolUsuario.ADMINISTRADOR_TI),
                EstadoUsuario.ACTIVO
        );
        for (Usuario admin : admins) {
            crearNotificacion(admin, ticket, tipo, mensaje, excluirUsuarioId);
        }
    }

    /**
     * Enrutamiento configurable por prioridad (RF-40):
     * - BAJA / MEDIA: equipo operativo de soporte (INGENIERO_SOPORTE; respaldo a ADMINISTRADOR_TI si no hay ingenieros).
     * - ALTA / CRITICA: soporte operativo y administradores TI simultáneamente.
     */
    @Transactional
    public void notificarEquipoTiPorPrioridad(Ticket ticket) {
        if (ticket == null) {
            return;
        }
        PrioridadTicket prioridad = ticket.getPrioridadAprobada();
        boolean esAltaOCritica = prioridad == PrioridadTicket.ALTA || prioridad == PrioridadTicket.CRITICA;

        List<RolUsuario> rolesDestino = esAltaOCritica
                ? List.of(RolUsuario.INGENIERO_SOPORTE, RolUsuario.ADMINISTRADOR_TI)
                : List.of(RolUsuario.INGENIERO_SOPORTE);

        List<Usuario> destinatarios = usuarioRepository.findByRolInAndEstadoOrderByNombresApellidosAsc(
                rolesDestino,
                EstadoUsuario.ACTIVO
        );

        if (destinatarios.isEmpty() && !esAltaOCritica) {
            destinatarios = usuarioRepository.findByRolInAndEstadoOrderByNombresApellidosAsc(
                    List.of(RolUsuario.ADMINISTRADOR_TI),
                    EstadoUsuario.ACTIVO
            );
        }

        Long solicitanteId = ticket.getSolicitante() != null ? ticket.getSolicitante().getId() : null;
        String mensaje = "Nuevo ticket " + ticket.getCodigoTicket()
                + " [" + prioridad.name() + "] en "
                + (ticket.getSede() != null ? ticket.getSede().getNombre() : "Sede")
                + " - " + (ticket.getArea() != null ? ticket.getArea().getNombre() : "Área")
                + ": " + ticket.getAsunto();

        for (Usuario destino : destinatarios) {
            crearNotificacion(destino, ticket, "NUEVO_TICKET", mensaje, solicitanteId);
        }
    }

    /**
     * Enrutamiento al escalar o ajustar prioridad de un ticket (RF-40):
     * Si pasa a ALTA o CRITICA notifica simultáneamente al equipo de soporte operativo y a los Administradores TI.
     */
    @Transactional
    public void notificarCambioPrioridadTi(
            Ticket ticket,
            Usuario actor,
            PrioridadTicket prioridadAnterior,
            PrioridadTicket nuevaPrioridad) {
        if (ticket == null || nuevaPrioridad == null) {
            return;
        }
        boolean esAltaOCritica = nuevaPrioridad == PrioridadTicket.ALTA || nuevaPrioridad == PrioridadTicket.CRITICA;
        if (!esAltaOCritica) {
            return;
        }

        List<Usuario> destinatarios = usuarioRepository.findByRolInAndEstadoOrderByNombresApellidosAsc(
                List.of(RolUsuario.INGENIERO_SOPORTE, RolUsuario.ADMINISTRADOR_TI),
                EstadoUsuario.ACTIVO
        );
        Long actorId = actor != null ? actor.getId() : null;
        String mensaje = "El ticket " + ticket.getCodigoTicket() + " cambió de prioridad "
                + prioridadAnterior.name() + " a " + nuevaPrioridad.name()
                + (actor != null ? " por " + actor.getNombresApellidos() : "") + ".";
        for (Usuario destino : destinatarios) {
            crearNotificacion(destino, ticket, "PRIORIDAD_ESCALADA", mensaje, actorId);
        }
    }

    @Transactional(readOnly = true)
    public long contarNoLeidas(Long usuarioId) {
        if (usuarioId == null) {
            return 0L;
        }
        return notificacionRepository.countByUsuarioDestinoIdAndLeidaFalse(usuarioId);
    }

    @Transactional(readOnly = true)
    public List<Notificacion> listarPorUsuario(Long usuarioId) {
        return notificacionRepository.findByUsuarioDestinoIdOrderByCreadoEnDesc(usuarioId);
    }

    @Transactional
    public void marcarLeida(Long notificacionId, Long usuarioId) {
        notificacionRepository.findByIdAndUsuarioDestinoId(notificacionId, usuarioId)
                .ifPresent(n -> {
                    if (!Boolean.TRUE.equals(n.getLeida())) {
                        n.setLeida(Boolean.TRUE);
                        notificacionRepository.save(n);
                    }
                });
    }

    @Transactional
    public int marcarTodasLeidas(Long usuarioId) {
        return notificacionRepository.marcarTodasLeidasPorUsuario(usuarioId);
    }

    private String truncar(String valor, int max) {
        return valor.length() > max ? valor.substring(0, max) : valor;
    }
}
