package com.netcom.helpdesk.controller;

import com.netcom.helpdesk.dto.PerfilUsuarioDto;
import com.netcom.helpdesk.service.UsuarioService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class PerfilController {

    private final UsuarioService usuarioService;

    public PerfilController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @GetMapping("/perfil")
    public String verPerfilInstitucional(Authentication authentication, Model model) {
        PerfilUsuarioDto perfil = usuarioService.obtenerPerfilActual(authentication.getName());
        model.addAttribute("perfil", perfil);
        return "perfil";
    }
}
