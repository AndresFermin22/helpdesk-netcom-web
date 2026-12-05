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
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.JTextPane;
import javax.swing.RowFilter;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.border.LineBorder;
import javax.swing.border.MatteBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableRowSorter;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;

import com.netcom.modelo.Equipo;
import com.netcom.utilidades.RecolectorInventario;

public class PanelInventario extends JPanel {

    private static final long serialVersionUID = 1L;

    private BarraSuperior barraSuperior;
    private ventanaPrincipal marcoPadre;

    // Pestaña 1: Escáner Local
    private JButton btnIniciarEscaneo;
    private JTextPane consolaTerminal;
    private StyledDocument docConsola;

    // Pestaña 2: Directorio de Equipos (RF-47 y RF-51)
    private JTextField txtBuscarEquipo;
    private JComboBox<String> cmbFiltroSede;
    private JComboBox<String> cmbFiltroEstado;
    private JTable tablaEquipos;
    private DefaultTableModel modeloEquipos;
    private TableRowSorter<DefaultTableModel> filtroEquipos;

    // Almacén en memoria de fichas técnicas completas (Espejo de la futura tabla equipos)
    private Map<String, Equipo> mapaEquipos = new LinkedHashMap<>();

    private static class LineaConsola {
        String texto;
        Color colorTexto;
        Color colorFondo;
        boolean negrita;

        LineaConsola(String texto, Color colorTexto, Color colorFondo, boolean negrita) {
            this.texto = texto;
            this.colorTexto = colorTexto;
            this.colorFondo = colorFondo;
            this.negrita = negrita;
        }
    }

