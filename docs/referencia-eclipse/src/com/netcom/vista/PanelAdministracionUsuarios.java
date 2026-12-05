package com.netcom.vista;

import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.RowFilter;
import javax.swing.SwingConstants;
import javax.swing.border.LineBorder;
import javax.swing.border.MatteBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableRowSorter;

import com.netcom.modelo.Usuario;

public class PanelAdministracionUsuarios extends JPanel {

    private static final long serialVersionUID = 1L;

    private BarraSuperior barraSuperior;
    private ventanaPrincipal marcoPadre;
    private JTabbedPane tabsAdmin;

    // Tab 1: Directorio de Usuarios
    private JTextField txtBuscarUsuario;
    private JTable tablaUsuarios;
    private DefaultTableModel modeloUsuarios;
    private TableRowSorter<DefaultTableModel> filtroUsuarios;

    // Tab 2: Solicitudes de Recuperación (RF-10 y RF-11)
    private JTable tablaSolicitudes;
    private DefaultTableModel modeloSolicitudes;
    private int consecutivoSolicitud = 2;

    public PanelAdministracionUsuarios(ventanaPrincipal marcoPadre) {
        this.marcoPadre = marcoPadre;

        setBackground(Color.decode("#F4F9FB"));
        setSize(1100, 680);
        setLayout(null);

        // =========================================================================
        // 1. BARRA SUPERIOR Y SUBMENÚ TI
        // =========================================================================
        barraSuperior = new BarraSuperior(marcoPadre);
        barraSuperior.cambiarTitulo("Centro de Mando TI", "Admin. TI");
        add(barraSuperior);

        JPanel panelSubMenu = new JPanel();
        panelSubMenu.setBackground(Color.WHITE);
        panelSubMenu.setBounds(0, 60, 1100, 44);
        panelSubMenu.setBorder(new MatteBorder(0, 0, 1, 0, new Color(225, 230, 235)));
        panelSubMenu.setLayout(null);
        add(panelSubMenu);

        JLabel lblTabBandejaGlobal = new JLabel("Bandeja Global de Tickets", SwingConstants.CENTER);
        lblTabBandejaGlobal.setForeground(new Color(110, 120, 130));
        lblTabBandejaGlobal.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblTabBandejaGlobal.setCursor(new Cursor(Cursor.HAND_CURSOR));
        lblTabBandejaGlobal.setBounds(25, 0, 160, 44);
        panelSubMenu.add(lblTabBandejaGlobal);
        lblTabBandejaGlobal.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (marcoPadre != null) marcoPadre.mostrarPantalla("PANTALLA_BANDEJA_GLOBAL");
            }
        });

        JLabel lblTabInventario = new JLabel("Extractor de Inventario", SwingConstants.CENTER);
        lblTabInventario.setForeground(new Color(110, 120, 130));
        lblTabInventario.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblTabInventario.setCursor(new Cursor(Cursor.HAND_CURSOR));
        lblTabInventario.setBounds(200, 0, 145, 44);
        panelSubMenu.add(lblTabInventario);
        lblTabInventario.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (marcoPadre != null) marcoPadre.mostrarPantalla("PANTALLA_INVENTARIO");
            }
        });

        JLabel lblTabDashboard = new JLabel("Dashboard KPIs", SwingConstants.CENTER);
        lblTabDashboard.setForeground(new Color(110, 120, 130));
        lblTabDashboard.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblTabDashboard.setCursor(new Cursor(Cursor.HAND_CURSOR));
        lblTabDashboard.setBounds(360, 0, 110, 44);
        panelSubMenu.add(lblTabDashboard);
        lblTabDashboard.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (marcoPadre != null) marcoPadre.abrirDashboardKPIs();
            }
        });

        JLabel lblTabUsuarios = new JLabel("Administración de Usuarios", SwingConstants.CENTER);
        lblTabUsuarios.setForeground(Color.decode("#0095D9"));
        lblTabUsuarios.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblTabUsuarios.setBorder(new MatteBorder(0, 0, 3, 0, Color.decode("#0095D9")));
        lblTabUsuarios.setCursor(new Cursor(Cursor.HAND_CURSOR));
        lblTabUsuarios.setBounds(485, 0, 170, 44);
        panelSubMenu.add(lblTabUsuarios);

        // =========================================================================
        // 2. PESTAÑAS INTERNAS: COLABORADORES | SOLICITUDES DE RECUPERACIÓN
        // =========================================================================
        tabsAdmin = new JTabbedPane();
        tabsAdmin.setFont(new Font("Segoe UI", Font.BOLD, 12));
        tabsAdmin.setBounds(25, 116, 1038, 510);
        add(tabsAdmin);

        // --- TAB 1: DIRECTORIO DE COLABORADORES ---
        JPanel tabColaboradores = new JPanel();
        tabColaboradores.setBackground(Color.WHITE);
        tabColaboradores.setLayout(null);
        tabsAdmin.addTab("Directorio de Colaboradores", tabColaboradores);

        JButton btnNuevoUsuario = new JButton("+ Crear Nuevo Usuario");
        btnNuevoUsuario.setBackground(Color.decode("#0095D9"));
        btnNuevoUsuario.setForeground(Color.WHITE);
        btnNuevoUsuario.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnNuevoUsuario.setFocusPainted(false);
        btnNuevoUsuario.setBorderPainted(false);
        btnNuevoUsuario.setOpaque(true);
        btnNuevoUsuario.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnNuevoUsuario.setBounds(16, 14, 170, 36);
        tabColaboradores.add(btnNuevoUsuario);

        txtBuscarUsuario = new JTextField();
        txtBuscarUsuario.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        txtBuscarUsuario.setToolTipText("Buscar por cédula, nombre o usuario de red...");
        txtBuscarUsuario.setBounds(765, 14, 245, 36);
        txtBuscarUsuario.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(210, 215, 220), 1, true),
                BorderFactory.createEmptyBorder(4, 10, 4, 10)));
        tabColaboradores.add(txtBuscarUsuario);

        String[] columnas = {
            "Cédula", "Nombre Completo", "Usuario Red", "Cargo / Área", "Rol", "Estado", "Acciones"
        };

        modeloUsuarios = new DefaultTableModel(null, columnas) {
            private static final long serialVersionUID = 1L;
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };

        modeloUsuarios.addRow(new Object[] { "1.098.765.432", "Fermin López", "f.lopez", "Médico / Urgencias", "Usuario Estándar", "Activo", "Editar | Eliminar" });
        modeloUsuarios.addRow(new Object[] { "1.098.234.890", "Karen Rueda", "k.rueda", "Médico / Consulta Externa", "Usuario Estándar", "Activo", "Editar | Eliminar" });
        modeloUsuarios.addRow(new Object[] { "1.095.912.311", "Andres Ortega", "a.ortega", "Técnico / Soporte TI", "Ingeniero de Soporte", "Inactivo", "Editar | Eliminar" });

        tablaUsuarios = new JTable(modeloUsuarios);
        tablaUsuarios.setRowHeight(44);
        tablaUsuarios.setShowVerticalLines(false);
        tablaUsuarios.setGridColor(new Color(240, 243, 246));
        tablaUsuarios.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        tablaUsuarios.setSelectionBackground(new Color(238, 245, 252));
        tablaUsuarios.setSelectionForeground(Color.BLACK);
        tablaUsuarios.setCursor(new Cursor(Cursor.HAND_CURSOR));

        tablaUsuarios.getColumnModel().getColumn(0).setPreferredWidth(115);
        tablaUsuarios.getColumnModel().getColumn(1).setPreferredWidth(165);
        tablaUsuarios.getColumnModel().getColumn(2).setPreferredWidth(105);
        tablaUsuarios.getColumnModel().getColumn(3).setPreferredWidth(190);
        tablaUsuarios.getColumnModel().getColumn(4).setPreferredWidth(145);
        tablaUsuarios.getColumnModel().getColumn(5).setPreferredWidth(85);
        tablaUsuarios.getColumnModel().getColumn(6).setPreferredWidth(185);

        aplicarEstiloEncabezadoTabla(tablaUsuarios);
        RenderizadorTablaUsuarios renderUsuarios = new RenderizadorTablaUsuarios();
        for (int i = 0; i < tablaUsuarios.getColumnCount(); i++) {
            tablaUsuarios.getColumnModel().getColumn(i).setCellRenderer(renderUsuarios);
        }

        filtroUsuarios = new TableRowSorter<>(modeloUsuarios);
        tablaUsuarios.setRowSorter(filtroUsuarios);

        JScrollPane scrollUsuarios = new JScrollPane(tablaUsuarios);
        scrollUsuarios.setBounds(16, 64, 994, 396);
        scrollUsuarios.getViewport().setBackground(Color.WHITE);
        scrollUsuarios.setBorder(new LineBorder(new Color(225, 230, 235), 1, true));
        tabColaboradores.add(scrollUsuarios);

        btnNuevoUsuario.addActionListener(e -> {
            if (marcoPadre != null) marcoPadre.abrirFormularioNuevoUsuario();
        });

        txtBuscarUsuario.addKeyListener(new KeyAdapter() {
            @Override
            public void keyReleased(KeyEvent e) {
                String texto = txtBuscarUsuario.getText().trim();
                filtroUsuarios.setRowFilter(texto.isEmpty() ? null : RowFilter.regexFilter("(?i)" + texto));
            }
        });

        tablaUsuarios.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int filaVista = tablaUsuarios.rowAtPoint(e.getPoint());
                int columnaVista = tablaUsuarios.columnAtPoint(e.getPoint());

                if (filaVista != -1 && columnaVista == 6) {
                    int filaModelo = tablaUsuarios.convertRowIndexToModel(filaVista);
                    int xDentroDeCelda = e.getPoint().x - tablaUsuarios.getCellRect(filaVista, columnaVista, true).x;
                    int anchoCelda = tablaUsuarios.getColumnModel().getColumn(columnaVista).getWidth();

                    String cedula = modeloUsuarios.getValueAt(filaModelo, 0).toString();
                    String nombre = modeloUsuarios.getValueAt(filaModelo, 1).toString();
                    String usuarioRed = modeloUsuarios.getValueAt(filaModelo, 2).toString();
                    String cargoArea = modeloUsuarios.getValueAt(filaModelo, 3).toString();
                    String rol = modeloUsuarios.getValueAt(filaModelo, 4).toString();
                    String estadoActual = modeloUsuarios.getValueAt(filaModelo, 5).toString();

                    if (xDentroDeCelda < (anchoCelda / 2)) {
                        String cargoExtraido = cargoArea.contains("/") ? cargoArea.split("/")[0].trim() : cargoArea;
                        String areaExtraida = cargoArea.contains("/") ? cargoArea.split("/")[1].trim() : "Urgencias";
                        Usuario uEdit = new Usuario(cedula, nombre, usuarioRed, usuarioRed + "@clinicagiron.gov.co",
                                "Clínica Girón", areaExtraida, cargoExtraido, "", rol, estadoActual);
                        if (marcoPadre != null) marcoPadre.abrirFormularioEdicionUsuario(filaModelo, uEdit);
                    } else {
                        if (estadoActual.equalsIgnoreCase("Activo")) {
                            if (marcoPadre != null) marcoPadre.abrirConfirmacionEliminarUsuario(filaModelo, nombre);
                        } else {
                            int reactivar = JOptionPane.showConfirmDialog(PanelAdministracionUsuarios.this,
                                    "El usuario " + nombre + " está Inactivo.\n¿Desea reactivar su cuenta a 'Activo'?",
                                    "Reactivar Usuario", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
                            if (reactivar == JOptionPane.YES_OPTION) {
                                modeloUsuarios.setValueAt("Activo", filaModelo, 5);
                            }
                        }
                    }
                }
            }
        });

        // --- TAB 2: SOLICITUDES DE RECUPERACIÓN DE CLAVE (RF-10 y RF-11) ---
        JPanel tabSolicitudes = new JPanel();
        tabSolicitudes.setBackground(Color.WHITE);
        tabSolicitudes.setLayout(null);
        tabsAdmin.addTab("Solicitudes de Recuperación (1)", tabSolicitudes);

        JButton btnAprobar = new JButton("✔  Aprobar y Generar Código (30 min)");
        btnAprobar.setBackground(Color.decode("#8BC53F"));
        btnAprobar.setForeground(Color.WHITE);
        btnAprobar.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnAprobar.setFocusPainted(false);
        btnAprobar.setBorderPainted(false);
        btnAprobar.setOpaque(true);
        btnAprobar.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnAprobar.setBounds(16, 14, 255, 36);
        tabSolicitudes.add(btnAprobar);

        JButton btnRechazar = new JButton("✕  Rechazar Solicitud");
        btnRechazar.setBackground(Color.decode("#FEE2E2"));
        btnRechazar.setForeground(Color.decode("#DC2626"));
        btnRechazar.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnRechazar.setBorder(new LineBorder(Color.decode("#FECACA"), 1, true));
        btnRechazar.setFocusPainted(false);
        btnRechazar.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnRechazar.setBounds(284, 14, 165, 36);
        tabSolicitudes.add(btnRechazar);

        String[] colSol = {
            "ID", "Fecha / Hora", "Usuario Red", "Cédula", "Área Clínica", "Estado", "Código Temporal / Autorizó"
        };

        modeloSolicitudes = new DefaultTableModel(null, colSol) {
            private static final long serialVersionUID = 1L;
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };

        // Ejemplo inicial pendiente para pruebas inmediatas
        modeloSolicitudes.addRow(new Object[] {
            "REC-001", "28/11/2026 09:15 AM", "k.rueda", "1.098.234.890",
            "Consulta Externa - Consultorio 2", "Pendiente", "Sin generar"
        });

        tablaSolicitudes = new JTable(modeloSolicitudes);
        tablaSolicitudes.setRowHeight(42);
        tablaSolicitudes.setShowVerticalLines(false);
        tablaSolicitudes.setGridColor(new Color(240, 243, 246));
        tablaSolicitudes.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        tablaSolicitudes.setSelectionBackground(new Color(238, 245, 252));
        tablaSolicitudes.setSelectionForeground(Color.BLACK);

        aplicarEstiloEncabezadoTabla(tablaSolicitudes);
        RenderizadorSolicitudes renderSol = new RenderizadorSolicitudes();
        for (int i = 0; i < tablaSolicitudes.getColumnCount(); i++) {
            tablaSolicitudes.getColumnModel().getColumn(i).setCellRenderer(renderSol);
        }

        JScrollPane scrollSolicitudes = new JScrollPane(tablaSolicitudes);
        scrollSolicitudes.setBounds(16, 64, 994, 396);
        scrollSolicitudes.getViewport().setBackground(Color.WHITE);
        scrollSolicitudes.setBorder(new LineBorder(new Color(225, 230, 235), 1, true));
        tabSolicitudes.add(scrollSolicitudes);

        btnAprobar.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                aprobarSolicitudSeleccionada();
            }
        });

        btnRechazar.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                int fila = tablaSolicitudes.getSelectedRow();
                if (fila == -1) {
                    JOptionPane.showMessageDialog(PanelAdministracionUsuarios.this,
                            "Seleccione una solicitud pendiente para rechazarla.",
                            "Selección Requerida", JOptionPane.WARNING_MESSAGE);
                    return;
                }
                if (!modeloSolicitudes.getValueAt(fila, 5).toString().equalsIgnoreCase("Pendiente")) {
                    JOptionPane.showMessageDialog(PanelAdministracionUsuarios.this,
                            "Esta solicitud ya fue procesada anteriormente.",
                            "Solicitud Cerrada", JOptionPane.INFORMATION_MESSAGE);
                    return;
                }
                modeloSolicitudes.setValueAt("Rechazada", fila, 5);
                modeloSolicitudes.setValueAt("Rechazada por " + marcoPadre.getNombreSesionActiva(), fila, 6);
                actualizarContadorPestanaSolicitudes();
            }
        });

        actualizarContadorPestanaSolicitudes();
    }

    private void aplicarEstiloEncabezadoTabla(JTable tabla) {
        JTableHeader header = tabla.getTableHeader();
        header.setPreferredSize(new Dimension(100, 38));
        header.setReorderingAllowed(false);
        header.setDefaultRenderer(new DefaultTableCellRenderer() {
            private static final long serialVersionUID = 1L;
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                    boolean isSelected, boolean hasFocus, int row, int column) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                lbl.setBackground(Color.decode("#2B3990"));
                lbl.setForeground(Color.WHITE);
                lbl.setFont(new Font("Segoe UI", Font.BOLD, 12));
                lbl.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 5));
                return lbl;
            }
        });
    }

    /**
     * Registra una solicitud enviada desde la Pantalla 4 evitando duplicar solicitudes pendientes (RF-09)
     */
    public void agregarSolicitudRecuperacion(String usuarioRed, String cedula, String area) {
        for (int i = 0; i < modeloSolicitudes.getRowCount(); i++) {
            String userFila = modeloSolicitudes.getValueAt(i, 2).toString();
            String estadoFila = modeloSolicitudes.getValueAt(i, 5).toString();
            if (userFila.equalsIgnoreCase(usuarioRed) && estadoFila.equalsIgnoreCase("Pendiente")) {
                return; // RF-09: No acumula más de una solicitud pendiente para la misma cuenta
            }
        }

        String id = String.format("REC-%03d", consecutivoSolicitud++);
        String fechaHora = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy hh:mm a"));
        modeloSolicitudes.insertRow(0, new Object[] {
            id, fechaHora, usuarioRed, cedula, area, "Pendiente", "Sin generar"
        });
        actualizarContadorPestanaSolicitudes();
    }

    /**
     * Aprueba la solicitud, genera código temporal de 30 min y muestra el correo simulado (RF-10 y RF-11)
     */
    private void aprobarSolicitudSeleccionada() {
        int fila = tablaSolicitudes.getSelectedRow();
        if (fila == -1) {
            JOptionPane.showMessageDialog(this,
                    "Seleccione una solicitud pendiente de la tabla.",
                    "Aprobar Recuperación", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (!modeloSolicitudes.getValueAt(fila, 5).toString().equalsIgnoreCase("Pendiente")) {
            JOptionPane.showMessageDialog(this,
                    "Esta solicitud ya se encuentra " + modeloSolicitudes.getValueAt(fila, 5) + ".",
                    "Ya Procesada", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        String usuarioRed = modeloSolicitudes.getValueAt(fila, 2).toString();
        String codigoTemporal = generarCodigoTemporalSeguro();
        String tecnico = (marcoPadre != null) ? marcoPadre.getNombreSesionActiva() : "Admin. TI";
        LocalDateTime vence = LocalDateTime.now().plusMinutes(30);
        String horaVencimiento = vence.format(DateTimeFormatter.ofPattern("hh:mm a"));

        modeloSolicitudes.setValueAt("Atendida", fila, 5);
        modeloSolicitudes.setValueAt(codigoTemporal + " (Autorizó: " + tecnico + ")", fila, 6);
        actualizarContadorPestanaSolicitudes();

        // Vista previa del correo institucional simulado (RF-11)
        JOptionPane.showMessageDialog(this,
                "=== SIMULACIÓN DE CORREO INSTITUCIONAL ENVIADO (RF-11) ===\n\n"
                        + "Para: " + usuarioRed + "@clinicagiron.gov.co\n"
                        + "Asunto: Código temporal de restablecimiento - Portal Soporte TI NETCOM\n\n"
                        + "Hola,\n"
                        + "Su solicitud de recuperación de acceso fue autorizada por " + tecnico + ".\n\n"
                        + "   CÓDIGO DE ACTIVACIÓN (UN SOLO USO):  " + codigoTemporal + "\n"
                        + "   VIGENCIA: 30 minutos (vence a las " + horaVencimiento + ")\n\n"
                        + "Nota de seguridad: El personal de TI nunca asigna ni conoce su contraseña definitiva.\n"
                        + "Al ingresar con este código deberá definir su nueva clave personal (RF-05).",
                "Código Generado y Enviado (RF-10)", JOptionPane.INFORMATION_MESSAGE);
    }

    private String generarCodigoTemporalSeguro() {
        String chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
        SecureRandom random = new SecureRandom();
        StringBuilder sb = new StringBuilder("NET-");
        for (int i = 0; i < 6; i++) {
            sb.append(chars.charAt(random.nextInt(chars.length())));
        }
        return sb.toString();
    }

    private void actualizarContadorPestanaSolicitudes() {
        int pendientes = 0;
        for (int i = 0; i < modeloSolicitudes.getRowCount(); i++) {
            if (modeloSolicitudes.getValueAt(i, 5).toString().equalsIgnoreCase("Pendiente")) {
                pendientes++;
            }
        }
        tabsAdmin.setTitleAt(1, "Solicitudes de Recuperación (" + pendientes + ")");
    }

    public String guardarOActualizarUsuarioEnTabla(int filaEditar, Usuario u) {
        for (int i = 0; i < modeloUsuarios.getRowCount(); i++) {
            if (i == filaEditar) continue;
            if (modeloUsuarios.getValueAt(i, 0).toString().equalsIgnoreCase(u.getCedula())) {
                return "Ya existe un colaborador registrado con la cédula " + u.getCedula() + ".";
            }
            if (modeloUsuarios.getValueAt(i, 2).toString().equalsIgnoreCase(u.getUsuarioRed())) {
                return "Ya existe un colaborador registrado con el usuario de red " + u.getUsuarioRed() + ".";
            }
        }

        String cargoArea = u.getCargo() + " / " + u.getArea();
        if (filaEditar == -1) {
            modeloUsuarios.addRow(new Object[] {
                u.getCedula(), u.getNombresApellidos(), u.getUsuarioRed(), cargoArea, u.getRolSistema(), "Activo", "Editar | Eliminar"
            });
        } else {
            modeloUsuarios.setValueAt(u.getCedula(), filaEditar, 0);
            modeloUsuarios.setValueAt(u.getNombresApellidos(), filaEditar, 1);
            modeloUsuarios.setValueAt(u.getUsuarioRed(), filaEditar, 2);
            modeloUsuarios.setValueAt(cargoArea, filaEditar, 3);
            modeloUsuarios.setValueAt(u.getRolSistema(), filaEditar, 4);
        }
        return null;
    }

    public void inhabilitarUsuarioEnTabla(int filaModelo) {
        if (filaModelo >= 0 && filaModelo < modeloUsuarios.getRowCount()) {
            modeloUsuarios.setValueAt("Inactivo", filaModelo, 5);
        }
    }

    public BarraSuperior getBarraSuperior() {
        return barraSuperior;
    }

    private class RenderizadorTablaUsuarios extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean isSelected, boolean hasFocus, int row, int column) {
            JLabel celda = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            String texto = (value != null) ? value.toString() : "";
            celda.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 5));
            celda.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            celda.setForeground(new Color(55, 65, 81));
            celda.setBackground(isSelected ? new Color(238, 245, 252) : Color.WHITE);

            if (column == 5) {
                celda.setForeground(texto.equalsIgnoreCase("Activo") ? Color.decode("#65A30D") : Color.decode("#DC2626"));
                celda.setFont(new Font("Segoe UI", Font.BOLD, 12));
            } else if (column == 6) {
                celda.setText("<html><div style='white-space:nowrap;'><font color='#0095D9'><b>Editar</b></font> &nbsp;|&nbsp; <font color='#DC2626'><b>Eliminar</b></font></div></html>");
            }
            return celda;
        }
    }

    private class RenderizadorSolicitudes extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean isSelected, boolean hasFocus, int row, int column) {
            JLabel celda = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            String texto = (value != null) ? value.toString() : "";
            celda.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 5));
            celda.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            celda.setForeground(new Color(55, 65, 81));
            celda.setBackground(isSelected ? new Color(238, 245, 252) : Color.WHITE);

            if (column == 0) {
                celda.setForeground(Color.decode("#2B3990"));
                celda.setFont(new Font("Segoe UI", Font.BOLD, 12));
            } else if (column == 5) {
                String bg = "#FEF3C7", fg = "#B45309";
                if (texto.equalsIgnoreCase("Atendida")) {
                    bg = "#DCFCE7"; fg = "#16A34A";
                } else if (texto.equalsIgnoreCase("Rechazada")) {
                    bg = "#FEE2E2"; fg = "#DC2626";
                }
                celda.setText("<html><span style='background-color:" + bg + "; color:" + fg
                        + "; font-weight:bold; padding:2px 7px;'>" + texto + "</span></html>");
            }
            return celda;
        }
    }
}