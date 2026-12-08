package com.netcom.helpdesk.controller;

import com.netcom.helpdesk.entity.EstadoSolicitudRecuperacion;
import com.netcom.helpdesk.entity.SolicitudRecuperacion;
import com.netcom.helpdesk.service.BitacoraService;
import com.netcom.helpdesk.service.RecuperacionAccesoService;
import com.netcom.helpdesk.service.RecuperacionAccesoService.ResultadoAprobacion;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class RecuperacionAccesoController {

    private final RecuperacionAccesoService recuperacionAccesoService;
    private final BitacoraService bitacoraService;

    public RecuperacionAccesoController(
            RecuperacionAccesoService recuperacionAccesoService,
            BitacoraService bitacoraService) {
        this.recuperacionAccesoService = recuperacionAccesoService;
        this.bitacoraService = bitacoraService;
    }

    @GetMapping("/recuperar-acceso")
    public String mostrarFormularioRecuperacion(Model model) {
        model.addAttribute("areas", recuperacionAccesoService.listarAreasActivas());
        return "recuperar-acceso";
    }

    @PostMapping("/recuperar-acceso")
    public String procesarSolicitudRecuperacion(
            @RequestParam("usuarioRed") String usuarioRed,
            @RequestParam("cedula") String cedula,
            @RequestParam("areaReportada") String areaReportada,
            HttpServletRequest request,
            Model model) {
        try {
            recuperacionAccesoService.registrarSolicitud(
                    usuarioRed,
                    cedula,
                    areaReportada,
                    bitacoraService.obtenerIpCliente(request)
            );
            // RF-09: Confirmación neutra sin revelar si la cuenta existe o coincidió
            return "solicitud-enviada";
        } catch (IllegalArgumentException ex) {
            model.addAttribute("errorSolicitud", ex.getMessage());
            model.addAttribute("usuarioRed", usuarioRed);
            model.addAttribute("cedula", cedula);
            model.addAttribute("areaReportada", areaReportada);
            model.addAttribute("areas", recuperacionAccesoService.listarAreasActivas());
            return "recuperar-acceso";
        }
    }

    @GetMapping("/admin/recuperaciones")
    public String listarSolicitudesRecuperacion(Model model) {
        List<SolicitudRecuperacion> solicitudes = recuperacionAccesoService.listarTodasSolicitudes();
        long pendientes = solicitudes.stream()
                .filter(s -> s.getEstado() == EstadoSolicitudRecuperacion.PENDIENTE)
                .count();
        model.addAttribute("solicitudes", solicitudes);
        model.addAttribute("totalPendientes", pendientes);
        return "admin/recuperaciones";
    }

    @PostMapping("/admin/recuperaciones/{id}/aprobar")
    public String aprobarSolicitud(
            @PathVariable("id") Long id,
            Authentication authentication,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes) {
        try {
            ResultadoAprobacion resultado = recuperacionAccesoService.aprobarSolicitud(
                    id,
                    authentication.getName(),
                    bitacoraService.obtenerIpCliente(request)
            );
            redirectAttributes.addFlashAttribute("aprobacionExitosa", resultado);
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorOperacion", ex.getMessage());
        }
        return "redirect:/admin/recuperaciones";
    }

    @PostMapping("/admin/recuperaciones/{id}/rechazar")
    public String rechazarSolicitud(
            @PathVariable("id") Long id,
            Authentication authentication,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes) {
        try {
            String codigo = recuperacionAccesoService.rechazarSolicitud(
                    id,
                    authentication.getName(),
                    bitacoraService.obtenerIpCliente(request)
            );
            redirectAttributes.addFlashAttribute(
                    "mensajeOperacion",
                    "La solicitud " + codigo + " fue rechazada y registrada en la bitácora de auditoría."
            );
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorOperacion", ex.getMessage());
        }
        return "redirect:/admin/recuperaciones";
    }

    @GetMapping("/restablecer-clave")
    public String mostrarRestablecerClave() {
        return "restablecer-clave";
    }

    @PostMapping("/restablecer-clave")
    public String procesarRestablecerClave(
            @RequestParam("usuarioRed") String usuarioRed,
            @RequestParam("codigoTemporal") String codigoTemporal,
            @RequestParam("nuevaClave") String nuevaClave,
            @RequestParam("confirmarClave") String confirmarClave,
            HttpServletRequest request,
            Model model) {
        try {
            recuperacionAccesoService.restablecerClaveConCodigo(
                    usuarioRed,
                    codigoTemporal,
                    nuevaClave,
                    confirmarClave,
                    bitacoraService.obtenerIpCliente(request)
            );
            return "redirect:/login?reset";
        } catch (IllegalArgumentException ex) {
            model.addAttribute("errorRestablecer", ex.getMessage());
            model.addAttribute("usuarioRed", usuarioRed);
            return "restablecer-clave";
        }
    }
}
