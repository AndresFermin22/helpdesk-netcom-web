package com.netcom.helpdesk.controller;

import com.netcom.helpdesk.entity.EstadoSincronizacion;
import com.netcom.helpdesk.entity.EstadoTicket;
import com.netcom.helpdesk.entity.PrioridadTicket;
import com.netcom.helpdesk.service.BitacoraService;
import com.netcom.helpdesk.service.InventarioService;
import com.netcom.helpdesk.service.ReporteExportService;
import com.netcom.helpdesk.service.ReporteExportService.ArchivoExportado;
import com.netcom.helpdesk.service.TicketService;
import com.netcom.helpdesk.service.UsuarioService;
import jakarta.servlet.http.HttpServletRequest;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * Centro de Reportes y Exportación Corporativa (RF-07, RF-08, RF-52, RF-53, RNF-38).
 * Accesible para ADMINISTRADOR_TI e INGENIERO_SOPORTE.
 */
@Controller
@RequestMapping("/ti/reportes")
public class ReporteController {

    private final ReporteExportService reporteExportService;
    private final UsuarioService usuarioService;
    private final InventarioService inventarioService;
    private final TicketService ticketService;
    private final BitacoraService bitacoraService;

    public ReporteController(
            ReporteExportService reporteExportService,
            UsuarioService usuarioService,
            InventarioService inventarioService,
            TicketService ticketService,
            BitacoraService bitacoraService) {
        this.reporteExportService = reporteExportService;
        this.usuarioService = usuarioService;
        this.inventarioService = inventarioService;
        this.ticketService = ticketService;
        this.bitacoraService = bitacoraService;
    }

