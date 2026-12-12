package com.netcom.helpdesk.controller;

import com.netcom.helpdesk.entity.EstadoTicket;
import com.netcom.helpdesk.entity.PrioridadTicket;
import com.netcom.helpdesk.entity.Ticket;
import com.netcom.helpdesk.service.BitacoraService;
import com.netcom.helpdesk.service.InventarioService;
import com.netcom.helpdesk.service.TicketService;
import com.netcom.helpdesk.service.TicketService.ExpedienteTicketResultado;
import com.netcom.helpdesk.service.ValidadorArchivosService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/tickets")
public class TicketDetalleController {

    private final TicketService ticketService;
    private final InventarioService inventarioService;
    private final ValidadorArchivosService validadorArchivosService;
    private final BitacoraService bitacoraService;

    public TicketDetalleController(
            TicketService ticketService,
            InventarioService inventarioService,
            ValidadorArchivosService validadorArchivosService,
            BitacoraService bitacoraService) {
        this.ticketService = ticketService;
        this.inventarioService = inventarioService;
        this.validadorArchivosService = validadorArchivosService;
        this.bitacoraService = bitacoraService;
    }

    @GetMapping("/{id}")
    public String verDetalleTicket(
            @PathVariable("id") Long id,
            Authentication authentication,
            Model model,
            RedirectAttributes redirectAttributes) {
        try {
            ExpedienteTicketResultado expediente = ticketService.obtenerExpedienteCompleto(
                    id,
                    authentication.getName()
            );
            model.addAttribute("expediente", expediente);
            model.addAttribute("ticket", expediente.ticket());
            model.addAttribute("prioridades", PrioridadTicket.values());
            model.addAttribute("categorias", TicketService.CATEGORIAS_CON_DESCRIPCION);
            model.addAttribute("formateadorTamano", validadorArchivosService);
            if (expediente.esPersonalTi()) {
                model.addAttribute("equiposDisponibles", inventarioService.listarTodosParaSelector());
            }
            return "tickets/detalle";
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorOperacion", ex.getMessage());
            return "redirect:/";
        }
    }

    @GetMapping("/{id}/resuelto")
    public String verConfirmacionResuelto(
            @PathVariable("id") Long id,
            Authentication authentication,
            Model model,
            RedirectAttributes redirectAttributes) {
        try {
            Ticket ticket = ticketService.obtenerTicketAutorizado(id, authentication.getName());
            model.addAttribute("ticket", ticket);
            return "tickets/resuelto";
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorOperacion", ex.getMessage());
            return "redirect:/";
        }
    }

    @PostMapping("/{id}/asignar")
    public String asignarTicket(
            @PathVariable("id") Long id,
            @RequestParam(value = "tecnicoId", required = false) Long tecnicoId,
            Authentication authentication,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes) {
        try {
            ticketService.asignarTicket(
                    id,
                    tecnicoId,
                    authentication.getName(),
                    bitacoraService.obtenerIpCliente(request)
            );
            redirectAttributes.addFlashAttribute("mensajeExito", "Asignación de técnico actualizada correctamente.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorOperacion", ex.getMessage());
        }
        return "redirect:/tickets/" + id;
    }

    @PostMapping("/{id}/prioridad")
    public String cambiarPrioridad(
            @PathVariable("id") Long id,
            @RequestParam("nuevaPrioridad") PrioridadTicket nuevaPrioridad,
            @RequestParam("motivoCambio") String motivoCambio,
            Authentication authentication,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes) {
        try {
            ticketService.cambiarPrioridad(
                    id,
                    nuevaPrioridad,
                    motivoCambio,
                    authentication.getName(),
                    bitacoraService.obtenerIpCliente(request)
            );
            redirectAttributes.addFlashAttribute(
                    "mensajeExito",
                    "Prioridad aprobada actualizada a " + nuevaPrioridad.name() + " y SLA recalculado."
            );
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorOperacion", ex.getMessage());
        }
        return "redirect:/tickets/" + id;
    }

    @PostMapping("/{id}/categoria")
    public String cambiarCategoria(
            @PathVariable("id") Long id,
            @RequestParam("nuevaCategoria") String nuevaCategoria,
            @RequestParam("motivoCambio") String motivoCambio,
            Authentication authentication,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes) {
        try {
            ticketService.cambiarCategoria(
                    id,
                    nuevaCategoria,
                    motivoCambio,
                    authentication.getName(),
                    bitacoraService.obtenerIpCliente(request)
            );
            redirectAttributes.addFlashAttribute(
                    "mensajeExito",
                    "Categoría técnica actualizada a '" + nuevaCategoria + "' y registrada en la bitácora."
            );
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorOperacion", ex.getMessage());
        }
        return "redirect:/tickets/" + id;
    }

