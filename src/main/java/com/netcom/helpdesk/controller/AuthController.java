package com.netcom.helpdesk.controller;

import com.netcom.helpdesk.entity.Usuario;
import com.netcom.helpdesk.security.UsuarioPrincipal;
import com.netcom.helpdesk.service.BitacoraService;
import com.netcom.helpdesk.service.CambioClaveService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AuthController {

    private final CambioClaveService cambioClaveService;
    private final BitacoraService bitacoraService;
    private final SecurityContextRepository securityContextRepository;

    public AuthController(
            CambioClaveService cambioClaveService,
            BitacoraService bitacoraService,
            SecurityContextRepository securityContextRepository) {
        this.cambioClaveService = cambioClaveService;
        this.bitacoraService = bitacoraService;
        this.securityContextRepository = securityContextRepository;
    }

    @GetMapping("/")
    public String inicio(Authentication authentication) {
        if (!estaAutenticado(authentication)) {
            return "redirect:/login";
        }
        if (cambioClaveService.requiereCambioClave(authentication.getName())) {
            return "redirect:/cambiar-clave";
        }
        UsuarioPrincipal principal = (UsuarioPrincipal) authentication.getPrincipal();
        return "redirect:" + principal.getRutaInicio();
    }

    @GetMapping("/login")
    public String mostrarLogin(Authentication authentication) {
        if (estaAutenticado(authentication)) {
            return "redirect:/";
        }
        return "login";
    }

    @GetMapping("/cambiar-clave")
    public String mostrarCambioClave(Authentication authentication, Model model) {
        boolean esObligatorio = estaAutenticado(authentication)
                && cambioClaveService.requiereCambioClave(authentication.getName());
        model.addAttribute("esObligatorio", esObligatorio);
        return "cambiar-clave";
    }

    @PostMapping("/cambiar-clave")
    public String procesarCambioClave(
            @RequestParam("nuevaClave") String nuevaClave,
            @RequestParam("confirmarClave") String confirmarClave,
            Authentication authentication,
            HttpServletRequest request,
            HttpServletResponse response,
            Model model,
            RedirectAttributes redirectAttributes) {

        try {
            Usuario actualizado = cambioClaveService.cambiarClave(
                    authentication.getName(),
                    nuevaClave,
                    confirmarClave,
                    bitacoraService.obtenerIpCliente(request)
            );

            // Persistimos explícitamente el nuevo SecurityContext en sesión (Spring Security 6/7)
            UsuarioPrincipal nuevoPrincipal = new UsuarioPrincipal(actualizado);
            UsernamePasswordAuthenticationToken nuevaAuth = new UsernamePasswordAuthenticationToken(
                    nuevoPrincipal,
                    null,
                    nuevoPrincipal.getAuthorities()
            );
            SecurityContext nuevoContexto = SecurityContextHolder.createEmptyContext();
            nuevoContexto.setAuthentication(nuevaAuth);
            SecurityContextHolder.setContext(nuevoContexto);
            securityContextRepository.saveContext(nuevoContexto, request, response);

            redirectAttributes.addFlashAttribute(
                    "mensajeExito",
                    "Su contraseña personal ha sido actualizada correctamente."
            );
            return "redirect:" + nuevoPrincipal.getRutaInicio();
        } catch (IllegalArgumentException ex) {
            model.addAttribute("errorClave", ex.getMessage());
            model.addAttribute("esObligatorio", cambioClaveService.requiereCambioClave(authentication.getName()));
            return "cambiar-clave";
        }
    }

    @GetMapping("/acceso-denegado")
    public String accesoDenegado(HttpServletResponse response) {
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        return "error/403";
    }

    private boolean estaAutenticado(Authentication authentication) {
        return authentication != null
                && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken);
    }
}
