package com.netcom.agente.ui;

import com.netcom.agente.model.CatalogosRemotos.AreaItem;
import com.netcom.agente.model.CatalogosRemotos.SedeItem;
import com.netcom.agente.model.DatosHardware;
import com.netcom.agente.service.PortalApiClient;
import com.netcom.agente.service.PortalApiClient.RespuestaSincronizacion;
import com.netcom.agente.service.RecolectorHardwareWindows;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;

/**
 * Interfaz Swing corporativa del Agente Local de Inventario NETCOM (RNF-23, RF-45, RF-46, RNF-45).
 */
public class VentanaAgenteInventario extends JFrame {

    private static final long serialVersionUID = 1L;

    // Paleta oficial NETCOM (RNF-23)
    private static final Color COLOR_BG = Color.decode("#F4F9FB");
    private static final Color COLOR_INDIGO = Color.decode("#2B3990");
    private static final Color COLOR_CYAN = Color.decode("#0095D9");
    private static final Color COLOR_GREEN = Color.decode("#8BC53F");
    private static final Color COLOR_BORDER = Color.decode("#DCE6EE");

    private static final DateTimeFormatter HORA_FMT = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final PortalApiClient apiClient = new PortalApiClient();
    private final RecolectorHardwareWindows recolector = new RecolectorHardwareWindows();

    private JTextField txtUrl;
    private JTextField txtUsuario;
    private JPasswordField txtClave;
    private JButton btnConectar;
    private JComboBox<SedeItem> cmbSede;
    private JComboBox<AreaItem> cmbArea;

    private JButton btnEscanear;
    private JButton btnSincronizar;
    private JButton btnReportarFallo;
    private JProgressBar barraProgreso;

    private DefaultTableModel modeloHardware;
    private JTextArea txtConsola;

    private DatosHardware ultimoHardware;
    private boolean escaneoEnProgreso = false;

    public VentanaAgenteInventario() {
        setTitle("NETCOM | Agente Local de Inventario (Clínica Girón)");
        setSize(900, 720);
        setMinimumSize(new Dimension(780, 620));
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);

