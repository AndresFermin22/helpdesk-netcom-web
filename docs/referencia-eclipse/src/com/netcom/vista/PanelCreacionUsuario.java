package com.netcom.vista;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.border.LineBorder;

import com.netcom.modelo.Usuario;
import com.netcom.utilidades.CatalogoClinica;

public class PanelCreacionUsuario extends JPanel {

    private static final long serialVersionUID = 1L;

    private BarraSuperior barraSuperior;
    private JLabel lblTitulo;
    private JButton btnCrearUsuario;

    // Los 10 campos exigidos por RF-13
    private JTextField txtNombresApellidos;
    private JTextField txtCedula;
    private JTextField txtNombreUsuario;
    private JTextField txtCorreo;
    private JComboBox<String> cmbSede;
    private JComboBox<String> cmbArea;
    private JTextField txtCargo;
    private JTextField txtJefeInmediato;
    private JComboBox<String> cmbRol;
    private JTextField txtContrasenaTemporal;

    private int filaUsuarioEditando = -1;
    private ventanaPrincipal marcoPadre;

    public PanelCreacionUsuario(ventanaPrincipal marcoPadre) {
        this.marcoPadre = marcoPadre;

        setBackground(Color.decode("#F4F9FB"));
        setSize(1100, 680);
        setLayout(null);

        barraSuperior = new BarraSuperior(marcoPadre);
        add(barraSuperior);

        // Tarjeta ampliada a 760x510 para alojar limpiamente las 5 filas (2 columnas)
        JPanel panelTarjeta = new JPanel();
        panelTarjeta.setBackground(Color.WHITE);
        panelTarjeta.setBounds(170, 82, 760, 515);
        panelTarjeta.setBorder(new LineBorder(new Color(224, 224, 224), 1, true));
        panelTarjeta.setLayout(null);
        add(panelTarjeta);

        lblTitulo = new JLabel("Gestión de Accesos");
        lblTitulo.setForeground(new Color(33, 33, 33));
        lblTitulo.setFont(new Font("Segoe UI", Font.BOLD, 19));
        lblTitulo.setBounds(35, 18, 420, 26);
        panelTarjeta.add(lblTitulo);

        JLabel lblSubtitulo = new JLabel("Registro y actualización completa de colaboradores (RF-13 / RF-15)");
        lblSubtitulo.setForeground(new Color(130, 130, 130));
        lblSubtitulo.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblSubtitulo.setBounds(35, 44, 450, 18);
        panelTarjeta.add(lblSubtitulo);

        JLabel lblBadgeAdmin = new JLabel("Solo Administradores", SwingConstants.CENTER);
        lblBadgeAdmin.setOpaque(true);
        lblBadgeAdmin.setBackground(Color.decode("#004A8F"));
        lblBadgeAdmin.setForeground(Color.WHITE);
        lblBadgeAdmin.setFont(new Font("Segoe UI", Font.BOLD, 10));
        lblBadgeAdmin.setBounds(600, 24, 125, 22);
        panelTarjeta.add(lblBadgeAdmin);

        // --- FILA 1: Nombres y Apellidos | Cédula ---
        panelTarjeta.add(crearEtiqueta("Nombres y Apellidos *", 35, 78));
        txtNombresApellidos = crearCampoTexto(35, 96, 330);
        panelTarjeta.add(txtNombresApellidos);

        panelTarjeta.add(crearEtiqueta("Número de Cédula *", 395, 78));
        txtCedula = crearCampoTexto(395, 96, 330);
        panelTarjeta.add(txtCedula);

        // --- FILA 2: Usuario de Red | Correo Institucional ---
        panelTarjeta.add(crearEtiqueta("Nombre de Usuario (Red) *", 35, 144));
        txtNombreUsuario = crearCampoTexto(35, 162, 330);
        panelTarjeta.add(txtNombreUsuario);

        panelTarjeta.add(crearEtiqueta("Correo Institucional *", 395, 144));
        txtCorreo = crearCampoTexto(395, 162, 330);
        panelTarjeta.add(txtCorreo);

        // --- FILA 3: Sede | Área / Departamento ---
        panelTarjeta.add(crearEtiqueta("Sede Institucional *", 35, 210));
        cmbSede = new JComboBox<String>();
        cmbSede.setModel(new DefaultComboBoxModel<String>(new String[] {
            "Clínica Girón", "PAS Nuevo Girón", "PAS Malpaso"
        }));
        cmbSede.setBackground(Color.WHITE);
        cmbSede.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        cmbSede.setBounds(35, 228, 330, 34);
        panelTarjeta.add(cmbSede);

        panelTarjeta.add(crearEtiqueta("Área / Departamento *", 395, 210));
        cmbArea = new JComboBox<String>();
        cmbArea.setModel(new DefaultComboBoxModel<String>(CatalogoClinica.obtenerAreasClinicas(false)));
        cmbArea.setBackground(Color.WHITE);
        cmbArea.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        cmbArea.setBounds(395, 228, 330, 34);
        panelTarjeta.add(cmbArea);

        // --- FILA 4: Cargo | Jefe Inmediato ---
        panelTarjeta.add(crearEtiqueta("Cargo Institucional *", 35, 276));
        txtCargo = crearCampoTexto(35, 294, 330);
        txtCargo.setToolTipText("Ej: Médico General, Auxiliar de Enfermería, Facturador");
        panelTarjeta.add(txtCargo);

        panelTarjeta.add(crearEtiqueta("Jefe Inmediato (Opcional)", 395, 276));
        txtJefeInmediato = crearCampoTexto(395, 294, 330);
        txtJefeInmediato.setToolTipText("Ej: Coordinador de Urgencias");
        panelTarjeta.add(txtJefeInmediato);

        // --- FILA 5: Rol de Sistema | Contraseña Temporal ---
        panelTarjeta.add(crearEtiqueta("Rol de Sistema *", 35, 342));
        cmbRol = new JComboBox<String>();
        cmbRol.setModel(new DefaultComboBoxModel<String>(new String[] {
            "Usuario Estándar", "Ingeniero de Soporte", "Administrador de TI"
        }));
        cmbRol.setBackground(Color.WHITE);
        cmbRol.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        cmbRol.setBounds(35, 360, 330, 34);
        panelTarjeta.add(cmbRol);

        panelTarjeta.add(crearEtiqueta("Contraseña Temporal / Código Inicial *", 395, 342));
        txtContrasenaTemporal = crearCampoTexto(395, 360, 330);
        panelTarjeta.add(txtContrasenaTemporal);

        // --- FILA 6: Botones Cancelar y Crear/Guardar ---
        JButton btnCancelar = new JButton("Cancelar");
        btnCancelar.setBackground(Color.WHITE);
        btnCancelar.setForeground(new Color(66, 66, 66));
        btnCancelar.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnCancelar.setBorder(new LineBorder(new Color(210, 215, 220), 1, true));
        btnCancelar.setFocusPainted(false);
        btnCancelar.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnCancelar.setBounds(470, 440, 105, 38);
        panelTarjeta.add(btnCancelar);

        btnCrearUsuario = new JButton("Crear Usuario");
        btnCrearUsuario.setBackground(Color.decode("#004A8F"));
        btnCrearUsuario.setForeground(Color.WHITE);
        btnCrearUsuario.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnCrearUsuario.setFocusPainted(false);
        btnCrearUsuario.setBorderPainted(false);
        btnCrearUsuario.setOpaque(true);
        btnCrearUsuario.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnCrearUsuario.setBounds(585, 440, 140, 38);
        panelTarjeta.add(btnCrearUsuario);

        btnCancelar.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                limpiarFormulario();
                if (marcoPadre != null) {
                    marcoPadre.volverPantallaAnterior();
                }
            }
        });

        btnCrearUsuario.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                registrarOActualizarUsuario();
            }
        });
    }

    private JLabel crearEtiqueta(String texto, int x, int y) {
        JLabel lbl = new JLabel(texto);
        lbl.setForeground(new Color(66, 66, 66));
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 11));
        lbl.setBounds(x, y, 300, 16);
        return lbl;
    }

    private JTextField crearCampoTexto(int x, int y, int ancho) {
        JTextField txt = new JTextField();
        txt.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        txt.setBounds(x, y, ancho, 34);
        txt.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(210, 215, 220), 1, true),
                BorderFactory.createEmptyBorder(4, 10, 4, 10)));
        return txt;
    }

    public void prepararModoCreacion() {
        this.filaUsuarioEditando = -1;
        lblTitulo.setText("Gestión de Accesos");
        btnCrearUsuario.setText("Crear Usuario");
        limpiarFormulario();
    }

    public void cargarDatosParaEditar(int filaTabla, Usuario u) {
        this.filaUsuarioEditando = filaTabla;
        lblTitulo.setText("Editando Usuario: " + u.getNombresApellidos());
        btnCrearUsuario.setText("Guardar Cambios");

        txtNombresApellidos.setText(u.getNombresApellidos());
        txtCedula.setText(u.getCedula());
        txtNombreUsuario.setText(u.getUsuarioRed());
        txtCorreo.setText(u.getCorreoInstitucional() != null ? u.getCorreoInstitucional() : "");
        cmbSede.setSelectedItem(u.getSede() != null ? u.getSede() : "Clínica Girón");
        txtCargo.setText(u.getCargo() != null ? u.getCargo() : "");
        txtJefeInmediato.setText(u.getJefeInmediato() != null ? u.getJefeInmediato() : "");
        cmbRol.setSelectedItem(u.getRolSistema());
        txtContrasenaTemporal.setText("ClaveActual123*");

        // Seleccionar coincidencia de área
        if (u.getArea() != null) {
            for (int i = 0; i < cmbArea.getItemCount(); i++) {
                if (cmbArea.getItemAt(i).toLowerCase().contains(u.getArea().toLowerCase())) {
                    cmbArea.setSelectedIndex(i);
                    break;
                }
            }
        }
    }

    private void registrarOActualizarUsuario() {
        String nombres = txtNombresApellidos.getText().trim();
        String cedula = txtCedula.getText().trim();
        String usuarioRed = txtNombreUsuario.getText().trim();
        String correo = txtCorreo.getText().trim();
        String sede = cmbSede.getSelectedItem().toString();
        String area = cmbArea.getSelectedItem().toString();
        String cargo = txtCargo.getText().trim();
        String jefe = txtJefeInmediato.getText().trim();
        String rol = cmbRol.getSelectedItem().toString();
        String claveTemp = txtContrasenaTemporal.getText().trim();

        // 1. Validación de obligatorios (RF-13)
        if (nombres.isEmpty() || cedula.isEmpty() || usuarioRed.isEmpty()
                || correo.isEmpty() || cargo.isEmpty() || claveTemp.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Diligencie todos los campos obligatorios marcados con asterisco (*).",
                    "Campos Incompletos", JOptionPane.WARNING_MESSAGE);
            return;
        }

        // 2. Cédula numérica (permite puntos al escribir, valida dígitos)
        String cedulaLimpia = cedula.replace(".", "").replace(" ", "");
        if (!cedulaLimpia.matches("\\d{6,12}")) {
            JOptionPane.showMessageDialog(this,
                    "La cédula debe contener únicamente números (entre 6 y 12 dígitos).",
                    "Cédula Inválida", JOptionPane.WARNING_MESSAGE);
            return;
        }

        // 3. Formato básico de correo institucional
        if (!correo.contains("@") || !correo.contains(".")) {
            JOptionPane.showMessageDialog(this,
                    "Ingrese un correo institucional válido (ej. usuario@clinicagiron.gov.co).",
                    "Correo Inválido", JOptionPane.WARNING_MESSAGE);
            return;
        }

        // 4. Longitud mínima de contraseña (RF-05)
        if (claveTemp.length() < 8) {
            JOptionPane.showMessageDialog(this,
                    "La contraseña temporal debe tener al menos 8 caracteres.",
                    "Contraseña Débil", JOptionPane.WARNING_MESSAGE);
            return;
        }

        // Empaquetamos todo en nuestro molde del paquete com.netcom.modelo
        Usuario nuevoUsuario = new Usuario(
                cedula, nombres, usuarioRed, correo, sede, area, cargo, jefe, rol, "Activo");
        nuevoUsuario.setClaveHash(claveTemp);

        int filaAfectada = this.filaUsuarioEditando;
        limpiarFormulario();

        if (marcoPadre != null) {
            marcoPadre.procesarGuardadoUsuario(filaAfectada, nuevoUsuario);
        }
    }

    private void limpiarFormulario() {
        txtNombresApellidos.setText("");
        txtCedula.setText("");
        txtNombreUsuario.setText("");
        txtCorreo.setText("");
        cmbSede.setSelectedIndex(0);
        cmbArea.setSelectedIndex(0);
        txtCargo.setText("");
        txtJefeInmediato.setText("");
        cmbRol.setSelectedIndex(0);
        txtContrasenaTemporal.setText("");
    }

    public BarraSuperior getBarraSuperior() {
        return barraSuperior;
    }
}