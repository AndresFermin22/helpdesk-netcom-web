package com.netcom.helpdesk.scheduler;

import com.netcom.helpdesk.service.InventarioService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Supervisión diaria de equipos sin comunicación con el servidor central (RF-47).
 */
@Component
public class InventarioMonitorScheduler {

    private static final Logger log = LoggerFactory.getLogger(InventarioMonitorScheduler.class);

    private final InventarioService inventarioService;

    public InventarioMonitorScheduler(InventarioService inventarioService) {
        this.inventarioService = inventarioService;
    }

    @Scheduled(cron = "0 0 2 * * *")
    public void detectarEquiposSinComunicacion() {
        int marcados = inventarioService.marcarEquiposSinComunicacion(
                InventarioService.DIAS_SIN_COMUNICACION_DEFECTO
        );
        if (marcados > 0) {
            log.info("Monitor de inventario marcó {} equipo(s) como SIN_COMUNICACION.", marcados);
        }
    }
}
