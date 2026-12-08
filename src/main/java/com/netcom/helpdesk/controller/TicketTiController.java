package com.netcom.helpdesk.controller;

import com.netcom.helpdesk.entity.EstadoTicket;
import com.netcom.helpdesk.entity.PrioridadTicket;
import com.netcom.helpdesk.service.BitacoraService;
import com.netcom.helpdesk.service.TicketService;
import com.netcom.helpdesk.service.TicketService.BandejaGlobalResultado;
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
@RequestMapping("/ti/bandeja")
public class TicketTiController {

    private final TicketService ticketService;
    private final UsuarioService usuarioService;
    private final BitacoraService bitacoraService;

    public TicketTiController(
            TicketService ticketService,
            UsuarioService usuarioService,
            BitacoraService bitacoraService) {
        this.ticketService = ticketService;
        this.usuarioService = usuarioService;
        this.bitacoraService = bitacoraService;
    }

    @GetMapping
    public String verBandejaGlobal(
            @RequestParam(value = "q", required = false) String q,
            @RequestParam(value = "estado", required = false) EstadoTicket estado,
            @RequestParam(value = "prioridad", required = false) PrioridadTicket prioridad,
            @RequestParam(value = "sedeId", required = false) Long sedeId,
            @RequestParam(value = "areaId", required = false) Long areaId,
            @RequestParam(value = "tecnicoId", required = false) Long tecnicoId,
            @RequestParam(value = "sinAsignar", defaultValue = "false") boolean sinAsignar,
            @RequestParam(value = "incluirAnulados", defaultValue = "false") boolean incluirAnulados,
            Model model) {

        BandejaGlobalResultado bandeja = ticketService.listarBandejaGlobal(
                q,
                estado,
                prioridad,
                sedeId,
                areaId,
                tecnicoId,
                sinAsignar,
                incluirAnulados
        );

        model.addAttribute("bandeja", bandeja);
        model.addAttribute("sedes", usuarioService.listarSedesActivas());
        model.addAttribute("areas", usuarioService.listarAreasActivas());
        model.addAttribute("tecnicos", ticketService.listarTecnicosActivos());
        model.addAttribute("estados", EstadoTicket.values());
        model.addAttribute("prioridades", PrioridadTicket.values());

        model.addAttribute("filtroQ", q == null ? "" : q);
        model.addAttribute("filtroEstado", estado);
        model.addAttribute("filtroPrioridad", prioridad);
        model.addAttribute("filtroSedeId", sedeId);
        model.addAttribute("filtroAreaId", areaId);
        model.addAttribute("filtroTecnicoId", tecnicoId);
        model.addAttribute("filtroSinAsignar", sinAsignar);
        model.addAttribute("filtroIncluirAnulados", incluirAnulados);

        return "ti/bandeja";
    }

    @PostMapping("/{id}/tomar")
    public String tomarTicket(
            @PathVariable("id") Long id,
            Authentication authentication,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes) {
        try {
            ticketService.asignarTicket(
                    id,
                    null,
                    authentication.getName(),
                    bitacoraService.obtenerIpCliente(request)
            );
            redirectAttributes.addFlashAttribute(
                    "mensajeExito",
                    "El ticket fue asignado a su usuario correctamente."
            );
            return "redirect:/tickets/" + id;
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorOperacion", ex.getMessage());
            return "redirect:/ti/bandeja";
        }
    }
}
