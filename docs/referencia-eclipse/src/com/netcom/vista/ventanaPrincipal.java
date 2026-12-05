package com.netcom.vista;

import java.awt.CardLayout;
import java.awt.EventQueue;
import java.util.HashMap;
import java.util.Map;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JPanel;

import com.netcom.modelo.Ticket;
import com.netcom.modelo.Usuario;

public class ventanaPrincipal extends JFrame {

    private static final long serialVersionUID = 1L;
    private JPanel panelContenedorMaestro;
    private CardLayout cardLayout;

    // Variables de sesión activa
    private String nombreSesionActiva = "Fermin López";
    private String cedulaSesionActiva = "1.098.765.432";
    private String usuarioRedSesionActiva = "f.lopez";
    private String areaSesionActiva = "Urgencias";
    private String rolSesionActiva = "Médico General";

    // Memoria de navegación
    private String pantallaActual = "PANTALLA_LOGIN";
    private String pantallaAnterior = "PANTALLA_LOGIN";
    private String pantallaInicioRol = "PANTALLA_BANDEJA_GLOBAL";

    // Repositorio temporal de detalles completos de tickets (Asunto, Descripción, Evidencia, Equipo)
    private Map<String, Ticket> registroTicketsEnMemoria = new HashMap<>();

    // Todas las pantallas del sistema
    private PanelLogin pantallaLogin;
    private PanelCreacionUsuario pantallaCreacionUsuario;
    private PanelUsuarioCreado pantallaUsuarioCreado;
    private PanelRecuperarAcceso pantallaRecuperarAcceso;
    private PanelSolicitudEnviada pantallaSolicitudEnviada;
    private PanelBandejaTickets pantallaBandejaTickets;
    private PanelRegistroTicket pantallaRegistroTicket;
    private PanelTicketCreado pantallaTicketCreado;
    private PanelDetallesTicket pantallaDetallesTicket;
    private PanelPerfilUsuario pantallaPerfilUsuario;
    private PanelBandejaGlobal pantallaBandejaGlobal;
    private PanelTicketResuelto pantallaTicketResuelto;
    private PanelExportarTickets pantallaExportarTickets;
    private PanelInformeExportado pantallaInformeExportado;
    private PanelInventario pantallaInventario;
    private PanelDashboard pantallaDashboard;
    private PanelAdministracionUsuarios pantallaAdminUsuarios;
    private PanelEliminarUsuario pantallaEliminarUsuario;
    private PanelUsuarioEliminado pantallaUsuarioEliminado;