    public PanelInventario(ventanaPrincipal marcoPadre) {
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
        lblTabInventario.setForeground(Color.decode("#0095D9"));
        lblTabInventario.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblTabInventario.setBorder(new MatteBorder(0, 0, 3, 0, Color.decode("#0095D9")));
        lblTabInventario.setCursor(new Cursor(Cursor.HAND_CURSOR));
        lblTabInventario.setBounds(200, 0, 145, 44);
        panelSubMenu.add(lblTabInventario);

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
        lblTabUsuarios.setForeground(new Color(110, 120, 130));
        lblTabUsuarios.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblTabUsuarios.setCursor(new Cursor(Cursor.HAND_CURSOR));
        lblTabUsuarios.setBounds(485, 0, 170, 44);
        panelSubMenu.add(lblTabUsuarios);
        lblTabUsuarios.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (marcoPadre != null) marcoPadre.mostrarPantalla("PANTALLA_ADMIN_USUARIOS");
            }
        });

        // =========================================================================
        // 2. PESTAÑAS INTERNAS: ESCÁNER LOCAL | DIRECTORIO DE EQUIPOS
        // =========================================================================
        JTabbedPane tabsInventario = new JTabbedPane();
        tabsInventario.setFont(new Font("Segoe UI", Font.BOLD, 12));
        tabsInventario.setBounds(28, 116, 1036, 510);
        add(tabsInventario);

        // --- TAB 1: ESCÁNER LOCAL ---
        JPanel tabEscaner = new JPanel();
        tabEscaner.setBackground(Color.decode("#F4F9FB"));
        tabEscaner.setLayout(null);
        tabsInventario.addTab("Escáner Local (Agente)", tabEscaner);

        JPanel cardEncabezado = new JPanel();
        cardEncabezado.setBackground(Color.WHITE);
        cardEncabezado.setBounds(120, 14, 790, 120);
        cardEncabezado.setBorder(new LineBorder(new Color(224, 224, 224), 1, true));
        cardEncabezado.setLayout(null);
        tabEscaner.add(cardEncabezado);

        JLabel lblTitulo = new JLabel("●  Descarga de Inventario - Clínica Girón");
        lblTitulo.setForeground(Color.decode("#2B3990"));
        lblTitulo.setFont(new Font("Segoe UI", Font.BOLD, 17));
        lblTitulo.setBounds(24, 14, 450, 24);
        cardEncabezado.add(lblTitulo);

        JLabel lblSubtitulo = new JLabel("Ejecute el agente para extraer los componentes reales (RAM, CPU, Discos, Red) y registrar este equipo en el Directorio.");
        lblSubtitulo.setForeground(new Color(100, 116, 139));
        lblSubtitulo.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblSubtitulo.setBounds(24, 42, 740, 20);
        cardEncabezado.add(lblSubtitulo);

        btnIniciarEscaneo = new JButton("►  Iniciar Escaneo del Sistema");
        btnIniciarEscaneo.setBackground(Color.decode("#0095D9"));
        btnIniciarEscaneo.setForeground(Color.WHITE);
        btnIniciarEscaneo.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnIniciarEscaneo.setFocusPainted(false);
        btnIniciarEscaneo.setBorderPainted(false);
        btnIniciarEscaneo.setOpaque(true);
        btnIniciarEscaneo.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnIniciarEscaneo.setBounds(24, 70, 240, 36);
        cardEncabezado.add(btnIniciarEscaneo);

        JPanel panelConsola = new JPanel();
        panelConsola.setBackground(Color.decode("#111827"));
        panelConsola.setBounds(120, 148, 790, 315);
        panelConsola.setBorder(new LineBorder(Color.decode("#1F2937"), 1, true));
        panelConsola.setLayout(null);
        tabEscaner.add(panelConsola);

        JPanel barraTerminal = new JPanel();
        barraTerminal.setBackground(Color.decode("#1F2937"));
        barraTerminal.setBounds(0, 0, 790, 32);
        barraTerminal.setLayout(null);
        panelConsola.add(barraTerminal);

        JLabel p1 = new JLabel("●"); p1.setForeground(Color.decode("#EF4444")); p1.setBounds(14, 6, 16, 18); barraTerminal.add(p1);
        JLabel p2 = new JLabel("●"); p2.setForeground(Color.decode("#F59E0B")); p2.setBounds(32, 6, 16, 18); barraTerminal.add(p2);
        JLabel p3 = new JLabel("●"); p3.setForeground(Color.decode("#22C55E")); p3.setBounds(50, 6, 16, 18); barraTerminal.add(p3);

        JLabel lblNombreTerminal = new JLabel("Terminal_Auditoria.exe");
        lblNombreTerminal.setForeground(Color.decode("#9CA3AF"));
        lblNombreTerminal.setFont(new Font("Consolas", Font.PLAIN, 12));
        lblNombreTerminal.setBounds(76, 7, 220, 18);
        barraTerminal.add(lblNombreTerminal);

        consolaTerminal = new JTextPane();
        consolaTerminal.setEditable(false);
        consolaTerminal.setBackground(Color.decode("#111827"));
        consolaTerminal.setFont(new Font("Consolas", Font.PLAIN, 12));
        consolaTerminal.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));
        docConsola = consolaTerminal.getStyledDocument();

        JScrollPane scrollConsola = new JScrollPane(consolaTerminal);
        scrollConsola.setBounds(0, 32, 790, 283);
        scrollConsola.setBorder(null);
        scrollConsola.getViewport().setBackground(Color.decode("#111827"));
        panelConsola.add(scrollConsola);

        agregarLineaConsola("Terminal lista. Pulse 'Iniciar Escaneo del Sistema' para auditar este equipo.\n",
                Color.decode("#9CA3AF"), null, false);

        btnIniciarEscaneo.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                ejecutarEscaneoRealEnSegundoPlano();
            }
        });

        // --- TAB 2: DIRECTORIO DE EQUIPOS (RF-47 y RF-51) ---
        JPanel tabDirectorio = new JPanel();
        tabDirectorio.setBackground(Color.WHITE);
        tabDirectorio.setLayout(null);
        tabsInventario.addTab("Directorio de Equipos (Inventario)", tabDirectorio);

        txtBuscarEquipo = new JTextField();
        txtBuscarEquipo.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        txtBuscarEquipo.setToolTipText("Buscar por código, hostname, RAM, SSD o área...");
        txtBuscarEquipo.setBounds(16, 14, 225, 34);
        txtBuscarEquipo.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(210, 215, 220), 1, true),
                BorderFactory.createEmptyBorder(4, 10, 4, 10)));
        tabDirectorio.add(txtBuscarEquipo);

        cmbFiltroSede = new JComboBox<String>();
        cmbFiltroSede.setModel(new DefaultComboBoxModel<String>(new String[] {
            "Todas las sedes", "Clínica Girón", "PAS Nuevo Girón", "PAS Malpaso"
        }));
        cmbFiltroSede.setBackground(Color.WHITE);
        cmbFiltroSede.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        cmbFiltroSede.setBounds(250, 14, 145, 34);
        tabDirectorio.add(cmbFiltroSede);

        cmbFiltroEstado = new JComboBox<String>();
        cmbFiltroEstado.setModel(new DefaultComboBoxModel<String>(new String[] {
            "Todos los estados", "Sincronizado al día", "Auditoría pendiente",
            "Sin comunicación", "Auditoría con error", "Interrupción reportada"
        }));
        cmbFiltroEstado.setBackground(Color.WHITE);
        cmbFiltroEstado.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        cmbFiltroEstado.setBounds(404, 14, 180, 34);
        tabDirectorio.add(cmbFiltroEstado);

        JButton btnVerFicha = new JButton("Ver Ficha Técnica");
        btnVerFicha.setBackground(Color.decode("#2B3990"));
        btnVerFicha.setForeground(Color.WHITE);
        btnVerFicha.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnVerFicha.setFocusPainted(false);
        btnVerFicha.setBorderPainted(false);
        btnVerFicha.setOpaque(true);
        btnVerFicha.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnVerFicha.setBounds(604, 14, 160, 34);
        tabDirectorio.add(btnVerFicha);

        JButton btnSolicitarAuditoria = new JButton("Solicitar Auditoría Remota");
        btnSolicitarAuditoria.setBackground(Color.decode("#0095D9"));
        btnSolicitarAuditoria.setForeground(Color.WHITE);
        btnSolicitarAuditoria.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnSolicitarAuditoria.setFocusPainted(false);
        btnSolicitarAuditoria.setBorderPainted(false);
        btnSolicitarAuditoria.setOpaque(true);
        btnSolicitarAuditoria.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnSolicitarAuditoria.setBounds(774, 14, 236, 34);
        tabDirectorio.add(btnSolicitarAuditoria);

        String[] colEquipos = {
            "Código Activo", "Hostname", "Sede / Área", "Procesador / RAM", "Almacenamiento", "Última Auditoría", "Estado"
        };

        modeloEquipos = new DefaultTableModel(null, colEquipos) {
            private static final long serialVersionUID = 1L;
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };

        tablaEquipos = new JTable(modeloEquipos);
        tablaEquipos.setRowHeight(42);
        tablaEquipos.setShowVerticalLines(false);
        tablaEquipos.setGridColor(new Color(240, 243, 246));
        tablaEquipos.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        tablaEquipos.setSelectionBackground(new Color(232, 244, 252));
        tablaEquipos.setSelectionForeground(Color.BLACK);

        tablaEquipos.getColumnModel().getColumn(0).setPreferredWidth(95);
        tablaEquipos.getColumnModel().getColumn(1).setPreferredWidth(120);
        tablaEquipos.getColumnModel().getColumn(2).setPreferredWidth(165);
        tablaEquipos.getColumnModel().getColumn(3).setPreferredWidth(210);
        tablaEquipos.getColumnModel().getColumn(4).setPreferredWidth(165);
        tablaEquipos.getColumnModel().getColumn(5).setPreferredWidth(115);
        tablaEquipos.getColumnModel().getColumn(6).setPreferredWidth(140);

        JTableHeader header = tablaEquipos.getTableHeader();
        header.setPreferredSize(new Dimension(100, 36));
        header.setReorderingAllowed(false);
        header.setDefaultRenderer(new DefaultTableCellRenderer() {
            private static final long serialVersionUID = 1L;
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                    boolean isSelected, boolean hasFocus, int row, int column) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                lbl.setBackground(Color.decode("#2B3990"));
                lbl.setForeground(Color.WHITE);
                lbl.setFont(new Font("Segoe UI", Font.BOLD, 11));
                lbl.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 5));
                return lbl;
            }
        });

        RenderizadorEquipos renderEq = new RenderizadorEquipos();
        for (int i = 0; i < tablaEquipos.getColumnCount(); i++) {
            tablaEquipos.getColumnModel().getColumn(i).setCellRenderer(renderEq);
        }

        filtroEquipos = new TableRowSorter<>(modeloEquipos);
        tablaEquipos.setRowSorter(filtroEquipos);

        JScrollPane scrollDirectorio = new JScrollPane(tablaEquipos);
        scrollDirectorio.setBounds(16, 60, 994, 400);
        scrollDirectorio.getViewport().setBackground(Color.WHITE);
        scrollDirectorio.setBorder(new LineBorder(new Color(225, 230, 235), 1, true));
        tabDirectorio.add(scrollDirectorio);

        cargarEquiposIniciales();

        // Eventos de filtros del Directorio
        txtBuscarEquipo.addKeyListener(new KeyAdapter() {
            @Override
            public void keyReleased(KeyEvent e) { aplicarFiltrosDirectorio(); }
        });
        cmbFiltroSede.addActionListener(e -> aplicarFiltrosDirectorio());
        cmbFiltroEstado.addActionListener(e -> aplicarFiltrosDirectorio());

        // Botón Ver Ficha Técnica Completa
        btnVerFicha.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                int filaVista = tablaEquipos.getSelectedRow();
                if (filaVista == -1) {
                    JOptionPane.showMessageDialog(PanelInventario.this,
                            "Seleccione un computador del directorio para ver su ficha técnica.",
                            "Ficha Técnica", JOptionPane.WARNING_MESSAGE);
                    return;
                }
                int filaModelo = tablaEquipos.convertRowIndexToModel(filaVista);
                String codigo = modeloEquipos.getValueAt(filaModelo, 0).toString();
                Equipo eq = mapaEquipos.get(codigo);
                if (eq != null) {
                    JOptionPane.showMessageDialog(PanelInventario.this,
                            "FICHA TÉCNICA DEL ACTIVO: " + eq.getCodigoActivo() + "\n\n"
                                    + "• Hostname: " + eq.getHostname() + "\n"
                                    + "• Sede / Área: " + eq.getSede() + " - " + eq.getArea() + "\n"
                                    + "• Placa Base: " + eq.getPlacaBase() + "\n"
                                    + "• Serial Placa: " + eq.getSerialPlaca() + "\n"
                                    + "• UUID Sistema: " + eq.getUuidSistema() + "\n"
                                    + "• Procesador: " + eq.getProcesador() + "\n"
                                    + "• Memoria RAM: " + eq.getMemoriaRam() + "\n"
                                    + "• Almacenamiento: " + eq.getDiscos() + "\n"
                                    + "• Sistema Operativo: " + eq.getSistemaOperativo() + "\n"
                                    + "• Red: " + eq.getIpMac() + "\n"
                                    + "• Estado: " + eq.getEstadoSincronizacion() + " (" + eq.getUltimaAuditoria() + ")",
                            "Hoja de Vida de Equipo (RF-51)", JOptionPane.INFORMATION_MESSAGE);
                }
            }
        });

        // Botón Solicitar Auditoría Remota (RF-44)
        btnSolicitarAuditoria.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                int filaVista = tablaEquipos.getSelectedRow();
                if (filaVista == -1) {
                    JOptionPane.showMessageDialog(PanelInventario.this,
                            "Seleccione un equipo del directorio para programar su auditoría remota.",
                            "Auditoría Remota", JOptionPane.WARNING_MESSAGE);
                    return;
                }
                int filaModelo = tablaEquipos.convertRowIndexToModel(filaVista);
                String codigo = modeloEquipos.getValueAt(filaModelo, 0).toString();
                modeloEquipos.setValueAt("Auditoría pendiente", filaModelo, 6);
                if (mapaEquipos.containsKey(codigo)) {
                    mapaEquipos.get(codigo).setEstadoSincronizacion("Auditoría pendiente");
                }
                JOptionPane.showMessageDialog(PanelInventario.this,
                        "Solicitud de auditoría programada para " + codigo + ".\nEl agente ejecutará la lectura apenas se conecte (RF-44).",
                        "Auditoría Programada", JOptionPane.INFORMATION_MESSAGE);
            }
        });
    }

    private void cargarEquiposIniciales() {
        agregarEquipoAlDirectorio(crearEquipoEjemplo("PC-URG-01", "CLG-URG-01", "Clínica Girón", "Urgencias - Triage",
                "HP ProDesk 400 G7", "MXL12409A1", "Intel Core i5-10500", "16 GB DDR4", "512 GB SSD NVMe",
                "Windows 11 Pro (64 bits)", "IP: 192.168.10.21 | MAC: A4:BB:6D:11:22:33", "Sincronizado al día", "28/11/2026 08:00"));
        agregarEquipoAlDirectorio(crearEquipoEjemplo("PC-CEX-04", "CLG-CEX-04", "Clínica Girón", "Consulta Externa - Consultorio 4",
                "Lenovo ThinkCentre M720", "MJ0987K2", "Intel Core i3-9100", "8 GB DDR4", "500 GB HDD SATA",
                "Windows 10 Pro (64 bits)", "IP: 192.168.10.45 | MAC: 98:FA:9B:44:55:66", "Auditoría pendiente", "25/11/2026 14:20"));
        agregarEquipoAlDirectorio(crearEquipoEjemplo("PC-MAL-02", "PAS-MAL-02", "PAS Malpaso", "Facturación",
                "Dell OptiPlex 3080", "9K72LP3", "Intel Core i5-10400", "8 GB DDR4", "256 GB SSD SATA",
                "Windows 11 Pro (64 bits)", "IP: 192.168.20.12 | MAC: D0:94:66:77:88:99", "Sin comunicación", "19/11/2026 09:15"));
        agregarEquipoAlDirectorio(crearEquipoEjemplo("PC-NGI-01", "PAS-NGI-01", "PAS Nuevo Girón", "Laboratorio",
                "HP All-in-One 200 G4", "NO DISPONIBLE", "Intel Core i5-10210U", "8 GB DDR4", "1 TB HDD SATA",
                "Windows 10 Pro (64 bits)", "IP: 192.168.30.10 | MAC: 1C:69:7A:AA:BB:CC", "Interrupción reportada", "27/11/2026 17:40"));
    }

    private Equipo crearEquipoEjemplo(String cod, String host, String sede, String area, String placa, String serial,
            String cpu, String ram, String disco, String so, String red, String estado, String fecha) {
        Equipo e = new Equipo();
        e.setCodigoActivo(cod);
        e.setHostname(host);
        e.setSede(sede);
        e.setArea(area);
        e.setPlacaBase(placa);
        e.setSerialPlaca(serial);
        e.setUuidSistema("AUTO-" + cod);
        e.setProcesador(cpu);
        e.setMemoriaRam(ram);
        e.setDiscos(disco);
        e.setSistemaOperativo(so);
        e.setIpMac(red);
        e.setEstadoSincronizacion(estado);
        e.setUltimaAuditoria(fecha);
        return e;
    }

    /**
     * Inserta o actualiza el equipo evitando duplicados por Hostname (RF-48)
     */
    private void agregarEquipoAlDirectorio(Equipo eq) {
        for (int i = 0; i < modeloEquipos.getRowCount(); i++) {
            String hostExistente = modeloEquipos.getValueAt(i, 1).toString();
            if (hostExistente.equalsIgnoreCase(eq.getHostname())) {
                String codigoOriginal = modeloEquipos.getValueAt(i, 0).toString();
                eq.setCodigoActivo(codigoOriginal);
                mapaEquipos.put(codigoOriginal, eq);
                modeloEquipos.setValueAt(eq.getProcesador() + " | " + eq.getMemoriaRam(), i, 3);
                modeloEquipos.setValueAt(eq.getDiscos(), i, 4);
                modeloEquipos.setValueAt(eq.getUltimaAuditoria(), i, 5);
                modeloEquipos.setValueAt(eq.getEstadoSincronizacion(), i, 6);
                return;
            }
        }
        mapaEquipos.put(eq.getCodigoActivo(), eq);
        modeloEquipos.addRow(new Object[] {
            eq.getCodigoActivo(),
            eq.getHostname(),
            eq.getSede() + " | " + eq.getArea(),
            eq.getProcesador() + " | " + eq.getMemoriaRam(),
            eq.getDiscos(),
            eq.getUltimaAuditoria(),
            eq.getEstadoSincronizacion()
        });
    }

    private void aplicarFiltrosDirectorio() {
        List<RowFilter<Object, Object>> filtros = new ArrayList<>();
        String texto = txtBuscarEquipo.getText().trim();
        String sede = cmbFiltroSede.getSelectedItem().toString();
        String estado = cmbFiltroEstado.getSelectedItem().toString();

        if (!texto.isEmpty()) {
            filtros.add(RowFilter.regexFilter("(?i)" + texto));
        }
        if (!sede.equals("Todas las sedes")) {
            filtros.add(RowFilter.regexFilter("(?i)" + sede, 2));
        }
        if (!estado.equals("Todos los estados")) {
            filtros.add(RowFilter.regexFilter("(?i)^" + estado + "$", 6));
        }
        filtroEquipos.setRowFilter(filtros.isEmpty() ? null : RowFilter.andFilter(filtros));
    }

    /**
     * Entrega la lista de códigos de activos para el selector "Equipo Vinculado" de PanelDetallesTicket (RF-33)
     */
    public String[] obtenerListaCodigosEquipos() {
        List<String> codigos = new ArrayList<>();
        codigos.add("Sin asignar");
        for (Equipo e : mapaEquipos.values()) {
            codigos.add(e.getCodigoActivo() + " (" + e.getHostname() + ")");
        }
        return codigos.toArray(new String[0]);
    }

    private void ejecutarEscaneoRealEnSegundoPlano() {
        btnIniciarEscaneo.setEnabled(false);
        btnIniciarEscaneo.setText("Escaneando hardware...");
        consolaTerminal.setText("");

        Color blanco = Color.decode("#E5E7EB");
        Color azul = Color.decode("#60A5FA");
        Color amarillo = Color.decode("#FACC15");
        Color verde = Color.decode("#4ADE80");
        Color fondoVerdeExito = Color.decode("#166534");

        SwingWorker<Equipo, LineaConsola> trabajador = new SwingWorker<Equipo, LineaConsola>() {
            @Override
            protected Equipo doInBackground() throws Exception {
                publish(new LineaConsola("Iniciando auditoría de hardware local (Clínica Girón)...\n", blanco, null, false));
                publish(new LineaConsola("[EN ESPERA] Conectando con los sensores del equipo...\n", azul, null, false));

                String hostname = RecolectorInventario.obtenerNombreEquipo();
                String red = RecolectorInventario.obtenerRedIpMac();
                String so = RecolectorInventario.obtenerSistemaOperativo();
                publish(new LineaConsola("> Equipo: " + hostname + " | " + so + "\n", verde, null, false));
                publish(new LineaConsola("> Red: " + red + "\n", verde, null, false));

                publish(new LineaConsola("[CARGANDO] Extrayendo información de placa base y serial...\n", amarillo, null, false));
                String placa = RecolectorInventario.obtenerPlacaBase();
                String serial = RecolectorInventario.obtenerSerialPlaca();
                String uuid = RecolectorInventario.obtenerUuidSistema();
                publish(new LineaConsola("> Placa Base: " + placa + " | Serial: " + serial + "\n", verde, null, false));
                publish(new LineaConsola("> UUID Sistema: " + uuid + "\n", verde, null, false));

                publish(new LineaConsola("[CARGANDO] Leyendo microprocesador y memoria RAM...\n", amarillo, null, false));
                String cpu = RecolectorInventario.obtenerProcesador();
                String ram = RecolectorInventario.obtenerMemoriaRAM();
                publish(new LineaConsola("> CPU: " + cpu + "\n", verde, null, false));
                publish(new LineaConsola("> RAM: " + ram + "\n", verde, null, false));

                publish(new LineaConsola("[DESCARGANDO] Sincronizando unidades de almacenamiento...\n", amarillo, null, false));
                List<String> discos = RecolectorInventario.obtenerDiscosAlmacenamiento();
                for (String disco : discos) {
                    publish(new LineaConsola("> Disco: " + disco + "\n", verde, null, false));
                }

                publish(new LineaConsola("\n", blanco, null, false));
                publish(new LineaConsola(" [✔] DATOS DESCARGADOS Y REGISTRADOS EN EL DIRECTORIO DE EQUIPOS. \n", Color.WHITE, fondoVerdeExito, true));

                Equipo equipoLocal = new Equipo();
                equipoLocal.setCodigoActivo("PC-LOC-0" + (mapaEquipos.size() + 1));
                equipoLocal.setHostname(hostname);
                equipoLocal.setSede("Clínica Girón");
                equipoLocal.setArea("Soporte TI (Escaneo Local)");
                equipoLocal.setPlacaBase(placa);
                equipoLocal.setSerialPlaca(serial);
                equipoLocal.setUuidSistema(uuid);
                equipoLocal.setProcesador(cpu);
                equipoLocal.setMemoriaRam(ram);
                equipoLocal.setDiscos(String.join(" | ", discos));
                equipoLocal.setSistemaOperativo(so);
                equipoLocal.setIpMac(red);
                equipoLocal.setEstadoSincronizacion("Sincronizado al día");
                equipoLocal.setUltimaAuditoria(LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")));
                return equipoLocal;
            }

            @Override
            protected void process(List<LineaConsola> bloques) {
                for (LineaConsola linea : bloques) {
                    agregarLineaConsola(linea.texto, linea.colorTexto, linea.colorFondo, linea.negrita);
                }
            }

            @Override
            protected void done() {
                try {
                    Equipo resultado = get();
                    if (resultado != null) {
                        agregarEquipoAlDirectorio(resultado);
                    }
                } catch (Exception ex) {
                    ex.printStackTrace();
                }
                btnIniciarEscaneo.setEnabled(true);
                btnIniciarEscaneo.setText("►  Iniciar Escaneo del Sistema");
            }
        };

        trabajador.execute();
    }

    private void agregarLineaConsola(String texto, Color colorTexto, Color colorFondo, boolean negrita) {
        SimpleAttributeSet estilo = new SimpleAttributeSet();
        StyleConstants.setForeground(estilo, colorTexto);
        StyleConstants.setBold(estilo, negrita);
        StyleConstants.setFontFamily(estilo, "Consolas");
        StyleConstants.setFontSize(estilo, 12);
        if (colorFondo != null) {
            StyleConstants.setBackground(estilo, colorFondo);
        }
        try {
            docConsola.insertString(docConsola.getLength(), texto, estilo);
            consolaTerminal.setCaretPosition(docConsola.getLength());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public BarraSuperior getBarraSuperior() {
        return barraSuperior;
    }

    private class RenderizadorEquipos extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean isSelected, boolean hasFocus, int row, int column) {
            JLabel celda = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            String texto = (value != null) ? value.toString() : "";
            celda.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 5));
            celda.setFont(new Font("Segoe UI", Font.PLAIN, 11));
            celda.setForeground(new Color(55, 65, 81));
            celda.setBackground(isSelected ? new Color(232, 244, 252) : Color.WHITE);

            if (column == 0) {
                celda.setForeground(Color.decode("#2B3990"));
                celda.setFont(new Font("Segoe UI", Font.BOLD, 12));
            } else if (column == 6) {
                String bg = "#F1F5F9", fg = "#475569";
                if (texto.equalsIgnoreCase("Sincronizado al día")) {
                    bg = "#DCFCE7"; fg = "#16A34A";
                } else if (texto.equalsIgnoreCase("Auditoría pendiente")) {
                    bg = "#DBEAFE"; fg = "#2563EB";
                } else if (texto.equalsIgnoreCase("Sin comunicación")) {
                    bg = "#FEF3C7"; fg = "#B45309";
                } else {
                    bg = "#FEE2E2"; fg = "#DC2626";
                }
                celda.setText("<html><span style='background-color:" + bg + "; color:" + fg
                        + "; font-weight:bold; padding:2px 6px;'>" + texto + "</span></html>");
            }
            return celda;
        }
    }
}