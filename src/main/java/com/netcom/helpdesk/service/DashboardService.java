package com.netcom.helpdesk.service;

import com.netcom.helpdesk.entity.Equipo;
import com.netcom.helpdesk.entity.EstadoSincronizacion;
import com.netcom.helpdesk.entity.EstadoTicket;
import com.netcom.helpdesk.entity.PrioridadTicket;
import com.netcom.helpdesk.entity.Ticket;
import com.netcom.helpdesk.entity.Usuario;
import com.netcom.helpdesk.repository.EquipoRepository;
import com.netcom.helpdesk.repository.EvidenciaTicketRepository;
import com.netcom.helpdesk.repository.HistorialCambioEquipoRepository;
import com.netcom.helpdesk.repository.TicketRepository;
import com.netcom.helpdesk.service.TicketService.SlaEstadoInfo;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DashboardService {

    private static final double CAPACIDAD_MAX_EVIDENCIAS_MB = 500.0;

    private final TicketRepository ticketRepository;
    private final EquipoRepository equipoRepository;
    private final EvidenciaTicketRepository evidenciaRepository;
    private final HistorialCambioEquipoRepository historialCambioRepository;
    private final TicketService ticketService;

    public DashboardService(
            TicketRepository ticketRepository,
            EquipoRepository equipoRepository,
            EvidenciaTicketRepository evidenciaRepository,
            HistorialCambioEquipoRepository historialCambioRepository,
            TicketService ticketService) {
        this.ticketRepository = ticketRepository;
        this.equipoRepository = equipoRepository;
        this.evidenciaRepository = evidenciaRepository;
        this.historialCambioRepository = historialCambioRepository;
        this.ticketService = ticketService;
    }

    public record BarraDistribucionDto(
            String etiqueta,
            long cantidad,
            int porcentaje,
            String estiloBarra
    ) {
    }

    public record CargaTecnicoDto(
            String nombreCompleto,
            String usuarioRed,
            long asignados,
            long activos,
            long resueltos,
            String cumplimientoSlaTexto
    ) {
    }

    public record ResumenInventarioDashboardDto(
            long totalEquipos,
            long sincronizadosAlDia,
            long auditoriaPendiente,
            long sinComunicacion,
            long auditoriaConError,
            long interrupcionReportada,
            long equiposConCambiosRecientes
    ) {
    }

    public record ComparativoMensualDto(
            String mesEtiqueta,
            long abiertos,
            long enProceso,
            long resueltos,
            int pctAbiertos,
            int pctEnProceso,
            int pctResueltos
    ) {
    }

    public record DashboardKpiDto(
            long totalTicketsPeriodo,
            long ticketsActivos,
            long ticketsResueltos,
            long ticketsAnulados,
            long ticketsReabiertos,
            String porcentajeReaperturaTexto,
            boolean tieneDatosSla,
            double porcentajeCumplimientoSla,
            String porcentajeCumplimientoSlaTexto,
            long cumplidosSla,
            long totalResueltosConSla,
            long activosEnRiesgo,
            long activosVencidos,
            String tiempoPromedioResolucion,
            String tiempoPromedioAsignacion,
            String tiempoPromedioPrimeraRespuesta,
            long totalArchivosEvidencia,
            String almacenamientoMbTexto,
            int porcentajeAlmacenamiento,
            List<BarraDistribucionDto> porEstado,
            List<BarraDistribucionDto> porPrioridad,
            List<BarraDistribucionDto> porCategoria,
            List<BarraDistribucionDto> porSede,
            List<BarraDistribucionDto> topAreas,
            List<BarraDistribucionDto> topEquipos,
            List<ComparativoMensualDto> comparativoMensual,
            List<CargaTecnicoDto> cargaPorTecnico,
            ResumenInventarioDashboardDto inventario
    ) {
    }

    @Transactional(readOnly = true)
    public DashboardKpiDto generarIndicadores(LocalDate fechaInicio, LocalDate fechaFin, Long sedeId) {
        LocalDateTime desde = fechaInicio != null ? fechaInicio.atStartOfDay() : null;
        LocalDateTime hasta = fechaFin != null ? fechaFin.atTime(LocalTime.MAX) : null;

        List<Ticket> todosPeriodo = ticketRepository.buscarParaDashboard(desde, hasta, sedeId);

        long totalAnulados = 0;
        List<Ticket> validos = new ArrayList<>();
        for (Ticket t : todosPeriodo) {
            if (t.getEstado() == EstadoTicket.ANULADO) {
                totalAnulados++;
            } else {
                validos.add(t);
            }
        }

        long totalTickets = validos.size();
        long activos = 0;
        long resueltos = 0;
        long reabiertos = 0;
        long cumplidosSla = 0;
        long totalResueltosConSla = 0;
        long activosEnRiesgo = 0;
        long activosVencidos = 0;

        long sumaMinutosResolucion = 0;
        long conteoResolucion = 0;
        long sumaMinutosAsignacion = 0;
        long conteoAsignacion = 0;
        long sumaMinutosPrimeraResp = 0;
        long conteoPrimeraResp = 0;

        Map<YearMonth, long[]> mapaMensual = new TreeMap<>();

        Map<PrioridadTicket, Integer> umbralesSla = ticketService.obtenerMapaUmbralAlertaSla();
        LocalDateTime ahora = LocalDateTime.now();

        Map<EstadoTicket, Long> conteoEstado = new EnumMap<>(EstadoTicket.class);
        for (EstadoTicket e : EstadoTicket.values()) {
            conteoEstado.put(e, 0L);
        }
        for (Ticket t : todosPeriodo) {
            conteoEstado.merge(t.getEstado(), 1L, Long::sum);
        }

        Map<PrioridadTicket, Long> conteoPrioridad = new EnumMap<>(PrioridadTicket.class);
        for (PrioridadTicket p : PrioridadTicket.values()) {
            conteoPrioridad.put(p, 0L);
        }

        Map<String, Long> conteoCategoria = new LinkedHashMap<>();
        Map<String, Long> conteoSede = new LinkedHashMap<>();
        Map<String, Long> conteoArea = new LinkedHashMap<>();
        Map<String, Long> conteoEquipo = new LinkedHashMap<>();
        Map<Long, AcumuladorTecnico> mapaTecnicos = new LinkedHashMap<>();

        for (Ticket t : validos) {
            EstadoTicket est = t.getEstado();
            if (TicketService.ESTADOS_ACTIVOS.contains(est)) {
                activos++;
                SlaEstadoInfo slaInfo = ticketService.calcularEstadoSla(t, umbralesSla, ahora);
                if ("RIESGO".equals(slaInfo.codigo())) {
                    activosEnRiesgo++;
                } else if ("VENCIDO".equals(slaInfo.codigo())) {
                    activosVencidos++;
                }
            }
            if (est == EstadoTicket.RESUELTO) {
                resueltos++;
                if (t.getFechaCreacion() != null && t.getFechaResolucion() != null) {
                    long mins = Math.max(0L, Duration.between(t.getFechaCreacion(), t.getFechaResolucion()).toMinutes());
                    sumaMinutosResolucion += mins;
                    conteoResolucion++;
                }
                if (t.getFechaResolucion() != null && t.getFechaLimiteSla() != null) {
                    totalResueltosConSla++;
                    if (!t.getFechaResolucion().isAfter(t.getFechaLimiteSla())) {
                        cumplidosSla++;
                    }
                }
            }
            if (est == EstadoTicket.REABIERTO) {
                reabiertos++;
            }
            if (t.getFechaCreacion() != null && t.getFechaAsignacion() != null) {
                long minsAsig = Math.max(0L, Duration.between(t.getFechaCreacion(), t.getFechaAsignacion()).toMinutes());
                sumaMinutosAsignacion += minsAsig;
                conteoAsignacion++;
            }
            if (t.getFechaCreacion() != null && t.getFechaPrimeraRespuesta() != null) {
                long minsResp = Math.max(0L, Duration.between(t.getFechaCreacion(), t.getFechaPrimeraRespuesta()).toMinutes());
                sumaMinutosPrimeraResp += minsResp;
                conteoPrimeraResp++;
            }
            if (t.getFechaCreacion() != null) {
                YearMonth ym = YearMonth.from(t.getFechaCreacion());
                long[] buckets = mapaMensual.computeIfAbsent(ym, k -> new long[3]);
                if (est == EstadoTicket.ABIERTO || est == EstadoTicket.REABIERTO) {
                    buckets[0]++;
                } else if (est == EstadoTicket.EN_PROCESO || est == EstadoTicket.PENDIENTE_INFORMACION) {
                    buckets[1]++;
                } else if (est == EstadoTicket.RESUELTO) {
                    buckets[2]++;
                }
            }

            if (t.getPrioridadAprobada() != null) {
                conteoPrioridad.merge(t.getPrioridadAprobada(), 1L, Long::sum);
            }

            String cat = (t.getCategoria() != null && !t.getCategoria().isBlank()) ? t.getCategoria() : "Sin categoría";
            conteoCategoria.merge(cat, 1L, Long::sum);

            String sedeNom = t.getSede() != null ? t.getSede().getNombre() : "Sin sede";
            conteoSede.merge(sedeNom, 1L, Long::sum);

            String areaNom = t.getArea() != null ? t.getArea().getNombre() : "Sin área";
            conteoArea.merge(areaNom, 1L, Long::sum);

            if (t.getEquipo() != null) {
                String eqLabel = t.getEquipo().getCodigoActivo() + " (" + t.getEquipo().getHostname() + ")";
                conteoEquipo.merge(eqLabel, 1L, Long::sum);
            }

            Usuario tec = t.getTecnicoAsignado();
            if (tec != null) {
                AcumuladorTecnico acc = mapaTecnicos.computeIfAbsent(
                        tec.getId(),
                        k -> new AcumuladorTecnico(tec.getNombresApellidos(), tec.getUsuarioRed())
                );
                acc.asignados++;
                if (TicketService.ESTADOS_ACTIVOS.contains(est)) {
                    acc.activos++;
                } else if (est == EstadoTicket.RESUELTO) {
                    acc.resueltos++;
                    if (t.getFechaResolucion() != null && t.getFechaLimiteSla() != null) {
                        acc.resueltosConSla++;
                        if (!t.getFechaResolucion().isAfter(t.getFechaLimiteSla())) {
                            acc.cumplidosSla++;
                        }
                    }
                }
            }
        }

        boolean tieneDatosSla = totalResueltosConSla > 0;
        double pctSla = tieneDatosSla
                ? Math.round((cumplidosSla * 1000.0) / totalResueltosConSla) / 10.0
                : 0.0;
        String pctSlaTexto = tieneDatosSla ? String.format(Locale.US, "%.1f%%", pctSla) : "Sin cierres";

        double pctReapertura = totalTickets > 0
                ? Math.round((reabiertos * 1000.0) / totalTickets) / 10.0
                : 0.0;
        String pctReaperturaTexto = String.format(Locale.US, "%.1f%%", pctReapertura);

        String tiempoPromResolucion = conteoResolucion > 0
                ? formatearMinutos(Math.round((double) sumaMinutosResolucion / conteoResolucion))
                : "Sin datos";
        String tiempoPromAsignacion = conteoAsignacion > 0
                ? formatearMinutos(Math.round((double) sumaMinutosAsignacion / conteoAsignacion))
                : "Sin datos";
        String tiempoPromPrimeraResp = conteoPrimeraResp > 0
                ? formatearMinutos(Math.round((double) sumaMinutosPrimeraResp / conteoPrimeraResp))
                : "Sin datos";

        // Almacenamiento real de evidencias (RF-56)
        long totalArchivosEvidencia = evidenciaRepository.count();
        long totalBytesEvidencias = OptionalLongSafe(evidenciaRepository.sumarPesoTotalBytes());
        double mbUsados = totalBytesEvidencias / (1024.0 * 1024.0);
        String almacenamientoMbTexto = String.format(Locale.US, "%.2f MB", mbUsados);
        int pctAlmacenamiento = (int) Math.min(100L, Math.round((mbUsados * 100.0) / CAPACIDAD_MAX_EVIDENCIAS_MB));

        // Distribuciones
        long baseEstados = todosPeriodo.size();
        List<BarraDistribucionDto> porEstado = List.of(
                crearBarra("Abierto", conteoEstado.get(EstadoTicket.ABIERTO), baseEstados, "bar-fill--indigo"),
                crearBarra("En Proceso", conteoEstado.get(EstadoTicket.EN_PROCESO), baseEstados, "bar-fill--cyan"),
                crearBarra("Pendiente Info", conteoEstado.get(EstadoTicket.PENDIENTE_INFORMACION), baseEstados, "bar-fill--amber"),
                crearBarra("Reabierto", conteoEstado.get(EstadoTicket.REABIERTO), baseEstados, "bar-fill--warn"),
                crearBarra("Resuelto", conteoEstado.get(EstadoTicket.RESUELTO), baseEstados, "bar-fill--green"),
                crearBarra("Anulado", conteoEstado.get(EstadoTicket.ANULADO), baseEstados, "bar-fill--danger")
        );

        List<BarraDistribucionDto> porPrioridad = List.of(
                crearBarra("CRÍTICA", conteoPrioridad.get(PrioridadTicket.CRITICA), totalTickets, "bar-fill--danger"),
                crearBarra("ALTA", conteoPrioridad.get(PrioridadTicket.ALTA), totalTickets, "bar-fill--warn"),
                crearBarra("MEDIA", conteoPrioridad.get(PrioridadTicket.MEDIA), totalTickets, "bar-fill--amber"),
                crearBarra("BAJA", conteoPrioridad.get(PrioridadTicket.BAJA), totalTickets, "bar-fill--cyan")
        );

        List<BarraDistribucionDto> porCategoria = construirTopBarras(conteoCategoria, totalTickets, 10, "bar-fill--cyan");
        List<BarraDistribucionDto> porSede = construirTopBarras(conteoSede, totalTickets, 10, "bar-fill--indigo");
        List<BarraDistribucionDto> topAreas = construirTopBarras(conteoArea, totalTickets, 5, "bar-fill--indigo");
        List<BarraDistribucionDto> topEquipos = construirTopBarras(conteoEquipo, totalTickets, 5, "bar-fill--warn");

        List<ComparativoMensualDto> comparativoMensual = construirComparativoMensual(mapaMensual);

        List<CargaTecnicoDto> cargaTecnicos = mapaTecnicos.values().stream()
                .sorted(Comparator.comparingLong((AcumuladorTecnico a) -> a.asignados).reversed())
                .map(a -> new CargaTecnicoDto(
                        a.nombre,
                        a.usuarioRed,
                        a.asignados,
                        a.activos,
                        a.resueltos,
                        a.resueltosConSla > 0
                                ? String.format(Locale.US, "%.1f%% (%d/%d)", (a.cumplidosSla * 100.0) / a.resueltosConSla, a.cumplidosSla, a.resueltosConSla)
                                : "Sin cierres"
                ))
                .toList();

        // Resumen Inventario TI
        ResumenInventarioDashboardDto inventario = construirResumenInventario(sedeId);

        return new DashboardKpiDto(
                totalTickets,
                activos,
                resueltos,
                totalAnulados,
                reabiertos,
                pctReaperturaTexto,
                tieneDatosSla,
                pctSla,
                pctSlaTexto,
                cumplidosSla,
                totalResueltosConSla,
                activosEnRiesgo,
                activosVencidos,
                tiempoPromResolucion,
                tiempoPromAsignacion,
                tiempoPromPrimeraResp,
                totalArchivosEvidencia,
                almacenamientoMbTexto,
                pctAlmacenamiento,
                porEstado,
                porPrioridad,
                porCategoria,
                porSede,
                topAreas,
                topEquipos,
                comparativoMensual,
                cargaTecnicos,
                inventario
        );
    }

    private List<ComparativoMensualDto> construirComparativoMensual(Map<YearMonth, long[]> mapaMensual) {
        if (mapaMensual.isEmpty()) {
            return List.of();
        }
        List<Map.Entry<YearMonth, long[]>> entradas = new ArrayList<>(mapaMensual.entrySet());
        if (entradas.size() > 6) {
            entradas = entradas.subList(entradas.size() - 6, entradas.size());
        }
        long maxValor = 1L;
        for (Map.Entry<YearMonth, long[]> e : entradas) {
            long[] v = e.getValue();
            maxValor = Math.max(maxValor, Math.max(v[0], Math.max(v[1], v[2])));
        }
        DateTimeFormatter fmtMes = DateTimeFormatter.ofPattern("MMM yyyy", Locale.of("es", "CO"));
        List<ComparativoMensualDto> resultado = new ArrayList<>();
        for (Map.Entry<YearMonth, long[]> e : entradas) {
            long[] v = e.getValue();
            String etiqueta = e.getKey().format(fmtMes);
            etiqueta = etiqueta.substring(0, 1).toUpperCase(Locale.of("es", "CO")) + etiqueta.substring(1);
            int pAb = (int) Math.round((v[0] * 100.0) / maxValor);
            int pEp = (int) Math.round((v[1] * 100.0) / maxValor);
            int pRes = (int) Math.round((v[2] * 100.0) / maxValor);
            resultado.add(new ComparativoMensualDto(etiqueta, v[0], v[1], v[2], pAb, pEp, pRes));
        }
        return resultado;
    }

    private ResumenInventarioDashboardDto construirResumenInventario(Long sedeId) {
        List<Equipo> equipos = equipoRepository.buscarConFiltros(null, sedeId, null, null);
        long sync = 0;
        long pend = 0;
        long sinCom = 0;
        long err = 0;
        long interr = 0;
        for (Equipo e : equipos) {
            if (e.getEstadoSincronizacion() == null) {
                continue;
            }
            switch (e.getEstadoSincronizacion()) {
                case SINCRONIZADO_AL_DIA -> sync++;
                case AUDITORIA_PENDIENTE -> pend++;
                case SIN_COMUNICACION -> sinCom++;
                case AUDITORIA_CON_ERROR -> err++;
                case INTERRUPCION_REPORTADA -> interr++;
            }
        }
        long cambios30Dias = historialCambioRepository.countEquiposConCambiosDesde(LocalDateTime.now().minusDays(30));
        return new ResumenInventarioDashboardDto(
                equipos.size(),
                sync,
                pend,
                sinCom,
                err,
                interr,
                cambios30Dias
        );
    }

    private List<BarraDistribucionDto> construirTopBarras(
            Map<String, Long> mapa,
            long totalBase,
            int limite,
            String estiloBarra) {
        return mapa.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .limit(limite)
                .map(entry -> crearBarra(entry.getKey(), entry.getValue(), totalBase, estiloBarra))
                .toList();
    }

    private BarraDistribucionDto crearBarra(String etiqueta, long cantidad, long totalBase, String estiloBarra) {
        int pct = totalBase > 0 ? (int) Math.round((cantidad * 100.0) / totalBase) : 0;
        return new BarraDistribucionDto(etiqueta, cantidad, pct, estiloBarra);
    }

    private String formatearMinutos(long minutos) {
        if (minutos < 60) {
            return minutos + " min";
        }
        long horas = minutos / 60;
        long minsRestantes = minutos % 60;
        if (horas < 24) {
            return minsRestantes > 0 ? horas + "h " + minsRestantes + "m" : horas + "h";
        }
        long dias = horas / 24;
        long horasRestantes = horas % 24;
        return horasRestantes > 0 ? dias + "d " + horasRestantes + "h" : dias + "d";
    }

    private long OptionalLongSafe(Long valor) {
        return valor == null ? 0L : valor;
    }

    private static final class AcumuladorTecnico {
        final String nombre;
        final String usuarioRed;
        long asignados;
        long activos;
        long resueltos;
        long resueltosConSla;
        long cumplidosSla;

        AcumuladorTecnico(String nombre, String usuarioRed) {
            this.nombre = nombre;
            this.usuarioRed = usuarioRed;
        }
    }
}
