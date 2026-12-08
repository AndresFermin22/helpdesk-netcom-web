package com.netcom.helpdesk.controller;

import com.netcom.helpdesk.dto.PaginaResultado;
import com.netcom.helpdesk.dto.UsuarioFormDto;
import com.netcom.helpdesk.entity.EstadoUsuario;
import com.netcom.helpdesk.entity.RolUsuario;
import com.netcom.helpdesk.entity.Usuario;
import com.netcom.helpdesk.service.BitacoraService;
import com.netcom.helpdesk.service.UsuarioService;
import com.netcom.helpdesk.service.UsuarioService.ResumenBajaUsuario;
import com.netcom.helpdesk.service.UsuarioService.ValidacionUsuarioException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/usuarios")
public class AdminUsuarioController {

    private final UsuarioService usuarioService;
    private final BitacoraService bitacoraService;

    public AdminUsuarioController(
            UsuarioService usuarioService,
            BitacoraService bitacoraService) {
        this.usuarioService = usuarioService;
        this.bitacoraService = bitacoraService;
    }

    @GetMapping
    public String listarUsuarios(
            @RequestParam(value = "q", required = false) String q,
            @RequestParam(value = "sedeId", required = false) Long sedeId,
            @RequestParam(value = "rol", required = false) RolUsuario rol,
            @RequestParam(value = "estado", required = false) EstadoUsuario estado,
            @RequestParam(value = "page", required = false, defaultValue = "1") Integer page,
            @RequestParam(value = "size", required = false, defaultValue = "25") Integer size,
            Model model) {

        List<Usuario> usuarios = usuarioService.buscarUsuarios(q, sedeId, rol, estado);
        PaginaResultado<Usuario> pagina = PaginaResultado.paginar(usuarios, page, size);

        model.addAttribute("pagina", pagina);
        model.addAttribute("usuarios", pagina.contenido());
        model.addAttribute("sedes", usuarioService.listarSedesActivas());
        model.addAttribute("roles", RolUsuario.values());
        model.addAttribute("estados", EstadoUsuario.values());
        model.addAttribute("filtroQ", q == null ? "" : q);
        model.addAttribute("filtroSedeId", sedeId);
        model.addAttribute("filtroRol", rol);
        model.addAttribute("filtroEstado", estado);
        model.addAttribute("filtroSize", pagina.tamanoPagina());
        model.addAttribute("totalPendientesRecuperacion", usuarioService.contarRecuperacionesPendientes());
        return "admin/usuarios/lista";
    }

    @GetMapping("/nuevo")
    public String mostrarFormularioNuevo(Model model) {
        model.addAttribute("usuarioForm", new UsuarioFormDto());
        model.addAttribute("modoEdicion", false);
        cargarCatalogosFormulario(model);
        return "admin/usuarios/formulario";
    }

    @PostMapping("/nuevo")
    public String crearUsuario(
            @Valid @ModelAttribute("usuarioForm") UsuarioFormDto usuarioForm,
            BindingResult bindingResult,
            Authentication authentication,
            HttpServletRequest request,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            model.addAttribute("modoEdicion", false);
            cargarCatalogosFormulario(model);
            return "admin/usuarios/formulario";
        }

