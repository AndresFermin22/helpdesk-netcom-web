package com.netcom.helpdesk.controller;

import com.netcom.helpdesk.entity.EvidenciaTicket;
import com.netcom.helpdesk.service.EvidenciaService;
import com.netcom.helpdesk.service.EvidenciaService.DescargaEvidencia;
import java.nio.charset.StandardCharsets;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

@Controller
public class EvidenciaController {

    private final EvidenciaService evidenciaService;

    public EvidenciaController(EvidenciaService evidenciaService) {
        this.evidenciaService = evidenciaService;
    }

    @GetMapping("/evidencias/{id}/descargar")
    public ResponseEntity<Resource> descargarEvidencia(
            @PathVariable("id") Long id,
            Authentication authentication) {
        try {
            DescargaEvidencia descarga = evidenciaService.cargarParaDescarga(id, authentication.getName());
            EvidenciaTicket evidencia = descarga.evidencia();

            ContentDisposition disposition = ContentDisposition.attachment()
                    .filename(evidencia.getNombreOriginal(), StandardCharsets.UTF_8)
                    .build();

            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(evidencia.getTipoMime()))
                    .contentLength(evidencia.getPesoBytes())
                    .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                    .header("X-Content-Type-Options", "nosniff")
                    .body(descarga.recurso());
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, ex.getMessage());
        }
    }
}
