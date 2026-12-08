package com.netcom.helpdesk.scheduler;

import com.netcom.helpdesk.entity.PrioridadTicket;
import com.netcom.helpdesk.entity.Ticket;
import com.netcom.helpdesk.entity.Usuario;
import com.netcom.helpdesk.repository.TicketRepository;
import com.netcom.helpdesk.service.BitacoraService;
import com.netcom.helpdesk.service.NotificacionService;
import com.netcom.helpdesk.service.TicketService;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Motor automático de alertas preventivas (75%) y de vencimiento (100%) de SLA (RF-42).
 */
@Component
public class SlaMonitorScheduler {

    private static final Logger log = LoggerFactory.getLogger(SlaMonitorScheduler.class);

    private final TicketRepository ticketRepository;
    private final TicketService ticketService;
    private final NotificacionService notificacionService;
    private final BitacoraService bitacoraService;

    public SlaMonitorScheduler(
            TicketRepository ticketRepository,
            TicketService ticketService,
            NotificacionService notificacionService,
            BitacoraService bitacoraService) {
        this.ticketRepository = ticketRepository;
        this.ticketService = ticketService;
        this.notificacionService = notificacionService;
        this.bitacoraService = bitacoraService;
    }

    @Scheduled(fixedDelay = 60000)
    @Transactional
    public void monitorearSlaTicketsActivos() {
        List<Ticket> activos = ticketRepository.findActivosConSla(TicketService.ESTADOS_ACTIVOS);
        if (activos.isEmpty()) {
            return;
        }

        Map<PrioridadTicket, Integer> umbrales = ticketService.obtenerMapaUmbralAlertaSla();
        LocalDateTime ahora = LocalDateTime.now();

        for (Ticket ticket : activos) {
            LocalDateTime inicio = ticket.getFechaCreacion();
            LocalDateTime limite = ticket.getFechaLimiteSla();
            if (inicio == null || limite == null) {
                continue;
            }

            long duracionTotalMs = Duration.between(inicio, limite).toMillis();
            if (duracionTotalMs <= 0) {
                continue;
            }

            // 1. Vencimiento SLA (100%)
            if (!Boolean.TRUE.equals(ticket.getAlertaSla100Enviada()) && !ahora.isBefore(limite)) {
                ticket.setAlertaSla100Enviada(Boolean.TRUE);
                ticket.setAlertaSla75Enviada(Boolean.TRUE);
                ticketRepository.save(ticket);

                String mensaje = "ALERTA SLA 100% VENCIDO: El ticket " + ticket.getCodigoTicket()
                        + " [" + ticket.getPrioridadAprobada().name() + "] superó su tiempo límite de atención ("
                        + ticket.getAsunto() + ").";

                Usuario tecnico = ticket.getTecnicoAsignado();
                if (tecnico != null) {
                    notificacionService.crearNotificacion(tecnico, ticket, "SLA_100", mensaje);
                }

                // Escalar a todos los ADMINISTRADOR_TI activos (evitando duplicar si el técnico ya es Admin TI)
                Long tecnicoId = tecnico != null ? tecnico.getId() : null;
                notificacionService.notificarAdministradores(ticket, "SLA_100", mensaje, tecnicoId);

                bitacoraService.registrar(
                        null,
                        "ALERTA_SLA_100",
                        "TICKET",
                        ticket.getCodigoTicket(),
                        "Alerta automática de vencimiento SLA (100%) emitida para el ticket "
                                + ticket.getCodigoTicket() + " [" + ticket.getPrioridadAprobada().name() + "] (RF-42).",
                        "SYSTEM"
                );
                log.info("Alerta SLA_100 emitida para ticket {}", ticket.getCodigoTicket());
                continue;
            }

            // 2. Alerta Preventiva (por defecto 75% del tiempo límite)
            int umbral = umbrales.getOrDefault(ticket.getPrioridadAprobada(), 75);
            long transcurridoMs = Math.max(0L, Duration.between(inicio, ahora).toMillis());
            double porcentajeTranscurrido = (transcurridoMs * 100.0) / duracionTotalMs;

            if (!Boolean.TRUE.equals(ticket.getAlertaSla75Enviada())
                    && ahora.isBefore(limite)
                    && porcentajeTranscurrido >= umbral) {
                ticket.setAlertaSla75Enviada(Boolean.TRUE);
                ticketRepository.save(ticket);

                String mensaje = "ALERTA PREVENTIVA SLA (" + umbral + "%): El ticket " + ticket.getCodigoTicket()
                        + " [" + ticket.getPrioridadAprobada().name() + "] se aproxima a su vencimiento ("
                        + ticket.getAsunto() + ").";

                Usuario tecnico = ticket.getTecnicoAsignado();
                if (tecnico != null) {
                    notificacionService.crearNotificacion(tecnico, ticket, "SLA_75", mensaje);
                }
                Long tecnicoId = tecnico != null ? tecnico.getId() : null;
                notificacionService.notificarAdministradores(ticket, "SLA_75", mensaje, tecnicoId);

                bitacoraService.registrar(
                        null,
                        "ALERTA_SLA_75",
                        "TICKET",
                        ticket.getCodigoTicket(),
                        "Alerta preventiva SLA (" + umbral + "%) emitida para el ticket "
                                + ticket.getCodigoTicket() + " [" + ticket.getPrioridadAprobada().name() + "] (RF-42).",
                        "SYSTEM"
                );
                log.info("Alerta SLA_75 emitida para ticket {}", ticket.getCodigoTicket());
            }
        }
    }
}