    @GetMapping
    public String vistaExportacion(
            @RequestParam(value = "tab", defaultValue = "tickets") String tab,
            @RequestParam(value = "fechaInicio", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaInicio,
            @RequestParam(value = "fechaFin", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaFin,
            @RequestParam(value = "sedeId", required = false) Long sedeId,
            @RequestParam(value = "areaId", required = false) Long areaId,
            @RequestParam(value = "estado", required = false) EstadoTicket estado,
            @RequestParam(value = "prioridad", required = false) PrioridadTicket prioridad,
            @RequestParam(value = "tecnicoId", required = false) Long tecnicoId,
            @RequestParam(value = "categoria", required = false) String categoria,
            @RequestParam(value = "cargo", required = false) String cargo,
            @RequestParam(value = "codigoEquipo", required = false) String codigoEquipo,
            @RequestParam(value = "incluirAnulados", defaultValue = "false") boolean incluirAnulados,
            @RequestParam(value = "invSedeId", required = false) Long invSedeId,
            @RequestParam(value = "invAreaId", required = false) Long invAreaId,
            @RequestParam(value = "invEstado", required = false) EstadoSincronizacion invEstado,
            Model model) {

        LocalDate inicioEfectivo = fechaInicio;
        LocalDate finEfectivo = fechaFin;
        if (inicioEfectivo != null && finEfectivo != null && inicioEfectivo.isAfter(finEfectivo)) {
            LocalDate tmp = inicioEfectivo;
            inicioEfectivo = finEfectivo;
            finEfectivo = tmp;
        }

        String tabActivo = "inventario".equalsIgnoreCase(tab) ? "inventario" : "tickets";

        int totalTickets = reporteExportService.contarTicketsExportables(
                inicioEfectivo, finEfectivo, sedeId, areaId, estado, prioridad, tecnicoId, incluirAnulados,
                categoria, cargo, codigoEquipo
        );
        int totalEquipos = reporteExportService.contarEquiposExportables(invSedeId, invAreaId, invEstado);

        model.addAttribute("tabActivo", tabActivo);
        model.addAttribute("totalTicketsCoincidentes", totalTickets);
        model.addAttribute("totalEquiposCoincidentes", totalEquipos);

        model.addAttribute("sedes", usuarioService.listarSedesActivas());
        model.addAttribute("areas", inventarioService.listarAreasFiltroActivas());
        model.addAttribute("tecnicos", ticketService.listarTecnicosActivos());
        model.addAttribute("categorias", TicketService.CATEGORIAS_OFICIALES);
        model.addAttribute("estadosTicket", EstadoTicket.values());
        model.addAttribute("prioridades", PrioridadTicket.values());
        model.addAttribute("estadosSync", EstadoSincronizacion.values());

        model.addAttribute("filtroFechaInicio", inicioEfectivo);
        model.addAttribute("filtroFechaFin", finEfectivo);
        model.addAttribute("filtroSedeId", sedeId);
        model.addAttribute("filtroAreaId", areaId);
        model.addAttribute("filtroEstado", estado);
        model.addAttribute("filtroPrioridad", prioridad);
        model.addAttribute("filtroTecnicoId", tecnicoId);
        model.addAttribute("filtroCategoria", categoria == null ? "" : categoria);
        model.addAttribute("filtroCargo", cargo == null ? "" : cargo);
        model.addAttribute("filtroCodigoEquipo", codigoEquipo == null ? "" : codigoEquipo);
        model.addAttribute("filtroIncluirAnulados", incluirAnulados);

        model.addAttribute("filtroInvSedeId", invSedeId);
        model.addAttribute("filtroInvAreaId", invAreaId);
        model.addAttribute("filtroInvEstado", invEstado);

        return "ti/reportes/exportar";
    }

    @GetMapping("/confirmacion")
    public String vistaConfirmacion(
            @RequestParam(value = "tipo", defaultValue = "TICKETS") String tipo,
            @RequestParam(value = "formato", defaultValue = "XLSX") String formato,
            @RequestParam(value = "fechaInicio", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaInicio,
            @RequestParam(value = "fechaFin", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaFin,
            @RequestParam(value = "sedeId", required = false) Long sedeId,
            @RequestParam(value = "areaId", required = false) Long areaId,
            @RequestParam(value = "estado", required = false) EstadoTicket estado,
            @RequestParam(value = "prioridad", required = false) PrioridadTicket prioridad,
            @RequestParam(value = "tecnicoId", required = false) Long tecnicoId,
            @RequestParam(value = "categoria", required = false) String categoria,
            @RequestParam(value = "cargo", required = false) String cargo,
            @RequestParam(value = "codigoEquipo", required = false) String codigoEquipo,
            @RequestParam(value = "incluirAnulados", defaultValue = "false") boolean incluirAnulados,
            @RequestParam(value = "invSedeId", required = false) Long invSedeId,
            @RequestParam(value = "invAreaId", required = false) Long invAreaId,
            @RequestParam(value = "invEstado", required = false) EstadoSincronizacion invEstado,
            Model model) {

        String formatoNorm = "PDF".equalsIgnoreCase(formato) ? "PDF" : "XLSX";
        boolean esInventario = "INVENTARIO".equalsIgnoreCase(tipo);

        int totalRegistros;
        String resumenFiltros;
        String urlDescarga;
        String tituloInforme;
        String tabRegreso;

        if (esInventario) {
            totalRegistros = reporteExportService.contarEquiposExportables(invSedeId, invAreaId, invEstado);
            resumenFiltros = reporteExportService.obtenerResumenFiltrosInventario(invSedeId, invAreaId, invEstado);
            UriComponentsBuilder ub = UriComponentsBuilder.fromPath("/ti/reportes/inventario/descargar")
                    .queryParam("formato", formatoNorm);
            if (invSedeId != null) {
                ub.queryParam("sedeId", invSedeId);
            }
            if (invAreaId != null) {
                ub.queryParam("areaId", invAreaId);
            }
            if (invEstado != null) {
                ub.queryParam("estado", invEstado.name());
            }
            urlDescarga = ub.toUriString();
            tituloInforme = "Inventario Consolidado de Equipos TI";
            tabRegreso = "inventario";
        } else {
            LocalDate inicioEfectivo = fechaInicio;
            LocalDate finEfectivo = fechaFin;
            if (inicioEfectivo != null && finEfectivo != null && inicioEfectivo.isAfter(finEfectivo)) {
                LocalDate tmp = inicioEfectivo;
                inicioEfectivo = finEfectivo;
                finEfectivo = tmp;
            }
            totalRegistros = reporteExportService.contarTicketsExportables(
                    inicioEfectivo, finEfectivo, sedeId, areaId, estado, prioridad, tecnicoId, incluirAnulados,
                    categoria, cargo, codigoEquipo
            );
            resumenFiltros = reporteExportService.obtenerResumenFiltrosTickets(
                    inicioEfectivo, finEfectivo, sedeId, areaId, estado, prioridad, tecnicoId, incluirAnulados,
                    categoria, cargo, codigoEquipo
            );
            UriComponentsBuilder ub = UriComponentsBuilder.fromPath("/ti/reportes/tickets/descargar")
                    .queryParam("formato", formatoNorm)
                    .queryParam("incluirAnulados", incluirAnulados);
            if (inicioEfectivo != null) {
                ub.queryParam("fechaInicio", inicioEfectivo.toString());
            }
            if (finEfectivo != null) {
                ub.queryParam("fechaFin", finEfectivo.toString());
            }
            if (sedeId != null) {
                ub.queryParam("sedeId", sedeId);
            }
            if (areaId != null) {
                ub.queryParam("areaId", areaId);
            }
            if (estado != null) {
                ub.queryParam("estado", estado.name());
            }
            if (prioridad != null) {
                ub.queryParam("prioridad", prioridad.name());
            }
            if (tecnicoId != null) {
                ub.queryParam("tecnicoId", tecnicoId);
            }
            if (categoria != null && !categoria.isBlank()) {
                ub.queryParam("categoria", categoria.trim());
            }
            if (cargo != null && !cargo.isBlank()) {
                ub.queryParam("cargo", cargo.trim());
            }
            if (codigoEquipo != null && !codigoEquipo.isBlank()) {
                ub.queryParam("codigoEquipo", codigoEquipo.trim());
            }
            urlDescarga = ub.toUriString();
            tituloInforme = "Informe Consolidado de Tickets de Soporte TI";
            tabRegreso = "tickets";
        }

        model.addAttribute("esInventario", esInventario);
        model.addAttribute("tituloInforme", tituloInforme);
        model.addAttribute("formato", formatoNorm);
        model.addAttribute("formatoEtiqueta", "PDF".equals(formatoNorm) ? "Documento PDF (.pdf)" : "Libro Excel (.xlsx)");
        model.addAttribute("totalRegistros", totalRegistros);
        model.addAttribute("resumenFiltros", resumenFiltros);
        model.addAttribute("urlDescarga", urlDescarga);
        model.addAttribute("tabRegreso", tabRegreso);

        return "ti/reportes/confirmacion";
    }

    @GetMapping("/tickets/descargar")
    public ResponseEntity<byte[]> descargarTickets(
            @RequestParam(value = "formato", defaultValue = "XLSX") String formato,
            @RequestParam(value = "fechaInicio", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaInicio,
            @RequestParam(value = "fechaFin", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaFin,
            @RequestParam(value = "sedeId", required = false) Long sedeId,
            @RequestParam(value = "areaId", required = false) Long areaId,
            @RequestParam(value = "estado", required = false) EstadoTicket estado,
            @RequestParam(value = "prioridad", required = false) PrioridadTicket prioridad,
            @RequestParam(value = "tecnicoId", required = false) Long tecnicoId,
            @RequestParam(value = "categoria", required = false) String categoria,
            @RequestParam(value = "cargo", required = false) String cargo,
            @RequestParam(value = "codigoEquipo", required = false) String codigoEquipo,
            @RequestParam(value = "incluirAnulados", defaultValue = "false") boolean incluirAnulados,
            Authentication authentication,
            HttpServletRequest request) {

        LocalDate inicioEfectivo = fechaInicio;
        LocalDate finEfectivo = fechaFin;
        if (inicioEfectivo != null && finEfectivo != null && inicioEfectivo.isAfter(finEfectivo)) {
            LocalDate tmp = inicioEfectivo;
            inicioEfectivo = finEfectivo;
            finEfectivo = tmp;
        }

        ArchivoExportado archivo = reporteExportService.exportarTickets(
                formato,
                inicioEfectivo,
                finEfectivo,
                sedeId,
                areaId,
                estado,
                prioridad,
                tecnicoId,
                incluirAnulados,
                categoria,
                cargo,
                codigoEquipo,
                authentication.getName(),
                bitacoraService.obtenerIpCliente(request)
        );

        return construirRespuestaDescarga(archivo);
    }

    @GetMapping("/tickets/{id}/hoja-vida")
    public ResponseEntity<byte[]> descargarHojaVidaTicket(
            @PathVariable("id") Long id,
            @RequestParam(value = "formato", defaultValue = "PDF") String formato,
            Authentication authentication,
            HttpServletRequest request) {
        ArchivoExportado archivo = reporteExportService.exportarHojaVidaTicket(
                id,
                formato,
                authentication.getName(),
                bitacoraService.obtenerIpCliente(request)
        );
        return construirRespuestaDescarga(archivo);
    }

    @GetMapping("/inventario/descargar")
    public ResponseEntity<byte[]> descargarInventario(
            @RequestParam(value = "formato", defaultValue = "XLSX") String formato,
            @RequestParam(value = "sedeId", required = false) Long sedeId,
            @RequestParam(value = "areaId", required = false) Long areaId,
            @RequestParam(value = "estado", required = false) EstadoSincronizacion estado,
            Authentication authentication,
            HttpServletRequest request) {

        ArchivoExportado archivo = reporteExportService.exportarInventario(
                formato,
                sedeId,
                areaId,
                estado,
                authentication.getName(),
                bitacoraService.obtenerIpCliente(request)
        );

        return construirRespuestaDescarga(archivo);
    }

    private ResponseEntity<byte[]> construirRespuestaDescarga(ArchivoExportado archivo) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType(archivo.contentType()));
        headers.setContentDisposition(
                ContentDisposition.attachment()
                        .filename(archivo.nombreArchivo(), StandardCharsets.UTF_8)
                        .build()
        );
        headers.set("X-Content-Type-Options", "nosniff");
        headers.setCacheControl("no-cache, no-store, must-revalidate");
        headers.setContentLength(archivo.contenido().length);

        return ResponseEntity.ok()
                .headers(headers)
                .body(archivo.contenido());
    }
}