    @PostMapping("/{id}/estado")
    public String cambiarEstado(
            @PathVariable("id") Long id,
            @RequestParam("nuevoEstado") EstadoTicket nuevoEstado,
            Authentication authentication,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes) {
        try {
            ticketService.cambiarEstado(
                    id,
                    nuevoEstado,
                    authentication.getName(),
                    bitacoraService.obtenerIpCliente(request)
            );
            redirectAttributes.addFlashAttribute(
                    "mensajeExito",
                    "Estado del ticket actualizado a " + nuevoEstado.name().replace("_", " ") + "."
            );
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorOperacion", ex.getMessage());
        }
        return "redirect:/tickets/" + id;
    }

    @PostMapping("/{id}/resolver")
    public String resolverTicket(
            @PathVariable("id") Long id,
            @RequestParam("solucionAplicada") String solucionAplicada,
            Authentication authentication,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes) {
        try {
            ticketService.resolverTicket(
                    id,
                    solucionAplicada,
                    authentication.getName(),
                    bitacoraService.obtenerIpCliente(request)
            );
            return "redirect:/tickets/" + id + "/resuelto";
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorOperacion", ex.getMessage());
            return "redirect:/tickets/" + id;
        }
    }

    @PostMapping("/{id}/anular")
    public String anularTicket(
            @PathVariable("id") Long id,
            @RequestParam("motivoAnulacion") String motivoAnulacion,
            Authentication authentication,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes) {
        try {
            ticketService.anularTicket(
                    id,
                    motivoAnulacion,
                    authentication.getName(),
                    bitacoraService.obtenerIpCliente(request)
            );
            redirectAttributes.addFlashAttribute(
                    "mensajeExito",
                    "El ticket fue anulado con justificación y retirado de la cola activa."
            );
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorOperacion", ex.getMessage());
        }
        return "redirect:/tickets/" + id;
    }

    @PostMapping("/{id}/comentarios")
    public String agregarComentario(
            @PathVariable("id") Long id,
            @RequestParam("mensaje") String mensaje,
            @RequestParam(value = "esInterno", defaultValue = "false") boolean esInterno,
            @RequestParam(value = "confirmarEntregaInfo", defaultValue = "false") boolean confirmarEntregaInfo,
            Authentication authentication,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes) {
        try {
            ticketService.agregarComentario(
                    id,
                    mensaje,
                    esInterno,
                    confirmarEntregaInfo,
                    authentication.getName(),
                    bitacoraService.obtenerIpCliente(request)
            );
            redirectAttributes.addFlashAttribute("mensajeExito", "Comentario registrado en el historial del ticket.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorOperacion", ex.getMessage());
        }
        return "redirect:/tickets/" + id;
    }

    @PostMapping("/{id}/evidencias")
    public String adjuntarEvidencia(
            @PathVariable("id") Long id,
            @RequestParam("archivoEvidencia") MultipartFile archivoEvidencia,
            Authentication authentication,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes) {
        try {
            ticketService.adjuntarEvidenciaEnDetalle(
                    id,
                    archivoEvidencia,
                    authentication.getName(),
                    bitacoraService.obtenerIpCliente(request)
            );
            redirectAttributes.addFlashAttribute("mensajeExito", "Evidencia validada y adjuntada correctamente.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorArchivo", ex.getMessage());
        }
        return "redirect:/tickets/" + id;
    }

    @PostMapping("/{id}/equipo")
    public String asociarEquipo(
            @PathVariable("id") Long id,
            @RequestParam(value = "equipoId", required = false) Long equipoId,
            Authentication authentication,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes) {
        try {
            inventarioService.asociarEquipoATicket(
                    id,
                    equipoId,
                    authentication.getName(),
                    bitacoraService.obtenerIpCliente(request)
            );
            redirectAttributes.addFlashAttribute(
                    "mensajeExito",
                    equipoId != null
                            ? "Equipo del inventario vinculado correctamente al ticket."
                            : "Equipo desvinculado del ticket correctamente."
            );
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorOperacion", ex.getMessage());
        }
        return "redirect:/tickets/" + id;
    }

    @PostMapping("/{id}/reabrir")
    public String reabrirTicket(
            @PathVariable("id") Long id,
            @RequestParam("motivoReapertura") String motivoReapertura,
            Authentication authentication,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes) {
        try {
            ticketService.reabrirTicket(
                    id,
                    motivoReapertura,
                    authentication.getName(),
                    bitacoraService.obtenerIpCliente(request)
            );
            redirectAttributes.addFlashAttribute(
                    "mensajeExito",
                    "El ticket ha cambiado a estado REABIERTO y se notificó al área de Soporte TI."
            );
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorOperacion", ex.getMessage());
        }
        return "redirect:/tickets/" + id;
    }
}
