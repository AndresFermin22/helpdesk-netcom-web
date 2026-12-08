package com.netcom.helpdesk.dto;

import java.time.LocalDateTime;

public record AgenteSincronizacionResponseDto(
        String codigoActivo,
        String accion,
        int cambiosDetectados,
        LocalDateTime ultimaAuditoria,
        String mensaje
) {
}
