package com.netcom.helpdesk.controller;

import com.netcom.helpdesk.dto.AgenteCatalogosResponseDto;
import com.netcom.helpdesk.dto.AgenteEstadoRequestDto;
import com.netcom.helpdesk.dto.AgenteSincronizacionRequestDto;
import com.netcom.helpdesk.dto.AgenteSincronizacionResponseDto;
import com.netcom.helpdesk.service.BitacoraService;
import com.netcom.helpdesk.service.InventarioService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/agente")
public class AgenteInventarioApiController {

    private final InventarioService inventarioService;
    private final BitacoraService bitacoraService;

    public AgenteInventarioApiController(
            InventarioService inventarioService,
            BitacoraService bitacoraService) {
        this.inventarioService = inventarioService;
        this.bitacoraService = bitacoraService;
    }

    @GetMapping("/catalogos")
    public ResponseEntity<AgenteCatalogosResponseDto> obtenerCatalogos() {
        return ResponseEntity.ok(inventarioService.obtenerCatalogosParaAgente());
    }

    @PostMapping("/sincronizar")
    public ResponseEntity<AgenteSincronizacionResponseDto> sincronizarEquipo(
            @Valid @RequestBody AgenteSincronizacionRequestDto dto,
            Authentication authentication,
            HttpServletRequest request) {
        AgenteSincronizacionResponseDto respuesta = inventarioService.sincronizarDesdeAgente(
                dto,
                authentication.getName(),
                bitacoraService.obtenerIpCliente(request)
        );
        HttpStatus status = "CREADO".equals(respuesta.accion()) ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).body(respuesta);
    }

    @PostMapping("/estado")
    public ResponseEntity<Map<String, Object>> reportarEstado(
            @Valid @RequestBody AgenteEstadoRequestDto dto,
            Authentication authentication,
            HttpServletRequest request) {
        inventarioService.reportarEstadoAgente(
                dto,
                authentication.getName(),
                bitacoraService.obtenerIpCliente(request)
        );
        Map<String, Object> cuerpo = new LinkedHashMap<>();
        cuerpo.put("ok", true);
        cuerpo.put("estado", dto.getEstado().name());
        cuerpo.put("mensaje", "Estado reportado y registrado en la bitácora de auditoría.");
        return ResponseEntity.ok(cuerpo);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> manejarErroresValidacion(MethodArgumentNotValidException ex) {
        StringBuilder sb = new StringBuilder();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            if (sb.length() > 0) {
                sb.append(" ");
            }
            sb.append(error.getField()).append(": ").append(error.getDefaultMessage());
        }
        Map<String, Object> cuerpo = new LinkedHashMap<>();
        cuerpo.put("ok", false);
        cuerpo.put("error", sb.length() > 0 ? sb.toString() : "Datos de solicitud inválidos.");
        return ResponseEntity.badRequest().body(cuerpo);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> manejarErrorNegocio(IllegalArgumentException ex) {
        Map<String, Object> cuerpo = new LinkedHashMap<>();
        cuerpo.put("ok", false);
        cuerpo.put("error", ex.getMessage());
        return ResponseEntity.badRequest().body(cuerpo);
    }
}
