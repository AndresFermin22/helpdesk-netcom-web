package com.netcom.helpdesk.controller;

import com.netcom.helpdesk.dto.PerfilUsuarioDto;
import com.netcom.helpdesk.service.BitacoraService;
import com.netcom.helpdesk.service.FotoPerfilService;
import com.netcom.helpdesk.service.FotoPerfilService.RecursoFotoPerfil;
import com.netcom.helpdesk.service.UsuarioService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Optional;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class PerfilController {

    private final UsuarioService usuarioService;
    private final FotoPerfilService fotoPerfilService;
    private final BitacoraService bitacoraService;

    public PerfilController(
            UsuarioService usuarioService,
            FotoPerfilService fotoPerfilService,
            BitacoraService bitacoraService) {
        this.usuarioService = usuarioService;
        this.fotoPerfilService = fotoPerfilService;
        this.bitacoraService = bitacoraService;
    }

    @GetMapping("/perfil")
    public String verPerfilInstitucional(Authentication authentication, Model model) {
        PerfilUsuarioDto perfil = usuarioService.obtenerPerfilActual(authentication.getName());
        model.addAttribute("perfil", perfil);
        return "perfil";
    }

    @PostMapping("/perfil/foto")
    public String actualizarFotoPerfil(
            @RequestParam("archivoFoto") MultipartFile archivoFoto,
            Authentication authentication,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes) {
        try {
            fotoPerfilService.actualizarFotoPerfil(
                    authentication.getName(),
                    archivoFoto,
                    bitacoraService.obtenerIpCliente(request)
            );
            redirectAttributes.addFlashAttribute("mensajeExito", "Su foto de perfil ha sido actualizada correctamente.");
        } catch (IllegalArgumentException | IllegalStateException ex) {
            redirectAttributes.addFlashAttribute("errorFoto", ex.getMessage());
        }
        return "redirect:/perfil";
    }

    @PostMapping("/perfil/foto/eliminar")
    public String eliminarFotoPerfil(
            Authentication authentication,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes) {
        boolean eliminada = fotoPerfilService.eliminarFotoPerfil(
                authentication.getName(),
                bitacoraService.obtenerIpCliente(request)
        );
        if (eliminada) {
            redirectAttributes.addFlashAttribute("mensajeExito", "Se eliminó su foto de perfil y se restauró el avatar institucional.");
        }
        return "redirect:/perfil";
    }

    @GetMapping("/perfil/foto/actual")
    public ResponseEntity<Resource> obtenerFotoPerfilActual(Authentication authentication) {
        Optional<RecursoFotoPerfil> opt = fotoPerfilService.cargarFotoActual(authentication.getName());
        if (opt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        RecursoFotoPerfil foto = opt.get();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(foto.contentType()))
                .cacheControl(CacheControl.noCache().mustRevalidate())
                .header("X-Content-Type-Options", "nosniff")
                .body(foto.recurso());
    }
}
