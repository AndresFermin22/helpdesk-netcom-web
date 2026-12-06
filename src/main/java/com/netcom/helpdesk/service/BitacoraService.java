package com.netcom.helpdesk.service;

import com.netcom.helpdesk.entity.BitacoraAuditoria;
import com.netcom.helpdesk.entity.Usuario;
import com.netcom.helpdesk.repository.BitacoraAuditoriaRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BitacoraService {

    private final BitacoraAuditoriaRepository bitacoraAuditoriaRepository;

    public BitacoraService(BitacoraAuditoriaRepository bitacoraAuditoriaRepository) {
        this.bitacoraAuditoriaRepository = bitacoraAuditoriaRepository;
    }

    /**
     * Inserta un registro inmodificable en la bitácora de auditoría (RNF-38).
     */
    @Transactional
    public void registrar(
            Usuario usuario,
            String accion,
            String entidad,
            String entidadId,
            String detalle,
            String ipOrigen) {
        String ipNormalizada = normalizarIp(ipOrigen);
        BitacoraAuditoria registro = new BitacoraAuditoria(
                usuario,
                accion,
                entidad,
                entidadId,
                detalle,
                ipNormalizada
        );
        bitacoraAuditoriaRepository.save(registro);
    }

    public String obtenerIpCliente(HttpServletRequest request) {
        if (request == null) {
            return null;
        }
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            String primeraIp = forwarded.split(",")[0].trim();
            return normalizarIp(primeraIp);
        }
        return normalizarIp(request.getRemoteAddr());
    }

    private String normalizarIp(String ip) {
        if (ip == null || ip.isBlank()) {
            return null;
        }
        String limpia = ip.trim();
        return limpia.length() > 45 ? limpia.substring(0, 45) : limpia;
    }
}