    public static void main(String[] args) {
        EventQueue.invokeLater(new Runnable() {
            public void run() {
                try {
                    ventanaPrincipal frame = new ventanaPrincipal();
                    frame.setLocationRelativeTo(null);
                    frame.setVisible(true);
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        });
    }

    public ventanaPrincipal() {
        setTitle("NETCOM | Portal de Soporte TI");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setBounds(100, 100, 1100, 680);
        setResizable(false);

        cardLayout = new CardLayout();
        panelContenedorMaestro = new JPanel();
        panelContenedorMaestro.setLayout(cardLayout);
        setContentPane(panelContenedorMaestro);

        // 1. Inicializar todas las pantallas
        pantallaLogin = new PanelLogin(this);
        pantallaCreacionUsuario = new PanelCreacionUsuario(this);
        pantallaUsuarioCreado = new PanelUsuarioCreado(this);
        pantallaRecuperarAcceso = new PanelRecuperarAcceso(this);
        pantallaSolicitudEnviada = new PanelSolicitudEnviada(this);
        pantallaBandejaTickets = new PanelBandejaTickets(this);
        pantallaRegistroTicket = new PanelRegistroTicket(this);
        pantallaTicketCreado = new PanelTicketCreado(this);
        pantallaDetallesTicket = new PanelDetallesTicket(this);
        pantallaPerfilUsuario = new PanelPerfilUsuario(this);
        pantallaBandejaGlobal = new PanelBandejaGlobal(this);
        pantallaTicketResuelto = new PanelTicketResuelto(this);
        pantallaExportarTickets = new PanelExportarTickets(this);
        pantallaInformeExportado = new PanelInformeExportado(this);
        pantallaInventario = new PanelInventario(this);
        pantallaDashboard = new PanelDashboard(this);
        pantallaAdminUsuarios = new PanelAdministracionUsuarios(this);
        pantallaEliminarUsuario = new PanelEliminarUsuario(this);
        pantallaUsuarioEliminado = new PanelUsuarioEliminado(this);

        // 2. Registrar en CardLayout
        panelContenedorMaestro.add(pantallaLogin, "PANTALLA_LOGIN");
        panelContenedorMaestro.add(pantallaCreacionUsuario, "PANTALLA_CREACION_USUARIO");
        panelContenedorMaestro.add(pantallaUsuarioCreado, "PANTALLA_USUARIO_CREADO");
        panelContenedorMaestro.add(pantallaRecuperarAcceso, "PANTALLA_RECUPERAR_ACCESO");
        panelContenedorMaestro.add(pantallaSolicitudEnviada, "PANTALLA_SOLICITUD_ENVIADA");
        panelContenedorMaestro.add(pantallaBandejaTickets, "PANTALLA_BANDEJA_TICKETS");
        panelContenedorMaestro.add(pantallaRegistroTicket, "PANTALLA_REGISTRO_TICKET");
        panelContenedorMaestro.add(pantallaTicketCreado, "PANTALLA_TICKET_CREADO");
        panelContenedorMaestro.add(pantallaDetallesTicket, "PANTALLA_DETALLES_TICKET");
        panelContenedorMaestro.add(pantallaPerfilUsuario, "PANTALLA_PERFIL_USUARIO");
        panelContenedorMaestro.add(pantallaBandejaGlobal, "PANTALLA_BANDEJA_GLOBAL");
        panelContenedorMaestro.add(pantallaTicketResuelto, "PANTALLA_TICKET_RESUELTO");
        panelContenedorMaestro.add(pantallaExportarTickets, "PANTALLA_EXPORTAR_TICKETS");
        panelContenedorMaestro.add(pantallaInformeExportado, "PANTALLA_INFORME_EXPORTADO");
        panelContenedorMaestro.add(pantallaInventario, "PANTALLA_INVENTARIO");
        panelContenedorMaestro.add(pantallaDashboard, "PANTALLA_DASHBOARD");
        panelContenedorMaestro.add(pantallaAdminUsuarios, "PANTALLA_ADMIN_USUARIOS");
        panelContenedorMaestro.add(pantallaEliminarUsuario, "PANTALLA_ELIMINAR_USUARIO");
        panelContenedorMaestro.add(pantallaUsuarioEliminado, "PANTALLA_USUARIO_ELIMINADO");

        cardLayout.show(panelContenedorMaestro, "PANTALLA_LOGIN");
    }

    public void mostrarPantalla(String nuevaPantalla) {
        if (!this.pantallaActual.equals("PANTALLA_USUARIO_CREADO")
                && !this.pantallaActual.equals("PANTALLA_SOLICITUD_ENVIADA")
                && !this.pantallaActual.equals("PANTALLA_TICKET_CREADO")
                && !this.pantallaActual.equals("PANTALLA_INFORME_EXPORTADO")
                && !this.pantallaActual.equals("PANTALLA_TICKET_RESUELTO")
                && !this.pantallaActual.equals("PANTALLA_ELIMINAR_USUARIO")
                && !this.pantallaActual.equals("PANTALLA_USUARIO_ELIMINADO")) {
            this.pantallaAnterior = this.pantallaActual;
        }
        this.pantallaActual = nuevaPantalla;
        cardLayout.show(panelContenedorMaestro, nuevaPantalla);
    }

    public void volverPantallaAnterior() {
        mostrarPantalla(this.pantallaAnterior);
    }

    public void volverPantallaInicio() {
        mostrarPantalla(this.pantallaInicioRol);
    }

    public String getNombreSesionActiva() {
        return nombreSesionActiva;
    }

    public boolean esSesionPersonalTI() {
        return rolSesionActiva.equalsIgnoreCase("Administrador de TI")
                || rolSesionActiva.equalsIgnoreCase("Ingeniero de Soporte");
    }

    public void iniciarSesionUsuario(String nombreMostrar, String cedula, String usuarioRed, String area, String cargoRol, String pantallaDestino) {
        this.nombreSesionActiva = nombreMostrar;
        this.cedulaSesionActiva = cedula;
        this.usuarioRedSesionActiva = usuarioRed;
        this.areaSesionActiva = area;
        this.rolSesionActiva = cargoRol;
        this.pantallaInicioRol = pantallaDestino;

        pantallaCreacionUsuario.getBarraSuperior().actualizarBarraSegunRol(nombreSesionActiva, rolSesionActiva);
        pantallaUsuarioCreado.getBarraSuperior().actualizarBarraSegunRol(nombreSesionActiva, rolSesionActiva);
        pantallaBandejaTickets.getBarraSuperior().cambiarTitulo("Centro de Bandejas Tickets", nombreSesionActiva);
        pantallaRegistroTicket.getBarraSuperior().cambiarTitulo("Centro de Registro Incidencias", nombreSesionActiva);
        pantallaDetallesTicket.getBarraSuperior().cambiarTitulo("Detalles Tickets", nombreSesionActiva);
        pantallaPerfilUsuario.getBarraSuperior().cambiarTitulo("Centro de Perfil", nombreSesionActiva);
        pantallaBandejaGlobal.getBarraSuperior().cambiarTitulo("Centro de Mando TI", nombreSesionActiva);
        pantallaInventario.getBarraSuperior().cambiarTitulo("Centro de Mando TI", nombreSesionActiva);
        pantallaDashboard.getBarraSuperior().cambiarTitulo("Centro de Mando TI", nombreSesionActiva);
        pantallaAdminUsuarios.getBarraSuperior().cambiarTitulo("Centro de Mando TI", nombreSesionActiva);

        pantallaRegistroTicket.autocompletarSolicitante(nombreSesionActiva, areaSesionActiva, rolSesionActiva);
        pantallaBandejaTickets.filtrarPorSolicitanteActivo(nombreSesionActiva);

        mostrarPantalla(pantallaDestino);
    }

    public void abrirPerfilUsuarioActivo() {
        int[] conteo = pantallaBandejaTickets.obtenerResumenPorSolicitante(nombreSesionActiva);
        pantallaPerfilUsuario.actualizarDatosPerfil(
                nombreSesionActiva, rolSesionActiva, cedulaSesionActiva, usuarioRedSesionActiva,
                areaSesionActiva, conteo[0], conteo[1], conteo[2]);
        mostrarPantalla("PANTALLA_PERFIL_USUARIO");
    }

    public void abrirDashboardKPIs() {
        pantallaDashboard.actualizarMetricasDesdeBandeja(pantallaBandejaGlobal.obtenerTodosLosTicketsGlobales());
        mostrarPantalla("PANTALLA_DASHBOARD");
    }

    // --- GESTIÓN DE USUARIOS Y RECUPERACIÓN (RF-09 a RF-17) ---
    public void abrirFormularioNuevoUsuario() {
        pantallaCreacionUsuario.prepararModoCreacion();
        mostrarPantalla("PANTALLA_CREACION_USUARIO");
    }

    public void abrirFormularioEdicionUsuario(int filaTabla, Usuario usuarioEditar) {
        pantallaCreacionUsuario.cargarDatosParaEditar(filaTabla, usuarioEditar);
        mostrarPantalla("PANTALLA_CREACION_USUARIO");
    }

    public void procesarGuardadoUsuario(int filaEditada, Usuario usuario) {
        String errorUnicidad = pantallaAdminUsuarios.guardarOActualizarUsuarioEnTabla(filaEditada, usuario);
        if (errorUnicidad != null) {
            JOptionPane.showMessageDialog(this, errorUnicidad, "Dato Duplicado (RF-14)", JOptionPane.ERROR_MESSAGE);
            return;
        }

        if (filaEditada == -1) {
            pantallaUsuarioCreado.cargarDatosUsuarioCreado(usuario.getNombresApellidos(), usuario.getUsuarioRed());
            mostrarPantalla("PANTALLA_USUARIO_CREADO");
        } else {
            JOptionPane.showMessageDialog(this,
                    "Los datos de " + usuario.getNombresApellidos() + " fueron actualizados correctamente (RF-15).",
                    "Usuario Actualizado", JOptionPane.INFORMATION_MESSAGE);
            mostrarPantalla("PANTALLA_ADMIN_USUARIOS");
        }
    }

    public void abrirConfirmacionEliminarUsuario(int filaTabla, String nombreUsuario) {
        pantallaEliminarUsuario.cargarUsuarioAEliminar(filaTabla, nombreUsuario);
        mostrarPantalla("PANTALLA_ELIMINAR_USUARIO");
    }

    public void confirmarEliminacionUsuario(int filaTabla) {
        pantallaAdminUsuarios.inhabilitarUsuarioEnTabla(filaTabla);
        mostrarPantalla("PANTALLA_USUARIO_ELIMINADO");
    }

    public void registrarSolicitudRecuperacion(String usuarioRed, String cedula, String area) {
        pantallaAdminUsuarios.agregarSolicitudRecuperacion(usuarioRed, cedula, area);
        mostrarPantalla("PANTALLA_SOLICITUD_ENVIADA");
    }

    // --- GESTIÓN DE TICKETS Y EVIDENCIAS ---
    public void registrarTicketYMostrarConfirmacion(String fecha, String solicitante, String area,
            String categoria, String prioridad, String asunto, String descripcion,
            String rutaEvidencia, long pesoEvidenciaBytes) {

        String codigoGenerado = pantallaBandejaTickets.agregarNuevoTicketATabla(fecha, solicitante, area, categoria, prioridad);
        pantallaBandejaGlobal.agregarTicketAGlobal(codigoGenerado, fecha, solicitante, area, categoria, prioridad);
        pantallaDashboard.registrarHoraCreacionTicket(codigoGenerado);
        pantallaDashboard.registrarPesoEvidencia(pesoEvidenciaBytes);

        // Guardamos el expediente completo en memoria (Asunto, Descripción, Evidencia)
        Ticket t = new Ticket();
        t.setCodigoTicket(codigoGenerado);
        t.setFechaCreacion(fecha);
        t.setSolicitante(solicitante);
        t.setArea(area);
        t.setCategoria(categoria);
        t.setPrioridadSugerida(prioridad);
        t.setPrioridadAprobada(prioridad);
        t.setAsunto(asunto);
        t.setDescripcion(descripcion);
        t.setEstado("ABIERTO");
        t.setAsignadoA("Sin asignar");
        t.setCodigoEquipo("Sin asignar");
        t.setRutaEvidencia(rutaEvidencia);
        t.setPesoEvidenciaBytes(pesoEvidenciaBytes);
        registroTicketsEnMemoria.put(codigoGenerado, t);

        pantallaTicketCreado.mostrarCodigoTicket(codigoGenerado);
        mostrarPantalla("PANTALLA_TICKET_CREADO");
    }

    public void abrirDetallesTicket(String id, String fecha, String solicitante, String area,
            String categoria, String prioridad, String estado, String asignadoA) {

        Ticket t = registroTicketsEnMemoria.get(id);
        if (t == null) {
            t = new Ticket();
            t.setCodigoTicket(id);
            t.setFechaCreacion(fecha);
            t.setSolicitante(solicitante);
            t.setArea(area);
            t.setCategoria(categoria);
            t.setPrioridadAprobada(prioridad);
            t.setEstado(estado);
            t.setAsignadoA(asignadoA);
            t.setCodigoEquipo("Sin asignar");
            registroTicketsEnMemoria.put(id, t);
        } else {
            // Sincronizamos el estado/prioridad/asignado más reciente desde la tabla
            t.setPrioridadAprobada(prioridad);
            t.setEstado(estado);
            t.setAsignadoA(asignadoA);
        }

        pantallaDetallesTicket.cargarDatosTicket(t, esSesionPersonalTI(), pantallaInventario.obtenerListaCodigosEquipos());
        mostrarPantalla("PANTALLA_DETALLES_TICKET");
    }

    public void sincronizarGestionTITicket(String idTicket, String nuevaPrioridad, String nuevoEstado, String equipoVinculado) {
        Ticket t = registroTicketsEnMemoria.get(idTicket);
        if (t != null) {
            if (nuevaPrioridad != null) t.setPrioridadAprobada(nuevaPrioridad);
            if (nuevoEstado != null) t.setEstado(nuevoEstado);
            if (equipoVinculado != null) t.setCodigoEquipo(equipoVinculado);
        }
        pantallaBandejaTickets.actualizarPrioridadYEstadoEnBandeja(idTicket, nuevaPrioridad, nuevoEstado);
        pantallaBandejaGlobal.actualizarPrioridadYEstadoGlobal(idTicket, nuevaPrioridad, nuevoEstado);
    }

    public void sincronizarTicketResueltoEnTablas(String idTicket) {
        Ticket t = registroTicketsEnMemoria.get(idTicket);
        if (t != null) t.setEstado("RESUELTO");

        pantallaBandejaTickets.actualizarEstadoTicketEnBandeja(idTicket, "RESUELTO");
        pantallaBandejaGlobal.actualizarEstadoTicketGlobal(idTicket, "RESUELTO");
        pantallaDashboard.registrarHoraResolucionTicket(idTicket);

        pantallaTicketResuelto.mostrarTicketResuelto(idTicket);
        mostrarPantalla("PANTALLA_TICKET_RESUELTO");
    }

    public void mostrarInformeExportado(String rango, String area, String estado, String formato, boolean incluirDetalle) {
        pantallaInformeExportado.cargarResumenExportacion(rango, area, estado, formato, incluirDetalle);
        mostrarPantalla("PANTALLA_INFORME_EXPORTADO");
    }
}