package com.netcom.helpdesk.service;

import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.FontFactory;
import com.lowagie.text.Image;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.BaseFont;
import com.lowagie.text.pdf.ColumnText;
import com.lowagie.text.pdf.PdfContentByte;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfPageEventHelper;
import com.lowagie.text.pdf.PdfTemplate;
import com.lowagie.text.pdf.PdfWriter;
import com.netcom.helpdesk.entity.ComentarioTicket;
import com.netcom.helpdesk.entity.Equipo;
import com.netcom.helpdesk.entity.EstadoSincronizacion;
import com.netcom.helpdesk.entity.EstadoTicket;
import com.netcom.helpdesk.entity.EvidenciaTicket;
import com.netcom.helpdesk.entity.PrioridadTicket;
import com.netcom.helpdesk.entity.RolUsuario;
import com.netcom.helpdesk.entity.Ticket;
import com.netcom.helpdesk.entity.Usuario;
import com.netcom.helpdesk.repository.AreaRepository;
import com.netcom.helpdesk.repository.ComentarioTicketRepository;
import com.netcom.helpdesk.repository.EquipoRepository;
import com.netcom.helpdesk.repository.EvidenciaTicketRepository;
import com.netcom.helpdesk.repository.SedeRepository;
import com.netcom.helpdesk.repository.TicketRepository;
import com.netcom.helpdesk.repository.UsuarioRepository;
import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFCellStyle;
import org.apache.poi.xssf.usermodel.XSSFColor;
import org.apache.poi.xssf.usermodel.XSSFFont;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.core.io.ClassPathResource;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReporteExportService {

    private static final String TITULO_EMPRESA = "Valforyen — NETCOM Ingeniería S.A.S. (Clínica Girón)";
    private static final DateTimeFormatter FMT_FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy hh:mm a", Locale.of("es", "CO"));
    private static final DateTimeFormatter FMT_FECHA_ARCHIVO = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private static final Color PDF_INDIGO = new Color(0x2B, 0x39, 0x90);
    private static final Color PDF_BG_ALT = new Color(0xF4, 0xF9, 0xFB);
    private static final Color PDF_BORDER = new Color(0xDC, 0xE6, 0xEE);
    private static final Color PDF_MUTED = new Color(0x5B, 0x67, 0x77);

    private static final byte[] POI_INDIGO = new byte[] { (byte) 0x2B, (byte) 0x39, (byte) 0x90 };
    private static final byte[] POI_CYAN = new byte[] { (byte) 0x00, (byte) 0x95, (byte) 0xD9 };
    private static final byte[] POI_BG_ALT = new byte[] { (byte) 0xF4, (byte) 0xF9, (byte) 0xFB };
    private static final byte[] POI_META_BG = new byte[] { (byte) 0xEE, (byte) 0xF3, (byte) 0xFA };

    private final TicketRepository ticketRepository;
    private final EquipoRepository equipoRepository;
    private final UsuarioRepository usuarioRepository;
    private final SedeRepository sedeRepository;
    private final AreaRepository areaRepository;
    private final ComentarioTicketRepository comentarioTicketRepository;
    private final EvidenciaTicketRepository evidenciaTicketRepository;
    private final BitacoraService bitacoraService;

    public ReporteExportService(
            TicketRepository ticketRepository,
            EquipoRepository equipoRepository,
            UsuarioRepository usuarioRepository,
            SedeRepository sedeRepository,
            AreaRepository areaRepository,
            ComentarioTicketRepository comentarioTicketRepository,
            EvidenciaTicketRepository evidenciaTicketRepository,
            BitacoraService bitacoraService) {
        this.ticketRepository = ticketRepository;
        this.equipoRepository = equipoRepository;
        this.usuarioRepository = usuarioRepository;
        this.sedeRepository = sedeRepository;
        this.areaRepository = areaRepository;
        this.comentarioTicketRepository = comentarioTicketRepository;
        this.evidenciaTicketRepository = evidenciaTicketRepository;
        this.bitacoraService = bitacoraService;
    }

    public record ArchivoExportado(
            String nombreArchivo,
            String contentType,
            byte[] contenido,
            int totalRegistros,
            String resumenFiltros
    ) {
    }

    @Transactional(readOnly = true)
    public int contarTicketsExportables(
            LocalDate fechaInicio,
            LocalDate fechaFin,
            Long sedeId,
            Long areaId,
            EstadoTicket estado,
            PrioridadTicket prioridad,
            Long tecnicoId,
            boolean incluirAnulados,
            String categoria,
            String cargo,
            String codigoEquipo) {
        return consultarTickets(
                fechaInicio, fechaFin, sedeId, areaId, estado, prioridad, tecnicoId, incluirAnulados,
                categoria, cargo, codigoEquipo
        ).size();
    }

    @Transactional(readOnly = true)
    public int contarEquiposExportables(Long sedeId, Long areaId, EstadoSincronizacion estado) {
        return equipoRepository.buscarConFiltros(null, sedeId, areaId, estado).size();
    }

    @Transactional(readOnly = true)
    public String obtenerResumenFiltrosTickets(
            LocalDate fechaInicio,
            LocalDate fechaFin,
            Long sedeId,
            Long areaId,
            EstadoTicket estado,
            PrioridadTicket prioridad,
            Long tecnicoId,
            boolean incluirAnulados,
            String categoria,
            String cargo,
            String codigoEquipo) {
        return construirResumenFiltrosTickets(
                fechaInicio, fechaFin, sedeId, areaId, estado, prioridad, tecnicoId, incluirAnulados,
                categoria, cargo, codigoEquipo
        );
    }

    @Transactional(readOnly = true)
    public String obtenerResumenFiltrosInventario(Long sedeId, Long areaId, EstadoSincronizacion estado) {
        return construirResumenFiltrosInventario(sedeId, areaId, estado);
    }

    @Transactional
    public ArchivoExportado exportarTickets(
            String formato,
            LocalDate fechaInicio,
            LocalDate fechaFin,
            Long sedeId,
            Long areaId,
            EstadoTicket estado,
            PrioridadTicket prioridad,
            Long tecnicoId,
            boolean incluirAnulados,
            String categoria,
            String cargo,
            String codigoEquipo,
            String usuarioRedActor,
            String ipOrigen) {

        Usuario actor = exigirPersonalTi(usuarioRedActor);
        boolean incluirCedula = (actor.getRol() == RolUsuario.ADMINISTRADOR_TI); // RF-53

        List<Ticket> tickets = consultarTickets(
                fechaInicio, fechaFin, sedeId, areaId, estado, prioridad, tecnicoId, incluirAnulados,
                categoria, cargo, codigoEquipo
        );
        String resumenFiltros = construirResumenFiltrosTickets(
                fechaInicio, fechaFin, sedeId, areaId, estado, prioridad, tecnicoId, incluirAnulados,
                categoria, cargo, codigoEquipo
        );
        String formatoNorm = normalizarFormato(formato);
        String fechaTag = LocalDate.now().format(FMT_FECHA_ARCHIVO);

        byte[] bytes;
        String nombreArchivo;
        String contentType;

        if ("PDF".equals(formatoNorm)) {
            bytes = generarPdfTickets(tickets, incluirCedula, actor, resumenFiltros);
            nombreArchivo = "NETCOM_Tickets_" + fechaTag + ".pdf";
            contentType = "application/pdf";
        } else {
            bytes = generarExcelTickets(tickets, incluirCedula, actor, resumenFiltros);
            nombreArchivo = "NETCOM_Tickets_" + fechaTag + ".xlsx";
            contentType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
        }

        bitacoraService.registrar(
                actor,
                "REPORTE_EXPORTADO",
                "REPORTE",
                "TICKETS_" + formatoNorm,
                "Reporte de TICKETS exportado en formato " + formatoNorm + " por '" + actor.getUsuarioRed()
                        + "'. Registros: " + tickets.size() + ". Filtros: " + resumenFiltros + " (RF-52, RNF-38).",
                ipOrigen
        );

        return new ArchivoExportado(nombreArchivo, contentType, bytes, tickets.size(), resumenFiltros);
    }

    @Transactional
    public ArchivoExportado exportarInventario(
            String formato,
            Long sedeId,
            Long areaId,
            EstadoSincronizacion estado,
            String usuarioRedActor,
            String ipOrigen) {

        Usuario actor = exigirPersonalTi(usuarioRedActor);
        List<Equipo> equipos = equipoRepository.buscarConFiltros(null, sedeId, areaId, estado);
        String resumenFiltros = construirResumenFiltrosInventario(sedeId, areaId, estado);
        String formatoNorm = normalizarFormato(formato);
        String fechaTag = LocalDate.now().format(FMT_FECHA_ARCHIVO);

        byte[] bytes;
        String nombreArchivo;
        String contentType;

        if ("PDF".equals(formatoNorm)) {
            bytes = generarPdfInventario(equipos, actor, resumenFiltros);
            nombreArchivo = "NETCOM_Inventario_" + fechaTag + ".pdf";
            contentType = "application/pdf";
        } else {
            bytes = generarExcelInventario(equipos, actor, resumenFiltros);
            nombreArchivo = "NETCOM_Inventario_" + fechaTag + ".xlsx";
            contentType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
        }

        bitacoraService.registrar(
                actor,
                "REPORTE_EXPORTADO",
                "REPORTE",
                "INVENTARIO_" + formatoNorm,
                "Reporte de INVENTARIO exportado en formato " + formatoNorm + " por '" + actor.getUsuarioRed()
                        + "'. Registros: " + equipos.size() + ". Filtros: " + resumenFiltros + " (RF-53, RNF-38).",
                ipOrigen
        );

        return new ArchivoExportado(nombreArchivo, contentType, bytes, equipos.size(), resumenFiltros);
    }

    /**
     * Exportación del expediente individual ("Hoja de Vida") de un ticket en PDF o Excel (RF-53, RNF-38).
     */
    @Transactional
    public ArchivoExportado exportarHojaVidaTicket(
            Long ticketId,
            String formato,
            String usuarioRedActor,
            String ipOrigen) {

        Usuario actor = exigirPersonalTi(usuarioRedActor);
        Ticket ticket = ticketRepository.findWithRelacionesById(ticketId)
                .orElseThrow(() -> new IllegalArgumentException("El ticket solicitado no existe."));

        boolean incluirCedula = (actor.getRol() == RolUsuario.ADMINISTRADOR_TI);
        List<ComentarioTicket> comentarios = comentarioTicketRepository.findByTicketIdOrderByCreadoEnAsc(ticketId);
        List<EvidenciaTicket> evidencias = evidenciaTicketRepository.findByTicketIdOrderBySubidoEnAsc(ticketId);
        String formatoNorm = normalizarFormato(formato);

        byte[] bytes;
        String nombreArchivo;
        String contentType;

        if ("PDF".equals(formatoNorm)) {
            bytes = generarPdfHojaVidaTicket(ticket, comentarios, evidencias, incluirCedula, actor);
            nombreArchivo = "Valforyen_Expediente_" + ticket.getCodigoTicket() + ".pdf";
            contentType = "application/pdf";
        } else {
            bytes = generarExcelHojaVidaTicket(ticket, comentarios, evidencias, incluirCedula, actor);
            nombreArchivo = "Valforyen_Expediente_" + ticket.getCodigoTicket() + ".xlsx";
            contentType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
        }

        bitacoraService.registrar(
                actor,
                "REPORTE_EXPORTADO",
                "TICKET",
                ticket.getCodigoTicket(),
                "Hoja de vida individual del ticket " + ticket.getCodigoTicket()
                        + " exportada en formato " + formatoNorm + " por '" + actor.getUsuarioRed() + "' (RF-53, RNF-38).",
                ipOrigen
        );

        return new ArchivoExportado(nombreArchivo, contentType, bytes, 1, "Expediente " + ticket.getCodigoTicket());
    }

    private byte[] generarExcelHojaVidaTicket(
            Ticket t,
            List<ComentarioTicket> comentarios,
            List<EvidenciaTicket> evidencias,
            boolean incluirCedula,
            Usuario actor) {
        try (XSSFWorkbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            XSSFSheet hoja = wb.createSheet("Expediente");
            escribirCabeceraCorporativaExcel(
                    wb, hoja, "Hoja de Vida del Ticket " + t.getCodigoTicket(), actor,
                    "Expediente individual completo", 2
            );
            XSSFCellStyle estiloHeader = crearEstiloHeaderExcel(wb);
            XSSFCellStyle estiloPar = crearEstiloDatosExcel(wb, false);
            XSSFCellStyle estiloImpar = crearEstiloDatosExcel(wb, true);

            Row hRow = hoja.createRow(5);
            crearCeldaTexto(hRow, 0, "Campo", estiloHeader);
            crearCeldaTexto(hRow, 1, "Valor", estiloHeader);

            List<String[]> datos = new ArrayList<>();
            datos.add(new String[] { "Código de Ticket", valorSeguro(t.getCodigoTicket()) });
            datos.add(new String[] { "Estado Actual", formatearEstadoTicket(t.getEstado()) });
            datos.add(new String[] { "Asunto", valorSeguro(t.getAsunto()) });
            datos.add(new String[] { "Categoría", valorSeguro(t.getCategoria()) });
            datos.add(new String[] { "Prioridad Sugerida", t.getPrioridadSugerida() != null ? t.getPrioridadSugerida().name() : "" });
            datos.add(new String[] { "Prioridad Aprobada", t.getPrioridadAprobada() != null ? t.getPrioridadAprobada().name() : "" });
            datos.add(new String[] { "Solicitante", t.getSolicitante() != null ? t.getSolicitante().getNombresApellidos() : "" });
            if (incluirCedula && t.getSolicitante() != null) {
                datos.add(new String[] { "Cédula Solicitante", valorSeguro(t.getSolicitante().getCedula()) });
            }
            datos.add(new String[] { "Cargo Solicitante", t.getSolicitante() != null ? valorSeguro(t.getSolicitante().getCargo()) : "" });
            datos.add(new String[] { "Sede", t.getSede() != null ? t.getSede().getNombre() : "" });
            datos.add(new String[] { "Área Clínica", t.getArea() != null ? t.getArea().getNombre() : "" });
            datos.add(new String[] { "Técnico Asignado", t.getTecnicoAsignado() != null ? t.getTecnicoAsignado().getNombresApellidos() : "Sin asignar" });
            datos.add(new String[] { "Equipo Vinculado", t.getEquipo() != null ? t.getEquipo().getCodigoActivo() + " (" + t.getEquipo().getHostname() + ")" : "Sin equipo" });
            datos.add(new String[] { "Fecha de Creación", formatearFecha(t.getFechaCreacion()) });
            datos.add(new String[] { "Fecha de Primera Asignación", formatearFecha(t.getFechaAsignacion()) });
            datos.add(new String[] { "Fecha de Primera Respuesta Efectiva", formatearFecha(t.getFechaPrimeraRespuesta()) });
            datos.add(new String[] { "Fecha Límite SLA", formatearFecha(t.getFechaLimiteSla()) });
            datos.add(new String[] { "Fecha de Resolución", formatearFecha(t.getFechaResolucion()) });
            datos.add(new String[] { "Cumplimiento SLA", evaluarTextoSla(t) });
            datos.add(new String[] { "Descripción del Reporte", valorSeguro(t.getDescripcion()) });
            if (t.getSolucionAplicada() != null && !t.getSolucionAplicada().isBlank()) {
                datos.add(new String[] { "Solución Técnica Aplicada", t.getSolucionAplicada() });
            }
            if (t.getMotivoAnulacion() != null && !t.getMotivoAnulacion().isBlank()) {
                datos.add(new String[] { "Motivo de Anulación", t.getMotivoAnulacion() });
            }

            int r = 6;
            for (int i = 0; i < datos.size(); i++) {
                Row row = hoja.createRow(r++);
                XSSFCellStyle st = (i % 2 == 0) ? estiloPar : estiloImpar;
                crearCeldaTexto(row, 0, datos.get(i)[0], st);
                crearCeldaTexto(row, 1, datos.get(i)[1], st);
            }
            hoja.setColumnWidth(0, 32 * 256);
            hoja.setColumnWidth(1, 78 * 256);

            XSSFSheet hojaHist = wb.createSheet("Historial y Evidencias");
            escribirCabeceraCorporativaExcel(
                    wb, hojaHist, "Historial de Comentarios y Evidencias — " + t.getCodigoTicket(),
                    actor, comentarios.size() + " comentario(s), " + evidencias.size() + " evidencia(s)", 4
            );
            Row hc = hojaHist.createRow(5);
            crearCeldaTexto(hc, 0, "Fecha / Hora", estiloHeader);
            crearCeldaTexto(hc, 1, "Tipo", estiloHeader);
            crearCeldaTexto(hc, 2, "Autor", estiloHeader);
            crearCeldaTexto(hc, 3, "Detalle", estiloHeader);

            int rh = 6;
            int idx = 0;
            for (ComentarioTicket c : comentarios) {
                Row row = hojaHist.createRow(rh++);
                XSSFCellStyle st = (idx++ % 2 == 0) ? estiloPar : estiloImpar;
                crearCeldaTexto(row, 0, formatearFecha(c.getCreadoEn()), st);
                crearCeldaTexto(row, 1, Boolean.TRUE.equals(c.getEsInterno()) ? "Nota Interna TI" : "Nota Pública", st);
                crearCeldaTexto(row, 2, c.getAutor() != null ? c.getAutor().getNombresApellidos() : "", st);
                crearCeldaTexto(row, 3, valorSeguro(c.getMensaje()), st);
            }
            for (EvidenciaTicket ev : evidencias) {
                Row row = hojaHist.createRow(rh++);
                XSSFCellStyle st = (idx++ % 2 == 0) ? estiloPar : estiloImpar;
                crearCeldaTexto(row, 0, formatearFecha(ev.getSubidoEn()), st);
                crearCeldaTexto(row, 1, "Evidencia Adjunta", st);
                crearCeldaTexto(row, 2, ev.getSubidoPor() != null ? ev.getSubidoPor().getNombresApellidos() : "", st);
                crearCeldaTexto(row, 3, ev.getNombreOriginal() + " (" + ev.getTipoMime() + ", " + ev.getPesoBytes() + " bytes)", st);
            }
            hojaHist.setColumnWidth(0, 22 * 256);
            hojaHist.setColumnWidth(1, 20 * 256);
            hojaHist.setColumnWidth(2, 28 * 256);
            hojaHist.setColumnWidth(3, 72 * 256);

            wb.write(out);
            return out.toByteArray();
        } catch (IOException ex) {
            throw new IllegalStateException("No se pudo generar el expediente Excel del ticket.", ex);
        }
    }

    private byte[] generarPdfHojaVidaTicket(
            Ticket t,
            List<ComentarioTicket> comentarios,
            List<EvidenciaTicket> evidencias,
            boolean incluirCedula,
            Usuario actor) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4, 34, 34, 32, 42);
            PdfWriter writer = PdfWriter.getInstance(doc, out);
            writer.setPageEvent(new PieDePaginaPdfEvent());
            doc.open();

            agregarEncabezadoPdf(
                    doc,
                    "Hoja de Vida del Ticket " + t.getCodigoTicket(),
                    actor,
                    "Expediente completo | Estado: " + formatearEstadoTicket(t.getEstado()),
                    1
            );

            com.lowagie.text.Font fSec = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10f, PDF_INDIGO);
            com.lowagie.text.Font fLbl = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8.5f, PDF_INDIGO);
            com.lowagie.text.Font fVal = FontFactory.getFont(FontFactory.HELVETICA, 8.5f, Color.DARK_GRAY);

            PdfPTable ficha = new PdfPTable(new float[] { 2.4f, 4.6f });
            ficha.setWidthPercentage(100);
            ficha.setSpacingAfter(10f);

            agregarFilaFichaPdf(ficha, "Código / Estado", t.getCodigoTicket() + " — " + formatearEstadoTicket(t.getEstado()), fLbl, fVal, false);
            agregarFilaFichaPdf(ficha, "Asunto", valorSeguro(t.getAsunto()), fLbl, fVal, true);
            agregarFilaFichaPdf(ficha, "Categoría", valorSeguro(t.getCategoria()), fLbl, fVal, false);
            agregarFilaFichaPdf(ficha, "Prioridad (Sugerida / Aprobada)",
                    (t.getPrioridadSugerida() != null ? t.getPrioridadSugerida().name() : "-") + " / "
                            + (t.getPrioridadAprobada() != null ? t.getPrioridadAprobada().name() : "-"), fLbl, fVal, true);
            String solInfo = t.getSolicitante() != null ? t.getSolicitante().getNombresApellidos() + " (" + valorSeguro(t.getSolicitante().getCargo()) + ")" : "-";
            if (incluirCedula && t.getSolicitante() != null) {
                solInfo += " — CC " + valorSeguro(t.getSolicitante().getCedula());
            }
            agregarFilaFichaPdf(ficha, "Solicitante", solInfo, fLbl, fVal, false);
            agregarFilaFichaPdf(ficha, "Ubicación",
                    (t.getSede() != null ? t.getSede().getNombre() : "-") + " / "
                            + (t.getArea() != null ? t.getArea().getNombre() : "-"), fLbl, fVal, true);
            agregarFilaFichaPdf(ficha, "Técnico Asignado",
                    t.getTecnicoAsignado() != null ? t.getTecnicoAsignado().getNombresApellidos() : "Sin asignar", fLbl, fVal, false);
            agregarFilaFichaPdf(ficha, "Equipo Vinculado",
                    t.getEquipo() != null ? t.getEquipo().getCodigoActivo() + " (" + t.getEquipo().getHostname() + ")" : "Sin equipo vinculado", fLbl, fVal, true);
            agregarFilaFichaPdf(ficha, "Creación / Asignación",
                    formatearFecha(t.getFechaCreacion()) + "  |  " + formatearFecha(t.getFechaAsignacion()), fLbl, fVal, false);
            agregarFilaFichaPdf(ficha, "Primera Respuesta / Resolución",
                    formatearFecha(t.getFechaPrimeraRespuesta()) + "  |  " + formatearFecha(t.getFechaResolucion()), fLbl, fVal, true);
            agregarFilaFichaPdf(ficha, "Límite SLA / Cumplimiento",
                    formatearFecha(t.getFechaLimiteSla()) + "  (" + evaluarTextoSla(t) + ")", fLbl, fVal, false);
            agregarFilaFichaPdf(ficha, "Descripción del Reporte", valorSeguro(t.getDescripcion()), fLbl, fVal, true);
            if (t.getSolucionAplicada() != null && !t.getSolucionAplicada().isBlank()) {
                agregarFilaFichaPdf(ficha, "Solución Técnica Aplicada", t.getSolucionAplicada(), fLbl, fVal, false);
            }
            if (t.getMotivoAnulacion() != null && !t.getMotivoAnulacion().isBlank()) {
                agregarFilaFichaPdf(ficha, "Motivo de Anulación", t.getMotivoAnulacion(), fLbl, fVal, false);
            }
            doc.add(ficha);

            Paragraph pCom = new Paragraph("Historial de Comentarios (" + comentarios.size() + ")", fSec);
            pCom.setSpacingBefore(4f);
            pCom.setSpacingAfter(4f);
            doc.add(pCom);

            if (comentarios.isEmpty()) {
                doc.add(new Paragraph("Sin comentarios registrados.", fVal));
            } else {
                PdfPTable tblCom = new PdfPTable(new float[] { 1.7f, 1.3f, 1.8f, 4.2f });
                tblCom.setWidthPercentage(100);
                tblCom.setHeaderRows(1);
                tblCom.setSpacingAfter(8f);
                com.lowagie.text.Font fH = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8f, Color.WHITE);
                for (String h : List.of("Fecha / Hora", "Tipo", "Autor", "Mensaje")) {
                    PdfPCell ch = new PdfPCell(new Phrase(h, fH));
                    ch.setBackgroundColor(PDF_INDIGO);
                    ch.setPadding(4.5f);
                    ch.setBorderColor(PDF_INDIGO);
                    tblCom.addCell(ch);
                }
                for (int i = 0; i < comentarios.size(); i++) {
                    ComentarioTicket c = comentarios.get(i);
                    Color bg = (i % 2 == 1) ? PDF_BG_ALT : Color.WHITE;
                    agregarCeldaPdf(tblCom, formatearFecha(c.getCreadoEn()), fVal, bg);
                    agregarCeldaPdf(tblCom, Boolean.TRUE.equals(c.getEsInterno()) ? "Interna TI" : "Pública", fVal, bg);
                    agregarCeldaPdf(tblCom, c.getAutor() != null ? c.getAutor().getNombresApellidos() : "-", fVal, bg);
                    agregarCeldaPdf(tblCom, valorSeguro(c.getMensaje()), fVal, bg);
                }
                doc.add(tblCom);
            }

            Paragraph pEv = new Paragraph("Evidencias Adjuntas (" + evidencias.size() + ")", fSec);
            pEv.setSpacingBefore(4f);
            pEv.setSpacingAfter(4f);
            doc.add(pEv);
            if (evidencias.isEmpty()) {
                doc.add(new Paragraph("Sin evidencias adjuntas.", fVal));
            } else {
                for (EvidenciaTicket ev : evidencias) {
                    doc.add(new Paragraph("• " + ev.getNombreOriginal() + " — " + ev.getTipoMime()
                            + " (" + ev.getPesoBytes() + " bytes) — Subido el " + formatearFecha(ev.getSubidoEn()), fVal));
                }
            }

            doc.close();
            return out.toByteArray();
        } catch (Exception ex) {
            throw new IllegalStateException("No se pudo generar el expediente PDF del ticket.", ex);
        }
    }

    private void agregarFilaFichaPdf(
            PdfPTable tabla,
            String etiqueta,
            String valor,
            com.lowagie.text.Font fLbl,
            com.lowagie.text.Font fVal,
            boolean alt) {
        Color bg = alt ? PDF_BG_ALT : Color.WHITE;
        PdfPCell c1 = new PdfPCell(new Phrase(etiqueta, fLbl));
        c1.setBackgroundColor(bg);
        c1.setBorderColor(PDF_BORDER);
        c1.setPadding(5f);
        PdfPCell c2 = new PdfPCell(new Phrase(valor, fVal));
        c2.setBackgroundColor(bg);
        c2.setBorderColor(PDF_BORDER);
        c2.setPadding(5f);
        tabla.addCell(c1);
        tabla.addCell(c2);
    }

    // =========================================================================
    // GENERACIÓN EXCEL (.XLSX) CON APACHE POI
    // =========================================================================

    private byte[] generarExcelTickets(
            List<Ticket> tickets,
            boolean incluirCedula,
            Usuario actor,
            String resumenFiltros) {
        try (XSSFWorkbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            XSSFSheet hoja = wb.createSheet("Tickets");

            List<String> cabeceras = new ArrayList<>();
            cabeceras.add("Código");
            cabeceras.add("Fecha Creación");
            cabeceras.add("Sede");
            cabeceras.add("Área");
            cabeceras.add("Solicitante");
            if (incluirCedula) {
                cabeceras.add("Cédula");
            }
            cabeceras.add("Categoría");
            cabeceras.add("Prioridad Sugerida");
            cabeceras.add("Prioridad Aprobada");
            cabeceras.add("Técnico Asignado");
            cabeceras.add("Estado");
            cabeceras.add("Fecha Resolución");
            cabeceras.add("Cumplimiento SLA");
            cabeceras.add("Equipo Vinculado");
            cabeceras.add("Asunto");

            int numCols = cabeceras.size();
            escribirCabeceraCorporativaExcel(
                    wb, hoja, "Informe Consolidado de Tickets de Soporte TI", actor, resumenFiltros, numCols
            );

            XSSFCellStyle estiloHeader = crearEstiloHeaderExcel(wb);
            XSSFCellStyle estiloPar = crearEstiloDatosExcel(wb, false);
            XSSFCellStyle estiloImpar = crearEstiloDatosExcel(wb, true);

            Row filaHeader = hoja.createRow(4);
            filaHeader.setHeightInPoints(24);
            for (int c = 0; c < numCols; c++) {
                Cell cell = filaHeader.createCell(c);
                cell.setCellValue(cabeceras.get(c));
                cell.setCellStyle(estiloHeader);
            }

            int rowIdx = 5;
            long activos = 0;
            long resueltos = 0;
            long anulados = 0;
            long cumplidosSla = 0;
            long resueltosConSla = 0;

            for (int i = 0; i < tickets.size(); i++) {
                Ticket t = tickets.get(i);
                Row row = hoja.createRow(rowIdx++);
                XSSFCellStyle estilo = (i % 2 == 1) ? estiloImpar : estiloPar;

                if (t.getEstado() == EstadoTicket.ANULADO) {
                    anulados++;
                } else if (t.getEstado() == EstadoTicket.RESUELTO) {
                    resueltos++;
                    if (t.getFechaResolucion() != null && t.getFechaLimiteSla() != null) {
                        resueltosConSla++;
                        if (!t.getFechaResolucion().isAfter(t.getFechaLimiteSla())) {
                            cumplidosSla++;
                        }
                    }
                } else {
                    activos++;
                }

                int col = 0;
                crearCeldaTexto(row, col++, t.getCodigoTicket(), estilo);
                crearCeldaTexto(row, col++, formatearFecha(t.getFechaCreacion()), estilo);
                crearCeldaTexto(row, col++, t.getSede() != null ? t.getSede().getNombre() : "", estilo);
                crearCeldaTexto(row, col++, t.getArea() != null ? t.getArea().getNombre() : "", estilo);
                crearCeldaTexto(row, col++, t.getSolicitante() != null ? t.getSolicitante().getNombresApellidos() : "", estilo);
                if (incluirCedula) {
                    crearCeldaTexto(row, col++, t.getSolicitante() != null ? t.getSolicitante().getCedula() : "", estilo);
                }
                crearCeldaTexto(row, col++, valorSeguro(t.getCategoria()), estilo);
                crearCeldaTexto(row, col++, t.getPrioridadSugerida() != null ? t.getPrioridadSugerida().name() : "", estilo);
                crearCeldaTexto(row, col++, t.getPrioridadAprobada() != null ? t.getPrioridadAprobada().name() : "", estilo);
                crearCeldaTexto(row, col++, t.getTecnicoAsignado() != null ? t.getTecnicoAsignado().getNombresApellidos() : "Sin asignar", estilo);
                crearCeldaTexto(row, col++, formatearEstadoTicket(t.getEstado()), estilo);
                crearCeldaTexto(row, col++, formatearFecha(t.getFechaResolucion()), estilo);
                crearCeldaTexto(row, col++, evaluarTextoSla(t), estilo);
                crearCeldaTexto(row, col++, t.getEquipo() != null ? t.getEquipo().getCodigoActivo() + " (" + t.getEquipo().getHostname() + ")" : "Sin equipo", estilo);
                crearCeldaTexto(row, col, valorSeguro(t.getAsunto()), estilo);
            }

            autoajustarColumnas(hoja, numCols);

            // Segunda hoja: Resumen KPI del reporte exportado
            XSSFSheet hojaKpi = wb.createSheet("Resumen KPI");
            escribirCabeceraCorporativaExcel(wb, hojaKpi, "Resumen de Indicadores del Reporte", actor, resumenFiltros, 2);
            Row hKpi = hojaKpi.createRow(4);
            hKpi.setHeightInPoints(22);
            Cell hc0 = hKpi.createCell(0);
            hc0.setCellValue("Indicador");
            hc0.setCellStyle(estiloHeader);
            Cell hc1 = hKpi.createCell(1);
            hc1.setCellValue("Valor");
            hc1.setCellStyle(estiloHeader);

            String pctSla = resueltosConSla > 0
                    ? String.format(Locale.US, "%.1f%% (%d de %d)", (cumplidosSla * 100.0) / resueltosConSla, cumplidosSla, resueltosConSla)
                    : "Sin cierres con SLA";

            String[][] metricas = {
                { "Total de registros exportados", String.valueOf(tickets.size()) },
                { "Tickets activos", String.valueOf(activos) },
                { "Tickets resueltos", String.valueOf(resueltos) },
                { "Tickets anulados incluidos", String.valueOf(anulados) },
                { "Cumplimiento SLA (sobre resueltos)", pctSla }
            };
            for (int i = 0; i < metricas.length; i++) {
                Row r = hojaKpi.createRow(5 + i);
                XSSFCellStyle st = (i % 2 == 1) ? estiloImpar : estiloPar;
                crearCeldaTexto(r, 0, metricas[i][0], st);
                crearCeldaTexto(r, 1, metricas[i][1], st);
            }
            autoajustarColumnas(hojaKpi, 2);

            wb.write(out);
            return out.toByteArray();
        } catch (IOException ex) {
            throw new IllegalStateException("Error al generar el archivo Excel de tickets.", ex);
        }
    }

    private byte[] generarExcelInventario(
            List<Equipo> equipos,
            Usuario actor,
            String resumenFiltros) {
        try (XSSFWorkbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            XSSFSheet hoja = wb.createSheet("Inventario Equipos");

            String[] cabeceras = {
                "Código Activo", "Hostname", "Sede", "Área", "Serial Placa",
                "Procesador", "RAM", "Almacenamiento", "Sistema Operativo",
                "Dirección IP", "Dirección MAC", "Estado Sincronización", "Última Auditoría"
            };
            int numCols = cabeceras.length;
            escribirCabeceraCorporativaExcel(
                    wb, hoja, "Informe Consolidado de Inventario de Equipos TI", actor, resumenFiltros, numCols
            );

            XSSFCellStyle estiloHeader = crearEstiloHeaderExcel(wb);
            XSSFCellStyle estiloPar = crearEstiloDatosExcel(wb, false);
            XSSFCellStyle estiloImpar = crearEstiloDatosExcel(wb, true);

            Row filaHeader = hoja.createRow(4);
            filaHeader.setHeightInPoints(24);
            for (int c = 0; c < numCols; c++) {
                Cell cell = filaHeader.createCell(c);
                cell.setCellValue(cabeceras[c]);
                cell.setCellStyle(estiloHeader);
            }

            Map<EstadoSincronizacion, Long> conteoEstados = new EnumMap<>(EstadoSincronizacion.class);
            for (EstadoSincronizacion est : EstadoSincronizacion.values()) {
                conteoEstados.put(est, 0L);
            }

            int rowIdx = 5;
            for (int i = 0; i < equipos.size(); i++) {
                Equipo eq = equipos.get(i);
                Row row = hoja.createRow(rowIdx++);
                XSSFCellStyle estilo = (i % 2 == 1) ? estiloImpar : estiloPar;

                if (eq.getEstadoSincronizacion() != null) {
                    conteoEstados.merge(eq.getEstadoSincronizacion(), 1L, Long::sum);
                }

                int col = 0;
                crearCeldaTexto(row, col++, valorSeguro(eq.getCodigoActivo()), estilo);
                crearCeldaTexto(row, col++, valorSeguro(eq.getHostname()), estilo);
                crearCeldaTexto(row, col++, eq.getSede() != null ? eq.getSede().getNombre() : "Sin sede", estilo);
                crearCeldaTexto(row, col++, eq.getArea() != null ? eq.getArea().getNombre() : "Sin área", estilo);
                crearCeldaTexto(row, col++, valorHardware(eq.getSerialPlaca()), estilo);
                crearCeldaTexto(row, col++, valorHardware(eq.getProcesador()), estilo);
                crearCeldaTexto(row, col++, valorHardware(eq.getMemoriaRam()), estilo);
                crearCeldaTexto(row, col++, valorHardware(eq.getAlmacenamiento()), estilo);
                crearCeldaTexto(row, col++, valorHardware(eq.getSistemaOperativo()), estilo);
                crearCeldaTexto(row, col++, valorHardware(eq.getDireccionIp()), estilo);
                crearCeldaTexto(row, col++, valorHardware(eq.getDireccionMac()), estilo);
                crearCeldaTexto(row, col++, formatearEstadoSync(eq.getEstadoSincronizacion()), estilo);
                crearCeldaTexto(row, col, formatearFecha(eq.getUltimaAuditoria()), estilo);
            }

            autoajustarColumnas(hoja, numCols);

            // Segunda hoja: Resumen de estados de sincronización
            XSSFSheet hojaResumen = wb.createSheet("Resumen Estados");
            escribirCabeceraCorporativaExcel(wb, hojaResumen, "Resumen de Inventario por Estado", actor, resumenFiltros, 2);
            Row hRes = hojaResumen.createRow(4);
            hRes.setHeightInPoints(22);
            Cell rc0 = hRes.createCell(0);
            rc0.setCellValue("Estado de Sincronización");
            rc0.setCellStyle(estiloHeader);
            Cell rc1 = hRes.createCell(1);
            rc1.setCellValue("Cantidad de Equipos");
            rc1.setCellStyle(estiloHeader);

            int rIdx = 5;
            Row rTotal = hojaResumen.createRow(rIdx++);
            crearCeldaTexto(rTotal, 0, "Total de equipos exportados", estiloPar);
            crearCeldaTexto(rTotal, 1, String.valueOf(equipos.size()), estiloPar);

            for (EstadoSincronizacion est : EstadoSincronizacion.values()) {
                Row r = hojaResumen.createRow(rIdx);
                XSSFCellStyle st = ((rIdx - 5) % 2 == 1) ? estiloImpar : estiloPar;
                crearCeldaTexto(r, 0, formatearEstadoSync(est), st);
                crearCeldaTexto(r, 1, String.valueOf(conteoEstados.get(est)), st);
                rIdx++;
            }
            autoajustarColumnas(hojaResumen, 2);

            wb.write(out);
            return out.toByteArray();
        } catch (IOException ex) {
            throw new IllegalStateException("Error al generar el archivo Excel de inventario.", ex);
        }
    }

    private void escribirCabeceraCorporativaExcel(
            XSSFWorkbook wb,
            XSSFSheet hoja,
            String subtitulo,
            Usuario actor,
            String resumenFiltros,
            int numCols) {

        XSSFCellStyle estiloTitulo = wb.createCellStyle();
        estiloTitulo.setFillForegroundColor(new XSSFColor(POI_INDIGO, null));
        estiloTitulo.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        estiloTitulo.setAlignment(HorizontalAlignment.LEFT);
        estiloTitulo.setVerticalAlignment(VerticalAlignment.CENTER);
        XSSFFont fontTitulo = wb.createFont();
        fontTitulo.setBold(true);
        fontTitulo.setFontHeightInPoints((short) 13);
        fontTitulo.setColor(new XSSFColor(new byte[] { (byte) 0xFF, (byte) 0xFF, (byte) 0xFF }, null));
        estiloTitulo.setFont(fontTitulo);

        XSSFCellStyle estiloSub = wb.createCellStyle();
        estiloSub.setFillForegroundColor(new XSSFColor(POI_CYAN, null));
        estiloSub.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        estiloSub.setVerticalAlignment(VerticalAlignment.CENTER);
        XSSFFont fontSub = wb.createFont();
        fontSub.setBold(true);
        fontSub.setFontHeightInPoints((short) 10);
        fontSub.setColor(new XSSFColor(new byte[] { (byte) 0xFF, (byte) 0xFF, (byte) 0xFF }, null));
        estiloSub.setFont(fontSub);

        XSSFCellStyle estiloMeta = wb.createCellStyle();
        estiloMeta.setFillForegroundColor(new XSSFColor(POI_META_BG, null));
        estiloMeta.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        XSSFFont fontMeta = wb.createFont();
        fontMeta.setFontHeightInPoints((short) 9);
        estiloMeta.setFont(fontMeta);

        Row r0 = hoja.createRow(0);
        r0.setHeightInPoints(26);
        Cell c0 = r0.createCell(0);
        c0.setCellValue(TITULO_EMPRESA);
        c0.setCellStyle(estiloTitulo);

        Row r1 = hoja.createRow(1);
        r1.setHeightInPoints(20);
        Cell c1 = r1.createCell(0);
        c1.setCellValue(subtitulo);
        c1.setCellStyle(estiloSub);

        Row r2 = hoja.createRow(2);
        r2.setHeightInPoints(18);
        Cell c2 = r2.createCell(0);
        c2.setCellValue("Generado el: " + LocalDateTime.now().format(FMT_FECHA_HORA)
                + "  |  Exportado por: " + actor.getNombresApellidos() + " (" + actor.getUsuarioRed() + ")"
                + "  |  Filtros: " + resumenFiltros);
        c2.setCellStyle(estiloMeta);

        if (numCols > 1) {
            hoja.addMergedRegion(new CellRangeAddress(0, 0, 0, numCols - 1));
            hoja.addMergedRegion(new CellRangeAddress(1, 1, 0, numCols - 1));
            hoja.addMergedRegion(new CellRangeAddress(2, 2, 0, numCols - 1));
        }
    }

    private XSSFCellStyle crearEstiloHeaderExcel(XSSFWorkbook wb) {
        XSSFCellStyle style = wb.createCellStyle();
        style.setFillForegroundColor(new XSSFColor(POI_INDIGO, null));
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setAlignment(HorizontalAlignment.LEFT);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        style.setBorderBottom(BorderStyle.THIN);
        XSSFFont font = wb.createFont();
        font.setBold(true);
        font.setFontHeightInPoints((short) 10);
        font.setColor(new XSSFColor(new byte[] { (byte) 0xFF, (byte) 0xFF, (byte) 0xFF }, null));
        style.setFont(font);
        return style;
    }

    private XSSFCellStyle crearEstiloDatosExcel(XSSFWorkbook wb, boolean alterno) {
        XSSFCellStyle style = wb.createCellStyle();
        if (alterno) {
            style.setFillForegroundColor(new XSSFColor(POI_BG_ALT, null));
            style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        }
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        style.setBorderBottom(BorderStyle.HAIR);
        XSSFFont font = wb.createFont();
        font.setFontHeightInPoints((short) 9);
        style.setFont(font);
        return style;
    }

    private void crearCeldaTexto(Row row, int col, String valor, XSSFCellStyle style) {
        Cell cell = row.createCell(col);
        cell.setCellValue(valor != null ? valor : "");
        cell.setCellStyle(style);
    }

    private void autoajustarColumnas(XSSFSheet hoja, int numCols) {
        for (int c = 0; c < numCols; c++) {
            hoja.autoSizeColumn(c);
            int anchoActual = hoja.getColumnWidth(c);
            int anchoAjustado = Math.min(13000, Math.max(3000, anchoActual + 600));
            hoja.setColumnWidth(c, anchoAjustado);
        }
    }

    // =========================================================================
    // GENERACIÓN PDF CORPORATIVO HORIZONTAL (OPENPDF)
    // =========================================================================

    private byte[] generarPdfTickets(
            List<Ticket> tickets,
            boolean incluirCedula,
            Usuario actor,
            String resumenFiltros) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4.rotate(), 24, 24, 24, 34);
            PdfWriter writer = PdfWriter.getInstance(doc, out);
            writer.setPageEvent(new PieDePaginaPdfEvent());
            doc.open();

            agregarEncabezadoPdf(doc, "Informe Corporativo de Tickets de Soporte TI", actor, resumenFiltros, tickets.size());

            List<String> cols = new ArrayList<>();
            cols.add("Código");
            cols.add("Fecha");
            cols.add("Sede / Área");
            cols.add(incluirCedula ? "Solicitante / Cédula" : "Solicitante");
            cols.add("Categoría");
            cols.add("Prio. Sug / Apr");
            cols.add("Técnico");
            cols.add("Estado");
            cols.add("Resolución / SLA");
            cols.add("Equipo");
            cols.add("Asunto");

            PdfPTable tabla = new PdfPTable(cols.size());
            tabla.setWidthPercentage(100);
            tabla.setHeaderRows(1);
            tabla.setWidths(new float[] { 6.5f, 8.5f, 11.5f, 11f, 9f, 8.5f, 9f, 7.5f, 9.5f, 7f, 12f });

            com.lowagie.text.Font fontHeader = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 7.5f, Color.WHITE);
            com.lowagie.text.Font fontCell = FontFactory.getFont(FontFactory.HELVETICA, 7.2f, Color.DARK_GRAY);

            for (String col : cols) {
                PdfPCell cell = new PdfPCell(new Phrase(col, fontHeader));
                cell.setBackgroundColor(PDF_INDIGO);
                cell.setPadding(5);
                cell.setBorderColor(PDF_INDIGO);
                tabla.addCell(cell);
            }

            if (tickets.isEmpty()) {
                PdfPCell empty = new PdfPCell(new Phrase("No se encontraron tickets con los filtros seleccionados.", fontCell));
                empty.setColspan(cols.size());
                empty.setHorizontalAlignment(Element.ALIGN_CENTER);
                empty.setPadding(12);
                tabla.addCell(empty);
            } else {
                for (int i = 0; i < tickets.size(); i++) {
                    Ticket t = tickets.get(i);
                    Color bg = (i % 2 == 1) ? PDF_BG_ALT : Color.WHITE;

                    String sedeArea = (t.getSede() != null ? t.getSede().getNombre() : "")
                            + "\n" + (t.getArea() != null ? t.getArea().getNombre() : "");
                    String solTxt = t.getSolicitante() != null ? t.getSolicitante().getNombresApellidos() : "";
                    if (incluirCedula && t.getSolicitante() != null && t.getSolicitante().getCedula() != null) {
                        solTxt += "\nCC: " + t.getSolicitante().getCedula();
                    }
                    String prios = (t.getPrioridadSugerida() != null ? t.getPrioridadSugerida().name() : "-")
                            + " / " + (t.getPrioridadAprobada() != null ? t.getPrioridadAprobada().name() : "-");
                    String resolSla = (t.getFechaResolucion() != null ? formatearFecha(t.getFechaResolucion()) : "Pendiente")
                            + "\n" + evaluarTextoSla(t);
                    String equipoTxt = t.getEquipo() != null ? t.getEquipo().getCodigoActivo() : "-";

                    agregarCeldaPdf(tabla, valorSeguro(t.getCodigoTicket()), fontCell, bg);
                    agregarCeldaPdf(tabla, formatearFecha(t.getFechaCreacion()), fontCell, bg);
                    agregarCeldaPdf(tabla, sedeArea, fontCell, bg);
                    agregarCeldaPdf(tabla, solTxt, fontCell, bg);
                    agregarCeldaPdf(tabla, valorSeguro(t.getCategoria()), fontCell, bg);
                    agregarCeldaPdf(tabla, prios, fontCell, bg);
                    agregarCeldaPdf(tabla, t.getTecnicoAsignado() != null ? t.getTecnicoAsignado().getNombresApellidos() : "Sin asignar", fontCell, bg);
                    agregarCeldaPdf(tabla, formatearEstadoTicket(t.getEstado()), fontCell, bg);
                    agregarCeldaPdf(tabla, resolSla, fontCell, bg);
                    agregarCeldaPdf(tabla, equipoTxt, fontCell, bg);
                    agregarCeldaPdf(tabla, valorSeguro(t.getAsunto()), fontCell, bg);
                }
            }

            doc.add(tabla);
            doc.close();
            return out.toByteArray();
        } catch (Exception ex) {
            throw new IllegalStateException("Error al generar el archivo PDF de tickets.", ex);
        }
    }

    private byte[] generarPdfInventario(
            List<Equipo> equipos,
            Usuario actor,
            String resumenFiltros) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4.rotate(), 24, 24, 24, 34);
            PdfWriter writer = PdfWriter.getInstance(doc, out);
            writer.setPageEvent(new PieDePaginaPdfEvent());
            doc.open();

            agregarEncabezadoPdf(doc, "Informe Corporativo de Inventario de Equipos TI", actor, resumenFiltros, equipos.size());

            String[] cols = {
                "Código", "Hostname", "Sede / Área", "Serial Placa",
                "Procesador", "RAM", "Almacenamiento", "Sistema Operativo",
                "IP / MAC", "Estado", "Últ. Auditoría"
            };
            PdfPTable tabla = new PdfPTable(cols.length);
            tabla.setWidthPercentage(100);
            tabla.setHeaderRows(1);
            tabla.setWidths(new float[] { 6.5f, 8.5f, 11f, 8f, 11.5f, 8f, 12f, 10f, 9.5f, 7.5f, 7.5f });

            com.lowagie.text.Font fontHeader = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 7.3f, Color.WHITE);
            com.lowagie.text.Font fontCell = FontFactory.getFont(FontFactory.HELVETICA, 7.0f, Color.DARK_GRAY);

            for (String col : cols) {
                PdfPCell cell = new PdfPCell(new Phrase(col, fontHeader));
                cell.setBackgroundColor(PDF_INDIGO);
                cell.setPadding(5);
                cell.setBorderColor(PDF_INDIGO);
                tabla.addCell(cell);
            }

            if (equipos.isEmpty()) {
                PdfPCell empty = new PdfPCell(new Phrase("No se encontraron equipos con los filtros seleccionados.", fontCell));
                empty.setColspan(cols.length);
                empty.setHorizontalAlignment(Element.ALIGN_CENTER);
                empty.setPadding(12);
                tabla.addCell(empty);
            } else {
                for (int i = 0; i < equipos.size(); i++) {
                    Equipo eq = equipos.get(i);
                    Color bg = (i % 2 == 1) ? PDF_BG_ALT : Color.WHITE;

                    String sedeArea = (eq.getSede() != null ? eq.getSede().getNombre() : "Sin sede")
                            + "\n" + (eq.getArea() != null ? eq.getArea().getNombre() : "Sin área");
                    String ipMac = valorHardware(eq.getDireccionIp()) + "\n" + valorHardware(eq.getDireccionMac());

                    agregarCeldaPdf(tabla, valorSeguro(eq.getCodigoActivo()), fontCell, bg);
                    agregarCeldaPdf(tabla, valorSeguro(eq.getHostname()), fontCell, bg);
                    agregarCeldaPdf(tabla, sedeArea, fontCell, bg);
                    agregarCeldaPdf(tabla, valorHardware(eq.getSerialPlaca()), fontCell, bg);
                    agregarCeldaPdf(tabla, valorHardware(eq.getProcesador()), fontCell, bg);
                    agregarCeldaPdf(tabla, valorHardware(eq.getMemoriaRam()), fontCell, bg);
                    agregarCeldaPdf(tabla, valorHardware(eq.getAlmacenamiento()), fontCell, bg);
                    agregarCeldaPdf(tabla, valorHardware(eq.getSistemaOperativo()), fontCell, bg);
                    agregarCeldaPdf(tabla, ipMac, fontCell, bg);
                    agregarCeldaPdf(tabla, formatearEstadoSync(eq.getEstadoSincronizacion()), fontCell, bg);
                    agregarCeldaPdf(tabla, formatearFecha(eq.getUltimaAuditoria()), fontCell, bg);
                }
            }

            doc.add(tabla);
            doc.close();
            return out.toByteArray();
        } catch (Exception ex) {
            throw new IllegalStateException("Error al generar el archivo PDF de inventario.", ex);
        }
    }

    private void agregarEncabezadoPdf(
            Document doc,
            String tituloReporte,
            Usuario actor,
            String resumenFiltros,
            int totalRegistros) throws Exception {

        PdfPTable header = new PdfPTable(2);
        header.setWidthPercentage(100);
        header.setWidths(new float[] { 20f, 80f });
        header.setSpacingAfter(10f);

        PdfPCell cellLogo = new PdfPCell();
        cellLogo.setBorder(Rectangle.BOTTOM);
        cellLogo.setBorderColor(PDF_INDIGO);
        cellLogo.setBorderWidthBottom(2f);
        cellLogo.setPaddingBottom(8f);
        cellLogo.setVerticalAlignment(Element.ALIGN_MIDDLE);
        byte[] logoBytes = cargarLogoInstitucional();
        if (logoBytes != null) {
            Image logo = Image.getInstance(logoBytes);
            logo.scaleToFit(120, 40);
            cellLogo.addElement(logo);
        }
        header.addCell(cellLogo);

        PdfPCell cellInfo = new PdfPCell();
        cellInfo.setBorder(Rectangle.BOTTOM);
        cellInfo.setBorderColor(PDF_INDIGO);
        cellInfo.setBorderWidthBottom(2f);
        cellInfo.setPaddingBottom(8f);
        cellInfo.setVerticalAlignment(Element.ALIGN_MIDDLE);

        com.lowagie.text.Font fEmp = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 13, PDF_INDIGO);
        com.lowagie.text.Font fSub = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, new Color(0x00, 0x95, 0xD9));
        com.lowagie.text.Font fMeta = FontFactory.getFont(FontFactory.HELVETICA, 8, PDF_MUTED);

        Paragraph p1 = new Paragraph(TITULO_EMPRESA, fEmp);
        Paragraph p2 = new Paragraph(tituloReporte, fSub);
        Paragraph p3 = new Paragraph(
                "Generado: " + LocalDateTime.now().format(FMT_FECHA_HORA)
                        + "  |  Usuario: " + actor.getNombresApellidos() + " (" + actor.getUsuarioRed() + ")"
                        + "  |  Registros: " + totalRegistros,
                fMeta
        );
        Paragraph p4 = new Paragraph("Filtros aplicados: " + resumenFiltros, fMeta);

        cellInfo.addElement(p1);
        cellInfo.addElement(p2);
        cellInfo.addElement(p3);
        cellInfo.addElement(p4);
        header.addCell(cellInfo);

        doc.add(header);
    }

    private void agregarCeldaPdf(PdfPTable tabla, String texto, com.lowagie.text.Font font, Color bg) {
        PdfPCell cell = new PdfPCell(new Phrase(texto != null ? texto : "", font));
        cell.setBackgroundColor(bg);
        cell.setPadding(4.5f);
        cell.setBorderColor(PDF_BORDER);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        tabla.addCell(cell);
    }

    private byte[] cargarLogoInstitucional() {
        ClassPathResource res = new ClassPathResource("static/img/logo-netcom.png");
        if (!res.exists()) {
            return null;
        }
        try (InputStream is = res.getInputStream()) {
            return is.readAllBytes();
        } catch (IOException ex) {
            return null;
        }
    }

    /**
     * Numeración corporativa "Página X de Y" en cada hoja del PDF.
     */
    private static final class PieDePaginaPdfEvent extends PdfPageEventHelper {
        private PdfTemplate totalPaginasTemplate;
        private BaseFont baseFont;

        @Override
        public void onOpenDocument(PdfWriter writer, Document document) {
            totalPaginasTemplate = writer.getDirectContent().createTemplate(30, 14);
            try {
                baseFont = BaseFont.createFont(BaseFont.HELVETICA, BaseFont.WINANSI, BaseFont.NOT_EMBEDDED);
            } catch (Exception ignored) {
                baseFont = null;
            }
        }

        @Override
        public void onEndPage(PdfWriter writer, Document document) {
            if (baseFont == null) {
                return;
            }
            PdfContentByte cb = writer.getDirectContent();
            String izquierda = "Valforyen — NETCOM Ingeniería S.A.S. (Clínica Girón) | Documento oficial generado por el sistema";
            String derecha = "Página " + writer.getPageNumber() + " de ";

            float y = document.bottom() - 16;
            cb.saveState();
            cb.setColorFill(PDF_MUTED);
            cb.beginText();
            cb.setFontAndSize(baseFont, 7.5f);
            cb.showTextAligned(Element.ALIGN_LEFT, izquierda, document.left(), y, 0);
            float xDer = document.right() - 24;
            cb.showTextAligned(Element.ALIGN_RIGHT, derecha, xDer, y, 0);
            cb.endText();
            cb.addTemplate(totalPaginasTemplate, xDer + 2, y);
            cb.restoreState();
        }

        @Override
        public void onCloseDocument(PdfWriter writer, Document document) {
            if (baseFont == null) {
                return;
            }
            ColumnText.showTextAligned(
                    totalPaginasTemplate,
                    Element.ALIGN_LEFT,
                    new Phrase(String.valueOf(writer.getPageNumber() - 1), FontFactory.getFont(FontFactory.HELVETICA, 7.5f, PDF_MUTED)),
                    0,
                    0,
                    0
            );
        }
    }

    // =========================================================================
    // CONSULTAS Y UTILIDADES
    // =========================================================================

    private List<Ticket> consultarTickets(
            LocalDate fechaInicio,
            LocalDate fechaFin,
            Long sedeId,
            Long areaId,
            EstadoTicket estado,
            PrioridadTicket prioridad,
            Long tecnicoId,
            boolean incluirAnulados,
            String categoria,
            String cargo,
            String codigoEquipo) {
        LocalDateTime desde = fechaInicio != null ? fechaInicio.atStartOfDay() : null;
        LocalDateTime hasta = fechaFin != null ? fechaFin.atTime(LocalTime.MAX) : null;
        boolean mostrarAnulados = incluirAnulados || estado == EstadoTicket.ANULADO;
        String filtroCat = (categoria == null || categoria.isBlank()) ? null : categoria.trim();
        String filtroCargo = (cargo == null || cargo.isBlank()) ? null : cargo.trim();
        String filtroEq = (codigoEquipo == null || codigoEquipo.isBlank()) ? null : codigoEquipo.trim();
        return ticketRepository.buscarParaExportacion(
                desde, hasta, sedeId, areaId, estado, mostrarAnulados, EstadoTicket.ANULADO,
                prioridad, tecnicoId, filtroCat, filtroCargo, filtroEq
        );
    }

    private Usuario exigirPersonalTi(String usuarioRed) {
        Usuario actor = usuarioRepository.findByUsuarioRedIgnoreCase(usuarioRed)
                .orElseThrow(() -> new AccessDeniedException("Usuario no autorizado."));
        if (actor.getRol() != RolUsuario.ADMINISTRADOR_TI && actor.getRol() != RolUsuario.INGENIERO_SOPORTE) {
            throw new AccessDeniedException("Solo el personal de Soporte TI puede exportar reportes.");
        }
        return actor;
    }

    private String normalizarFormato(String formato) {
        if (formato != null && formato.trim().equalsIgnoreCase("PDF")) {
            return "PDF";
        }
        return "XLSX";
    }

    private String construirResumenFiltrosTickets(
            LocalDate fechaInicio,
            LocalDate fechaFin,
            Long sedeId,
            Long areaId,
            EstadoTicket estado,
            PrioridadTicket prioridad,
            Long tecnicoId,
            boolean incluirAnulados,
            String categoria,
            String cargo,
            String codigoEquipo) {
        List<String> partes = new ArrayList<>();
        if (fechaInicio != null || fechaFin != null) {
            partes.add("Fechas: " + (fechaInicio != null ? fechaInicio : "Inicio")
                    + " a " + (fechaFin != null ? fechaFin : "Hoy"));
        }
        if (sedeId != null) {
            sedeRepository.findById(sedeId).ifPresent(s -> partes.add("Sede: " + s.getNombre()));
        }
        if (areaId != null) {
            areaRepository.findById(areaId).ifPresent(a -> partes.add("Área: " + a.getNombre()));
        }
        if (categoria != null && !categoria.isBlank()) {
            partes.add("Categoría: " + categoria.trim());
        }
        if (cargo != null && !cargo.isBlank()) {
            partes.add("Cargo: " + cargo.trim());
        }
        if (codigoEquipo != null && !codigoEquipo.isBlank()) {
            partes.add("Equipo: " + codigoEquipo.trim());
        }
        if (estado != null) {
            partes.add("Estado: " + formatearEstadoTicket(estado));
        }
        if (prioridad != null) {
            partes.add("Prioridad: " + prioridad.name());
        }
        if (tecnicoId != null) {
            usuarioRepository.findById(tecnicoId).ifPresent(u -> partes.add("Técnico: " + u.getNombresApellidos()));
        }
        partes.add(incluirAnulados ? "Incluye anulados" : "Sin anulados");
        return partes.isEmpty() ? "Sin filtros (todos)" : String.join(" | ", partes);
    }

    private String construirResumenFiltrosInventario(Long sedeId, Long areaId, EstadoSincronizacion estado) {
        List<String> partes = new ArrayList<>();
        if (sedeId != null) {
            sedeRepository.findById(sedeId).ifPresent(s -> partes.add("Sede: " + s.getNombre()));
        }
        if (areaId != null) {
            areaRepository.findById(areaId).ifPresent(a -> partes.add("Área: " + a.getNombre()));
        }
        if (estado != null) {
            partes.add("Estado: " + formatearEstadoSync(estado));
        }
        return partes.isEmpty() ? "Todas las sedes y estados" : String.join(" | ", partes);
    }

    private String evaluarTextoSla(Ticket t) {
        if (t.getEstado() == EstadoTicket.ANULADO) {
            return "N/A (Anulado)";
        }
        if (t.getFechaLimiteSla() == null) {
            return "Sin SLA";
        }
        if (t.getEstado() == EstadoTicket.RESUELTO) {
            if (t.getFechaResolucion() == null) {
                return "Resuelto";
            }
            return !t.getFechaResolucion().isAfter(t.getFechaLimiteSla()) ? "Cumplido" : "Incumplido";
        }
        return LocalDateTime.now().isAfter(t.getFechaLimiteSla()) ? "Vencido" : "En curso";
    }

    private String formatearEstadoTicket(EstadoTicket est) {
        if (est == null) {
            return "";
        }
        return switch (est) {
            case ABIERTO -> "Abierto";
            case EN_PROCESO -> "En Proceso";
            case PENDIENTE_INFORMACION -> "Pendiente de Información";
            case RESUELTO -> "Resuelto";
            case REABIERTO -> "Reabierto";
            case ANULADO -> "Anulado";
        };
    }

    private String formatearEstadoSync(EstadoSincronizacion est) {
        if (est == null) {
            return "";
        }
        return switch (est) {
            case SINCRONIZADO_AL_DIA -> "Sincronizado al día";
            case AUDITORIA_PENDIENTE -> "Auditoría pendiente";
            case SIN_COMUNICACION -> "Sin comunicación";
            case AUDITORIA_CON_ERROR -> "Auditoría con error";
            case INTERRUPCION_REPORTADA -> "Interrupción reportada";
        };
    }

    private String formatearFecha(LocalDateTime dt) {
        return dt != null ? dt.format(FMT_FECHA_HORA) : "-";
    }

    private String valorSeguro(String s) {
        return s != null ? s : "";
    }

    private String valorHardware(String s) {
        return (s != null && !s.isBlank()) ? s : "NO DISPONIBLE";
    }
}
