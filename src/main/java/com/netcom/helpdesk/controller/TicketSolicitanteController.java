package com.netcom.helpdesk.controller;

import com.netcom.helpdesk.dto.PaginaResultado;
import com.netcom.helpdesk.dto.TicketRegistroFormDto;
import com.netcom.helpdesk.entity.EstadoTicket;
import com.netcom.helpdesk.entity.PrioridadTicket;
import com.netcom.helpdesk.entity.Ticket;
import com.netcom.helpdesk.entity.Usuario;
import com.netcom.helpdesk.service.BitacoraService;
import com.netcom.helpdesk.service.TicketService;
import com.netcom.helpdesk.service.TicketService.BandejaPersonalResultado;
import com.netcom.helpdesk.service.TicketService.ResumenTicketResultado;
import com.netcom.helpdesk.service.ValidadorArchivosService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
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
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/mis-tickets")
public class TicketSolicitanteController {

    private final TicketService ticketService;
    private final ValidadorArchivosService validadorArchivosService;
    private final BitacoraService bitacoraService;

    public TicketSolicitanteController(
            TicketService ticketService,
            ValidadorArchivosService validadorArchivosService,
            BitacoraService bitacoraService) {
        this.ticketService = ticketService;
        this.validadorArchivosService = validadorArchivosService;
        this.bitacoraService = bitacoraService;
    }

    @GetMapping
    public String verBandejaPersonal(
            @RequestParam(value = "q", required = false) String q,
            @RequestParam(value = "estado", required = false) EstadoTicket estado,
            @RequestParam(value = "prioridad", required = false) PrioridadTicket prioridad,
            @RequestParam(value = "fechaInicio", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaInicio,
            @RequestParam(value = "fechaFin", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaFin,
            @RequestParam(value = "page", required = false, defaultValue = "1") Integer page,
            @RequestParam(value = "size", required = false, defaultValue = "25") Integer size,
            Authentication authentication,
            Model model) {

        LocalDate inicioEfectivo = fechaInicio;
        LocalDate finEfectivo = fechaFin;
        if (inicioEfectivo != null && finEfectivo != null && inicioEfectivo.isAfter(finEfectivo)) {
            LocalDate tmp = inicioEfectivo;
            inicioEfectivo = finEfectivo;
            finEfectivo = tmp;
        }

        BandejaPersonalResultado bandeja = ticketService.listarBandejaSolicitante(
                authentication.getName(),
                q,
                estado,
                prioridad,
                inicioEfectivo,
                finEfectivo
        );
        PaginaResultado<Ticket> pagina = PaginaResultado.paginar(bandeja.tickets(), page, size);

        model.addAttribute("bandeja", bandeja);
        model.addAttribute("pagina", pagina);
        model.addAttribute("ticketsPagina", pagina.contenido());
        model.addAttribute("estados", EstadoTicket.values());
        model.addAttribute("prioridades", PrioridadTicket.values());
        model.addAttribute("filtroQ", q == null ? "" : q);
        model.addAttribute("filtroEstado", estado);
        model.addAttribute("filtroPrioridad", prioridad);
        model.addAttribute("filtroFechaInicio", inicioEfectivo);
        model.addAttribute("filtroFechaFin", finEfectivo);
        model.addAttribute("filtroSize", pagina.tamanoPagina());
        return "solicitante/mis-tickets";
    }

    @GetMapping("/nuevo")
    public String mostrarFormularioNuevoTicket(Authentication authentication, Model model) {
        cargarContextoFormulario(authentication.getName(), model);
        if (!model.containsAttribute("ticketForm")) {
            model.addAttribute("ticketForm", new TicketRegistroFormDto());
        }
        return "solicitante/nuevo-ticket";
    }

    @PostMapping("/nuevo")
    public String procesarNuevoTicket(
            @Valid @ModelAttribute("ticketForm") TicketRegistroFormDto ticketForm,
            BindingResult bindingResult,
            @RequestParam(value = "archivoEvidencia", required = false) MultipartFile archivoEvidencia,
            Authentication authentication,
            HttpServletRequest request,
            Model model) {

        Usuario solicitante = ticketService.obtenerSolicitanteConUbicacion(authentication.getName());

        if (bindingResult.hasErrors()) {
            poblarModeloFormulario(solicitante, model);
            return "solicitante/nuevo-ticket";
        }

        boolean tieneArchivo = archivoEvidencia != null && !archivoEvidencia.isEmpty();
        if (tieneArchivo) {
            try {
                validadorArchivosService.validar(archivoEvidencia);
            } catch (IllegalArgumentException ex) {
                model.addAttribute("errorArchivo", ex.getMessage());
                poblarModeloFormulario(solicitante, model);
                return "solicitante/nuevo-ticket";
            }
        }

        // RF-23: Alerta preventiva de posibles duplicados en los últimos 30 minutos
        if (!ticketForm.isConfirmarDuplicado()) {
            List<Ticket> duplicados = ticketService.buscarPosiblesDuplicados(
                    solicitante,
                    ticketForm.getCategoria(),
                    ticketForm.getAsunto()
            );
            if (!duplicados.isEmpty()) {
                model.addAttribute("posiblesDuplicados", duplicados);
                model.addAttribute("teniaArchivoSeleccionado", tieneArchivo);
                poblarModeloFormulario(solicitante, model);
                return "solicitante/nuevo-ticket";
            }
        }

        try {
            Ticket creado = ticketService.crearTicket(
                    authentication.getName(),
                    ticketForm,
                    archivoEvidencia,
                    bitacoraService.obtenerIpCliente(request)
            );
            return "redirect:/mis-tickets/" + creado.getId() + "/confirmacion";
        } catch (IllegalArgumentException ex) {
            model.addAttribute("errorArchivo", ex.getMessage());
            poblarModeloFormulario(solicitante, model);
            return "solicitante/nuevo-ticket";
        }
    }

    @GetMapping("/{id}/confirmacion")
    public String verConfirmacionTicket(
            @PathVariable("id") Long id,
            Authentication authentication,
            Model model,
            RedirectAttributes redirectAttributes) {
        try {
            ResumenTicketResultado resumen = ticketService.obtenerResumenTicketSeguro(
                    id,
                    authentication.getName()
            );
            model.addAttribute("resumen", resumen);
            model.addAttribute("ticket", resumen.ticket());
            model.addAttribute("evidencias", resumen.evidencias());
            model.addAttribute("formateadorTamano", validadorArchivosService);
            return "solicitante/ticket-creado";
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorOperacion", ex.getMessage());
            return "redirect:/mis-tickets";
        }
    }

    private void cargarContextoFormulario(String usuarioRed, Model model) {
        Usuario solicitante = ticketService.obtenerSolicitanteConUbicacion(usuarioRed);
        poblarModeloFormulario(solicitante, model);
    }

    private void poblarModeloFormulario(Usuario solicitante, Model model) {
        model.addAttribute("solicitante", solicitante);
        model.addAttribute("categorias", TicketService.CATEGORIAS_CON_DESCRIPCION);
        model.addAttribute("prioridades", PrioridadTicket.values());
    }
}