        // RF-46: Impide cierre accidental mientras se ejecuta una lectura de hardware
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                if (escaneoEnProgreso) {
                    JOptionPane.showMessageDialog(
                            VentanaAgenteInventario.this,
                            "Hay una auditoría de hardware en curso. Puede minimizar la ventana, pero no cerrarla hasta finalizar (RF-46).",
                            "Auditoría en Curso",
                            JOptionPane.WARNING_MESSAGE
                    );
                } else {
                    dispose();
                    System.exit(0);
                }
            }
        });

        construirInterfaz();
        agregarLog("Agente iniciado. Configure la URL y credenciales TI para cargar las sedes y áreas.");
    }

    private void construirInterfaz() {
        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBackground(COLOR_BG);
        setContentPane(root);

        // 1. Cabecera corporativa (#2B3990)
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(COLOR_INDIGO);
        header.setBorder(new EmptyBorder(14, 20, 14, 20));

        JLabel lblTitulo = new JLabel("NETCOM | Agente Local de Inventario de Hardware");
        lblTitulo.setForeground(Color.WHITE);
        lblTitulo.setFont(new Font("Segoe UI", Font.BOLD, 17));

        JLabel lblSubtitulo = new JLabel("Clínica Girón  •  PAS Nuevo Girón  •  PAS Malpaso  (Windows 10/11)");
        lblSubtitulo.setForeground(Color.decode("#D2E1F5"));
        lblSubtitulo.setFont(new Font("Segoe UI", Font.PLAIN, 12));

        JPanel titulos = new JPanel(new BorderLayout(0, 2));
        titulos.setOpaque(false);
        titulos.add(lblTitulo, BorderLayout.NORTH);
        titulos.add(lblSubtitulo, BorderLayout.SOUTH);
        header.add(titulos, BorderLayout.WEST);
        root.add(header, BorderLayout.NORTH);

        // 2. Contenido central con tarjetas
        JPanel contenido = new JPanel(new BorderLayout(0, 12));
        contenido.setOpaque(false);
        contenido.setBorder(new EmptyBorder(0, 16, 16, 16));
        root.add(contenido, BorderLayout.CENTER);

        contenido.add(crearPanelConexion(), BorderLayout.NORTH);
        contenido.add(crearPanelHardware(), BorderLayout.CENTER);
        contenido.add(crearPanelConsola(), BorderLayout.SOUTH);
    }

    private JPanel crearPanelConexion() {
        JPanel card = crearTarjeta("1. Conexión al Portal Web y Ubicación del Equipo");
        JPanel grid = new JPanel(new GridBagLayout());
        grid.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 6, 4, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        txtUrl = new JTextField("http://localhost:8080");
        txtUsuario = new JTextField("admin");
        txtClave = new JPasswordField();

        btnConectar = crearBoton("Conectar y Cargar Sedes/Áreas", COLOR_CYAN, Color.WHITE);
        btnConectar.addActionListener(e -> ejecutarCargaCatalogos());

        cmbSede = new JComboBox<>();
        cmbArea = new JComboBox<>();
        cmbSede.addActionListener(e -> actualizarComboAreas());

        // Fila 1: URL, Usuario, Contraseña
        gbc.gridy = 0;
        gbc.gridx = 0; gbc.weightx = 0.0; grid.add(crearEtiqueta("URL Servidor:"), gbc);
        gbc.gridx = 1; gbc.weightx = 0.45; grid.add(txtUrl, gbc);
        gbc.gridx = 2; gbc.weightx = 0.0; grid.add(crearEtiqueta("Usuario TI:"), gbc);
        gbc.gridx = 3; gbc.weightx = 0.25; grid.add(txtUsuario, gbc);
        gbc.gridx = 4; gbc.weightx = 0.0; grid.add(crearEtiqueta("Contraseña:"), gbc);
        gbc.gridx = 5; gbc.weightx = 0.30; grid.add(txtClave, gbc);

        // Fila 2: Botón conectar + Sede + Área
        gbc.gridy = 1;
        gbc.gridx = 0; gbc.gridwidth = 2; gbc.weightx = 0.35; grid.add(btnConectar, gbc);
        gbc.gridwidth = 1;
        gbc.gridx = 2; gbc.weightx = 0.0; grid.add(crearEtiqueta("Sede:"), gbc);
        gbc.gridx = 3; gbc.weightx = 0.30; grid.add(cmbSede, gbc);
        gbc.gridx = 4; gbc.weightx = 0.0; grid.add(crearEtiqueta("Área:"), gbc);
        gbc.gridx = 5; gbc.weightx = 0.35; grid.add(cmbArea, gbc);

        card.add(grid, BorderLayout.CENTER);
        return card;
    }

    private JPanel crearPanelHardware() {
        JPanel card = crearTarjeta("2. Auditoría de Hardware Local y Sincronización");

        JPanel barraAcciones = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        barraAcciones.setOpaque(false);

        btnEscanear = crearBoton("Escanear Hardware de este Equipo", COLOR_CYAN, Color.WHITE);
        btnEscanear.addActionListener(e -> ejecutarEscaneoHardware());

        btnSincronizar = crearBoton("Sincronizar con Portal NETCOM", COLOR_GREEN, Color.WHITE);
        btnSincronizar.setEnabled(false);
        btnSincronizar.addActionListener(e -> ejecutarSincronizacion());

        btnReportarFallo = crearBoton("Reportar Error / Interrupción", Color.decode("#FEE2E2"), Color.decode("#DC2626"));
        btnReportarFallo.addActionListener(e -> ejecutarReporteFallo());

        barraProgreso = new JProgressBar();
        barraProgreso.setPreferredSize(new Dimension(170, 22));
        barraProgreso.setVisible(false);

        barraAcciones.add(btnEscanear);
        barraAcciones.add(btnSincronizar);
        barraAcciones.add(btnReportarFallo);
        barraAcciones.add(barraProgreso);

        modeloHardware = new DefaultTableModel(new Object[] { "Componente", "Valor Detectado" }, 0) {
            private static final long serialVersionUID = 1L;
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        JTable tabla = new JTable(modeloHardware);
        tabla.setRowHeight(26);
        tabla.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        tabla.getColumnModel().getColumn(0).setPreferredWidth(190);
        tabla.getColumnModel().getColumn(1).setPreferredWidth(620);

        JTableHeader th = tabla.getTableHeader();
        th.setBackground(COLOR_INDIGO);
        th.setForeground(Color.WHITE);
        th.setFont(new Font("Segoe UI", Font.BOLD, 12));
        th.setReorderingAllowed(false);

        JScrollPane scrollTabla = new JScrollPane(tabla);
        scrollTabla.setBorder(new LineBorder(COLOR_BORDER, 1));
        scrollTabla.getViewport().setBackground(Color.WHITE);

        JPanel centro = new JPanel(new BorderLayout(0, 8));
        centro.setOpaque(false);
        centro.add(barraAcciones, BorderLayout.NORTH);
        centro.add(scrollTabla, BorderLayout.CENTER);

        card.add(centro, BorderLayout.CENTER);
        return card;
    }

    private JPanel crearPanelConsola() {
        JPanel card = crearTarjeta("3. Registro de Actividad del Agente");
        txtConsola = new JTextArea(6, 60);
        txtConsola.setEditable(false);
        txtConsola.setBackground(Color.decode("#111827"));
        txtConsola.setForeground(Color.decode("#E5E7EB"));
        txtConsola.setFont(new Font("Consolas", Font.PLAIN, 12));
        txtConsola.setBorder(new EmptyBorder(8, 10, 8, 10));

        JScrollPane scroll = new JScrollPane(txtConsola);
        scroll.setBorder(new LineBorder(Color.decode("#1F2937"), 1));
        card.add(scroll, BorderLayout.CENTER);
        return card;
    }

    private void ejecutarCargaCatalogos() {
        String url = txtUrl.getText().trim();
        String usuario = txtUsuario.getText().trim();
        String clave = new String(txtClave.getPassword());

        if (url.isEmpty() || usuario.isEmpty() || clave.isEmpty()) {
            mostrarError("Ingrese la URL del servidor, usuario TI y contraseña.");
            return;
        }

        btnConectar.setEnabled(false);
        agregarLog("Conectando a " + url + "/api/agente/catalogos ...");

        new SwingWorker<List<SedeItem>, Void>() {
            @Override
            protected List<SedeItem> doInBackground() throws Exception {
                return apiClient.cargarCatalogos(url, usuario, clave);
            }

            @Override
            protected void done() {
                btnConectar.setEnabled(true);
                try {
                    List<SedeItem> sedes = get();
                    cmbSede.removeAllItems();
                    for (SedeItem s : sedes) {
                        cmbSede.addItem(s);
                    }
                    actualizarComboAreas();
                    agregarLog("Conexión exitosa. Se cargaron " + sedes.size() + " sede(s) activas.");
                } catch (Exception ex) {
                    String msg = extraerMensajeError(ex);
                    agregarLog("ERROR de conexión: " + msg);
                    mostrarError(msg);
                }
            }
        }.execute();
    }

    private void actualizarComboAreas() {
        cmbArea.removeAllItems();
        cmbArea.addItem(AreaItem.SIN_AREA);
        SedeItem sede = (SedeItem) cmbSede.getSelectedItem();
        if (sede != null && sede.areas() != null) {
            for (AreaItem area : sede.areas()) {
                cmbArea.addItem(area);
            }
        }
    }

    private void ejecutarEscaneoHardware() {
        escaneoEnProgreso = true;
        btnEscanear.setEnabled(false);
        btnSincronizar.setEnabled(false);
        barraProgreso.setIndeterminate(true);
        barraProgreso.setVisible(true);
        modeloHardware.setRowCount(0);
        agregarLog("Iniciando auditoría local de hardware (PowerShell CIM/WMI)...");

        new SwingWorker<DatosHardware, String>() {
            @Override
            protected DatosHardware doInBackground() {
                return recolector.recolectar(this::publish);
            }

            @Override
            protected void process(List<String> chunks) {
                for (String msg : chunks) {
                    agregarLog("  > " + msg);
                }
            }

            @Override
            protected void done() {
                escaneoEnProgreso = false;
                btnEscanear.setEnabled(true);
                barraProgreso.setIndeterminate(false);
                barraProgreso.setVisible(false);
                try {
                    ultimoHardware = get();
                    poblarTablaHardware(ultimoHardware);
                    btnSincronizar.setEnabled(true);
                    agregarLog("Escaneo finalizado. Equipo detectado: " + ultimoHardware.hostname()
                            + " (UUID: " + ultimoHardware.uuidSistema() + ").");
                } catch (Exception ex) {
                    String msg = extraerMensajeError(ex);
                    agregarLog("ERROR durante lectura de hardware: " + msg);
                    mostrarError("Ocurrió un error al leer el hardware: " + msg);
                }
            }
        }.execute();
    }

    private void ejecutarSincronizacion() {
        if (ultimoHardware == null) {
            mostrarError("Primero ejecute el escaneo de hardware de este equipo.");
            return;
        }
        SedeItem sede = (SedeItem) cmbSede.getSelectedItem();
        if (sede == null) {
            mostrarError("Primero conéctese al portal y seleccione la Sede institucional.");
            return;
        }
        AreaItem area = (AreaItem) cmbArea.getSelectedItem();
        Long areaId = (area != null) ? area.id() : null;

        String url = txtUrl.getText().trim();
        String usuario = txtUsuario.getText().trim();
        String clave = new String(txtClave.getPassword());

        btnSincronizar.setEnabled(false);
        barraProgreso.setIndeterminate(true);
        barraProgreso.setVisible(true);
        agregarLog("Enviando inventario al portal NETCOM...");

        new SwingWorker<RespuestaSincronizacion, Void>() {
            @Override
            protected RespuestaSincronizacion doInBackground() throws Exception {
                return apiClient.sincronizarEquipo(url, usuario, clave, ultimoHardware, sede.id(), areaId);
            }

            @Override
            protected void done() {
                btnSincronizar.setEnabled(true);
                barraProgreso.setIndeterminate(false);
                barraProgreso.setVisible(false);
                try {
                    RespuestaSincronizacion resp = get();
                    String resumen = "Código de Activo: " + resp.codigoActivo()
                            + "\nOperación: " + resp.accion()
                            + "\nCambios de hardware detectados: " + resp.cambiosDetectados()
                            + "\nDetalle: " + resp.mensaje();
                    agregarLog("SINCRONIZADO OK -> " + resp.codigoActivo() + " [" + resp.accion()
                            + "] | Cambios detectados: " + resp.cambiosDetectados());
                    JOptionPane.showMessageDialog(
                            VentanaAgenteInventario.this,
                            resumen,
                            "Sincronización Exitosa",
                            JOptionPane.INFORMATION_MESSAGE
                    );
                } catch (Exception ex) {
                    String msg = extraerMensajeError(ex);
                    agregarLog("ERROR al sincronizar: " + msg);
                    mostrarError(msg);
                }
            }
        }.execute();
    }

    private void ejecutarReporteFallo() {
        String url = txtUrl.getText().trim();
        String usuario = txtUsuario.getText().trim();
        String clave = new String(txtClave.getPassword());

        if (url.isEmpty() || usuario.isEmpty() || clave.isEmpty()) {
            mostrarError("Ingrese la URL y credenciales TI para reportar el estado al portal.");
            return;
        }

        String[] opciones = { "AUDITORIA_CON_ERROR", "INTERRUPCION_REPORTADA" };
        String estado = (String) JOptionPane.showInputDialog(
                this,
                "Seleccione el tipo de incidencia a reportar al portal:",
                "Reportar Estado del Agente (RF-47 / RF-50)",
                JOptionPane.QUESTION_MESSAGE,
                null,
                opciones,
                opciones[0]
        );
        if (estado == null) {
            return;
        }

        String detalle = JOptionPane.showInputDialog(
                this,
                "Describa brevemente el error o interrupción presentada:",
                "Detalle del Reporte",
                JOptionPane.PLAIN_MESSAGE
        );
        if (detalle == null || detalle.isBlank()) {
            return;
        }

        String uuid = (ultimoHardware != null && ultimoHardware.uuidSistema() != null)
                ? ultimoHardware.uuidSistema()
                : "NO-DETECTADO-" + System.getProperty("user.name", "LOCAL");

        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() throws Exception {
                return apiClient.reportarEstado(url, usuario, clave, uuid, estado, detalle.trim());
            }

            @Override
            protected void done() {
                try {
                    String resp = get();
                    agregarLog("Estado " + estado + " reportado correctamente: " + resp);
                    JOptionPane.showMessageDialog(
                            VentanaAgenteInventario.this,
                            resp,
                            "Reporte Enviado",
                            JOptionPane.INFORMATION_MESSAGE
                    );
                } catch (Exception ex) {
                    String msg = extraerMensajeError(ex);
                    agregarLog("ERROR al reportar estado: " + msg);
                    mostrarError(msg);
                }
            }
        }.execute();
    }

    private void poblarTablaHardware(DatosHardware hw) {
        modeloHardware.setRowCount(0);
        modeloHardware.addRow(new Object[] { "Hostname (Nombre de Red)", hw.hostname() });
        modeloHardware.addRow(new Object[] { "UUID del Sistema", hw.uuidSistema() });
        modeloHardware.addRow(new Object[] { "Serial de Placa Base", hw.serialPlaca() });
        modeloHardware.addRow(new Object[] { "Placa Base (Fabricante/Modelo)", hw.placaBase() });
        modeloHardware.addRow(new Object[] { "Procesador (CPU)", hw.procesador() });
        modeloHardware.addRow(new Object[] { "Memoria RAM", hw.memoriaRam() });
        modeloHardware.addRow(new Object[] { "Almacenamiento (Discos)", hw.almacenamiento() });
        modeloHardware.addRow(new Object[] { "Sistema Operativo", hw.sistemaOperativo() });
        modeloHardware.addRow(new Object[] { "Dirección IP (IPv4)", hw.direccionIp() });
        modeloHardware.addRow(new Object[] { "Dirección MAC", hw.direccionMac() });
    }

    private JPanel crearTarjeta(String titulo) {
        JPanel card = new JPanel(new BorderLayout(0, 8));
        card.setBackground(Color.WHITE);
        card.setBorder(new CompoundBorder(
                new LineBorder(COLOR_BORDER, 1, true),
                new EmptyBorder(10, 14, 12, 14)
        ));

        JLabel lbl = new JLabel(titulo);
        lbl.setForeground(COLOR_INDIGO);
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 13));
        card.add(lbl, BorderLayout.NORTH);
        return card;
    }

    private JLabel crearEtiqueta(String texto) {
        JLabel lbl = new JLabel(texto);
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lbl.setForeground(Color.decode("#374151"));
        return lbl;
    }

    private JButton crearBoton(String texto, Color fondo, Color frente) {
        JButton btn = new JButton(texto);
        btn.setBackground(fondo);
        btn.setForeground(frente);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btn.setFocusPainted(false);
        btn.setOpaque(true);
        btn.setBorder(new EmptyBorder(8, 14, 8, 14));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btn;
    }

    private void agregarLog(String mensaje) {
        txtConsola.append("[" + LocalTime.now().format(HORA_FMT) + "] " + mensaje + "\n");
        txtConsola.setCaretPosition(txtConsola.getDocument().getLength());
    }

    private void mostrarError(String mensaje) {
        JOptionPane.showMessageDialog(this, mensaje, "Aviso del Agente NETCOM", JOptionPane.ERROR_MESSAGE);
    }

    private String extraerMensajeError(Exception ex) {
        Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
        return cause.getMessage() != null ? cause.getMessage() : cause.toString();
    }
}
