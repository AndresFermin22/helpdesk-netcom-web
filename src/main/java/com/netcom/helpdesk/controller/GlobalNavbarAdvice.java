package com.netcom.helpdesk.controller;

import com.netcom.helpdesk.entity.RolUsuario;
import com.netcom.helpdesk.security.UsuarioPrincipal;
import com.netcom.helpdesk.service.FotoPerfilService;
import com.netcom.helpdesk.service.NotificacionService;
import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@ControllerAdvice
public class GlobalNavbarAdvice {

    private final NotificacionService notificacionService;
    private final FotoPerfilService fotoPerfilService;

    public GlobalNavbarAdvice(
            NotificacionService notificacionService,
            FotoPerfilService fotoPerfilService) {
        this.notificacionService = notificacionService;
        this.fotoPerfilService = fotoPerfilService;
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public String manejarArchivoDemasiadoGrande(
            HttpServletRequest request,
            RedirectAttributes redirectAttributes) {

        String referer = request.getHeader("Referer");
        if (referer != null && !referer.isBlank()) {
            try {
                String path = URI.create(referer).getPath();
                if ("/perfil".equals(path)) {
                    redirectAttributes.addFlashAttribute(
                            "errorFoto",
                            "La foto de perfil supera el límite máximo permitido de 2,00 MB."
                    );
                    return "redirect:/perfil";
                }
                if (path != null && path.matches("^/tickets/\\d+$")) {
                    redirectAttributes.addFlashAttribute(
                            "errorArchivo",
                            "El archivo adjunto supera el límite máximo permitido de 5,00 MB."
                    );
                    return "redirect:" + path;
                }
            } catch (IllegalArgumentException ignored) {
                // Usa redirección segura por defecto
            }
        }
        redirectAttributes.addFlashAttribute(
                "errorArchivo",
                "El archivo adjunto supera el límite máximo permitido de 5,00 MB."
        );
        return "redirect:/mis-tickets/nuevo";
    }

    @ModelAttribute
    public void poblarDatosNavbar(Authentication authentication, Model model) {
        if (authentication != null
                && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken)
                && authentication.getPrincipal() instanceof UsuarioPrincipal principal) {
            model.addAttribute("navAutenticado", true);
            model.addAttribute("navNombreUsuario", principal.getNombresApellidos());
            model.addAttribute("navUsuarioRed", principal.getUsuarioRed());
            model.addAttribute("navRolEtiqueta", principal.getRolEtiqueta());
            model.addAttribute("navRolCodigo", principal.getRol().name());
            model.addAttribute("navRutaInicio", principal.getRutaInicio());
            model.addAttribute("navIniciales", FotoPerfilService.calcularIniciales(principal.getNombresApellidos()));
            model.addAttribute("navTieneFotoPerfil", fotoPerfilService.tieneFotoPerfil(principal.getUsuarioRed()));
            boolean esPersonalTi = principal.getRol() == RolUsuario.ADMINISTRADOR_TI
                    || principal.getRol() == RolUsuario.INGENIERO_SOPORTE;
            model.addAttribute("navEsAdminTi", principal.getRol() == RolUsuario.ADMINISTRADOR_TI);
            model.addAttribute("navEsIngeniero", principal.getRol() == RolUsuario.INGENIERO_SOPORTE);
            model.addAttribute("navEsPersonalTi", esPersonalTi);
            model.addAttribute("navEsSolicitante", principal.getRol() == RolUsuario.USUARIO_ESTANDAR);
            model.addAttribute("notificacionesNoLeidas", notificacionService.contarNoLeidas(principal.getId()));
        } else {
            model.addAttribute("navAutenticado", false);
            model.addAttribute("navTieneFotoPerfil", false);
            model.addAttribute("navIniciales", "U");
            model.addAttribute("notificacionesNoLeidas", 0L);
        }
    }
}
