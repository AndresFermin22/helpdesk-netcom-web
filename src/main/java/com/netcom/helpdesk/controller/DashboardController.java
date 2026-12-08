package com.netcom.helpdesk.controller;

import com.netcom.helpdesk.service.DashboardService;
import com.netcom.helpdesk.service.DashboardService.DashboardKpiDto;
import com.netcom.helpdesk.service.UsuarioService;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Dashboard Gerencial de KPIs (RF-08, RF-54, RF-55, RF-56, RF-57).
 * Acceso protegido en SecurityConfig exclusivamente para ROLE_ADMINISTRADOR_TI.
 */
@Controller
@RequestMapping("/ti/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;
    private final UsuarioService usuarioService;

    public DashboardController(
            DashboardService dashboardService,
            UsuarioService usuarioService) {
        this.dashboardService = dashboardService;
        this.usuarioService = usuarioService;
    }

    @GetMapping
    public String verDashboard(
            @RequestParam(value = "fechaInicio", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaInicio,
            @RequestParam(value = "fechaFin", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaFin,
            @RequestParam(value = "sedeId", required = false) Long sedeId,
            Model model) {

        LocalDate inicioEfectivo = fechaInicio;
        LocalDate finEfectivo = fechaFin;
        if (inicioEfectivo != null && finEfectivo != null && inicioEfectivo.isAfter(finEfectivo)) {
            LocalDate tmp = inicioEfectivo;
            inicioEfectivo = finEfectivo;
            finEfectivo = tmp;
        }

        DashboardKpiDto kpi = dashboardService.generarIndicadores(inicioEfectivo, finEfectivo, sedeId);

        model.addAttribute("kpi", kpi);
        model.addAttribute("sedes", usuarioService.listarSedesActivas());
        model.addAttribute("filtroFechaInicio", inicioEfectivo);
        model.addAttribute("filtroFechaFin", finEfectivo);
        model.addAttribute("filtroSedeId", sedeId);

        return "ti/dashboard";
    }
}