        try {
            Usuario creado = usuarioService.crearUsuario(
                    usuarioForm,
                    authentication.getName(),
                    bitacoraService.obtenerIpCliente(request)
            );
            redirectAttributes.addFlashAttribute(
                    "mensajeExito",
                    "Colaborador '" + creado.getNombresApellidos() + "' (" + creado.getUsuarioRed()
                            + ") registrado en estado Activo. Deberá definir su contraseña personal en el primer ingreso."
            );
            return "redirect:/admin/usuarios";
        } catch (ValidacionUsuarioException ex) {
            aplicarErroresCampos(bindingResult, ex.getErroresCampos());
            model.addAttribute("modoEdicion", false);
            cargarCatalogosFormulario(model);
            return "admin/usuarios/formulario";
        }
    }

    @GetMapping("/{id}/editar")
    public String mostrarFormularioEditar(
            @PathVariable("id") Long id,
            Model model,
            RedirectAttributes redirectAttributes) {
        try {
            Usuario usuario = usuarioService.obtenerPorId(id);
            model.addAttribute("usuarioForm", UsuarioFormDto.desdeEntidad(usuario));
            model.addAttribute("modoEdicion", true);
            model.addAttribute("usuarioId", id);
            model.addAttribute("usuarioEditandoNombre", usuario.getNombresApellidos());
            cargarCatalogosFormulario(model);
            return "admin/usuarios/formulario";
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorOperacion", ex.getMessage());
            return "redirect:/admin/usuarios";
        }
    }

    @PostMapping("/{id}/editar")
    public String actualizarUsuario(
            @PathVariable("id") Long id,
            @Valid @ModelAttribute("usuarioForm") UsuarioFormDto usuarioForm,
            BindingResult bindingResult,
            Authentication authentication,
            HttpServletRequest request,
            Model model,
            RedirectAttributes redirectAttributes) {

        usuarioForm.setId(id);
        if (bindingResult.hasErrors()) {
            model.addAttribute("modoEdicion", true);
            model.addAttribute("usuarioId", id);
            model.addAttribute("usuarioEditandoNombre", usuarioForm.getNombresApellidos());
            cargarCatalogosFormulario(model);
            return "admin/usuarios/formulario";
        }

        try {
            Usuario actualizado = usuarioService.actualizarUsuario(
                    id,
                    usuarioForm,
                    authentication.getName(),
                    bitacoraService.obtenerIpCliente(request)
            );
            redirectAttributes.addFlashAttribute(
                    "mensajeExito",
                    "Datos del colaborador '" + actualizado.getNombresApellidos() + "' actualizados correctamente."
            );
            return "redirect:/admin/usuarios";
        } catch (ValidacionUsuarioException ex) {
            aplicarErroresCampos(bindingResult, ex.getErroresCampos());
            model.addAttribute("modoEdicion", true);
            model.addAttribute("usuarioId", id);
            model.addAttribute("usuarioEditandoNombre", usuarioForm.getNombresApellidos());
            cargarCatalogosFormulario(model);
            return "admin/usuarios/formulario";
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorOperacion", ex.getMessage());
            return "redirect:/admin/usuarios";
        }
    }

    @GetMapping("/{id}/baja")
    public String mostrarConfirmacionBaja(
            @PathVariable("id") Long id,
            Authentication authentication,
            Model model,
            RedirectAttributes redirectAttributes) {
        try {
            ResumenBajaUsuario resumen = usuarioService.obtenerResumenBaja(id);
            model.addAttribute("resumenBaja", resumen);
            model.addAttribute(
                    "esMismaCuenta",
                    resumen.usuario().getUsuarioRed().equalsIgnoreCase(authentication.getName())
            );
            return "admin/usuarios/baja";
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorOperacion", ex.getMessage());
            return "redirect:/admin/usuarios";
        }
    }

    @PostMapping("/{id}/baja")
    public String confirmarBaja(
            @PathVariable("id") Long id,
            @RequestParam(value = "tecnicoDestinoId", required = false) Long tecnicoDestinoId,
            Authentication authentication,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes) {
        try {
            int reasignados = usuarioService.darDeBajaUsuario(
                    id,
                    tecnicoDestinoId,
                    authentication.getName(),
                    bitacoraService.obtenerIpCliente(request)
            );
            String mensaje = "Usuario inhabilitado correctamente (estado INACTIVO). Su historial de tickets se conserva intacto.";
            if (reasignados > 0) {
                mensaje += " Se reasignaron " + reasignados + " ticket(s) activo(s) al técnico seleccionado.";
            }
            redirectAttributes.addFlashAttribute("mensajeExito", mensaje);
            return "redirect:/admin/usuarios";
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorBaja", ex.getMessage());
            return "redirect:/admin/usuarios/" + id + "/baja";
        }
    }

    @PostMapping("/{id}/reactivar")
    public String reactivarUsuario(
            @PathVariable("id") Long id,
            Authentication authentication,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes) {
        try {
            Usuario reactivado = usuarioService.reactivarUsuario(
                    id,
                    authentication.getName(),
                    bitacoraService.obtenerIpCliente(request)
            );
            redirectAttributes.addFlashAttribute(
                    "mensajeExito",
                    "La cuenta de '" + reactivado.getNombresApellidos()
                            + "' (" + reactivado.getUsuarioRed() + ") fue reactivada a estado ACTIVO."
            );
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorOperacion", ex.getMessage());
        }
        return "redirect:/admin/usuarios";
    }

    private void cargarCatalogosFormulario(Model model) {
        model.addAttribute("sedes", usuarioService.listarSedesActivas());
        model.addAttribute("areas", usuarioService.listarAreasActivas());
        model.addAttribute("roles", RolUsuario.values());
    }

    private void aplicarErroresCampos(BindingResult bindingResult, Map<String, String> erroresCampos) {
        for (Map.Entry<String, String> entry : erroresCampos.entrySet()) {
            bindingResult.rejectValue(entry.getKey(), "error." + entry.getKey(), entry.getValue());
        }
    }
}
