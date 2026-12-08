package com.netcom.helpdesk.controller;

import com.netcom.helpdesk.dto.PaginaResultado;
import com.netcom.helpdesk.entity.EstadoSincronizacion;
import com.netcom.helpdesk.service.BitacoraService;
import com.netcom.helpdesk.service.InventarioService;
import com.netcom.helpdesk.service.InventarioService.DetalleEquipoResultado;
import com.netcom.helpdesk.service.InventarioService.DirectorioInventarioResultado;
import com.netcom.helpdesk.service.InventarioService.EquipoListadoDto;
import com.netcom.helpdesk.service.UsuarioService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/ti/inventario")
public class InventarioTiController {

    private final InventarioService inventarioService;
    private final UsuarioService usuarioService;
    private final BitacoraService bitacoraService;

    public InventarioTiController(
            InventarioService inventarioService,
            UsuarioService usuarioService,
            BitacoraService bitacoraService) {
        this.inventarioService = inventarioService;
        this.usuarioService = usuarioService;
        this.bitacoraService = bitacoraService;
    }

    @GetMapping
    public String listarInventario(
            @RequestParam(value = "q", required = false) String q,
            @RequestParam(value = "sedeId", required = false) Long sedeId,
            @RequestParam(value = "areaId", required = false) Long areaId,
            @RequestParam(value = "estado", required = false) EstadoSincronizacion estado,
            @RequestParam(value = "page", required = false, defaultValue = "1") Integer page,
            @RequestParam(value = "size", required = false, defaultValue = "25") Integer size,
            Model model) {

        DirectorioInventarioResultado directorio = inventarioService.listarDirectorio(q, sedeId, areaId, estado);
        PaginaResultado<EquipoListadoDto> pagina = PaginaResultado.paginar(directorio.equipos(), page, size);

        model.addAttribute("directorio", directorio);
        model.addAttribute("pagina", pagina);
        model.addAttribute("equiposPagina", pagina.contenido());
        model.addAttribute("sedes", usuarioService.listarSedesActivas());
        model.addAttribute("areas", inventarioService.listarAreasFiltroActivas());
        model.addAttribute("estados", EstadoSincronizacion.values());
        model.addAttribute("filtroQ", q == null ? "" : q);
        model.addAttribute("filtroSedeId", sedeId);
        model.addAttribute("filtroAreaId", areaId);
        model.addAttribute("filtroEstado", estado);
        model.addAttribute("filtroSize", pagina.tamanoPagina());
        return "ti/inventario/lista";
    }

    @GetMapping("/{id}")
    public String verDetalleEquipo(
            @PathVariable("id") Long id,
            Model model,
            RedirectAttributes redirectAttributes) {
        try {
            DetalleEquipoResultado detalle = inventarioService.obtenerDetalleEquipo(id);
            model.addAttribute("detalle", detalle);
            model.addAttribute("equipo", detalle.equipo());
            model.addAttribute("sedes", usuarioService.listarSedesActivas());
            model.addAttribute("areas", inventarioService.listarAreasFiltroActivas());
            model.addAttribute("estados", EstadoSincronizacion.values());
            return "ti/inventario/detalle";
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorOperacion", ex.getMessage());
            return "redirect:/ti/inventario";
        }
    }

    @PostMapping("/{id}/ubicacion")
    public String actualizarUbicacion(
            @PathVariable("id") Long id,
            @RequestParam("sedeId") Long sedeId,
            @RequestParam(value = "areaId", required = false) Long areaId,
            @RequestParam(value = "estadoSincronizacion", required = false) EstadoSincronizacion estadoSincronizacion,
            Authentication authentication,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes) {
        try {
            inventarioService.actualizarUbicacionYEstado(
                    id,
                    sedeId,
                    areaId,
                    estadoSincronizacion,
                    authentication.getName(),
                    bitacoraService.obtenerIpCliente(request)
            );
            redirectAttributes.addFlashAttribute(
                    "mensajeExito",
                    "Ubicación y estado del equipo actualizados y auditados correctamente."
            );
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorOperacion", ex.getMessage());
        }
        return "redirect:/ti/inventario/" + id;
    }

    @PostMapping("/{id}/codigo-activo")
    public String actualizarCodigoActivo(
            @PathVariable("id") Long id,
            @RequestParam("nuevoCodigoActivo") String nuevoCodigoActivo,
            @RequestParam("justificacion") String justificacion,
            Authentication authentication,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes) {
        try {
            inventarioService.actualizarCodigoActivo(
                    id,
                    nuevoCodigoActivo,
                    justificacion,
                    authentication.getName(),
                    bitacoraService.obtenerIpCliente(request)
            );
            redirectAttributes.addFlashAttribute(
                    "mensajeExito",
                    "Código de activo institucional actualizado y registrado en la bitácora de auditoría."
            );
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorOperacion", ex.getMessage());
        }
        return "redirect:/ti/inventario/" + id;
    }
}
