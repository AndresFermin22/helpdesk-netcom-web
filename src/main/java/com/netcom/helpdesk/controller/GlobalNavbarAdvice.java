package com.netcom.helpdesk.controller;

import com.netcom.helpdesk.entity.RolUsuario;
import com.netcom.helpdesk.security.UsuarioPrincipal;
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

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public String manejarArchivoDemasiadoGrande(RedirectAttributes redirectAttributes) {
        redirectAttributes.addFlashAttribute(
                "errorArchivo",
                "El archivo adjunto supera el límite máximo permitido de 5,00 MB (RF-21)."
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
            boolean esPersonalTi = principal.getRol() == RolUsuario.ADMINISTRADOR_TI
                    || principal.getRol() == RolUsuario.INGENIERO_SOPORTE;
            model.addAttribute("navEsAdminTi", principal.getRol() == RolUsuario.ADMINISTRADOR_TI);
            model.addAttribute("navEsIngeniero", principal.getRol() == RolUsuario.INGENIERO_SOPORTE);
            model.addAttribute("navEsPersonalTi", esPersonalTi);
            model.addAttribute("navEsSolicitante", principal.getRol() == RolUsuario.USUARIO_ESTANDAR);
        } else {
            model.addAttribute("navAutenticado", false);
        }
    }
}
