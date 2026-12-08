package com.netcom.helpdesk.controller;

import com.netcom.helpdesk.entity.Notificacion;
import com.netcom.helpdesk.security.UsuarioPrincipal;
import com.netcom.helpdesk.service.NotificacionService;
import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/notificaciones")
public class NotificacionController {

    private final NotificacionService notificacionService;

    public NotificacionController(NotificacionService notificacionService) {
        this.notificacionService = notificacionService;
    }

    @GetMapping
    public String verNotificaciones(Authentication authentication, Model model) {
        UsuarioPrincipal principal = (UsuarioPrincipal) authentication.getPrincipal();
        List<Notificacion> notificaciones = notificacionService.listarPorUsuario(principal.getId());
        long noLeidas = notificacionService.contarNoLeidas(principal.getId());

        model.addAttribute("notificaciones", notificaciones);
        model.addAttribute("totalNoLeidas", noLeidas);
        return "notificaciones/lista";
    }

    @PostMapping("/{id}/leer")
    public String marcarLeida(
            @PathVariable("id") Long id,
            Authentication authentication) {
        UsuarioPrincipal principal = (UsuarioPrincipal) authentication.getPrincipal();
        notificacionService.marcarLeida(id, principal.getId());
        return "redirect:/notificaciones";
    }

    @PostMapping("/leer-todas")
    public String marcarTodasLeidas(
            Authentication authentication,
            RedirectAttributes redirectAttributes) {
        UsuarioPrincipal principal = (UsuarioPrincipal) authentication.getPrincipal();
        int actualizadas = notificacionService.marcarTodasLeidas(principal.getId());
        redirectAttributes.addFlashAttribute(
                "mensajeExito",
                actualizadas > 0
                        ? "Se marcaron " + actualizadas + " notificación(es) como leídas."
                        : "No tenía notificaciones pendientes por leer."
        );
        return "redirect:/notificaciones";
    }
}
