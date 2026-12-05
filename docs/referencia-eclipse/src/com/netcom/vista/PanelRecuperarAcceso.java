package com.netcom.vista;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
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

import com.netcom.utilidades.CatalogoClinica;

public class PanelRecuperarAcceso extends JPanel {

    private static final long serialVersionUID = 1L;
    private JTextField txtUsuarioRed;
    private JTextField txtCedula;
    private JComboBox<String> cmbAreaClinica;
    private ventanaPrincipal marcoPadre;

    public PanelRecuperarAcceso(ventanaPrincipal marcoPadre) {
        this.marcoPadre = marcoPadre;

        setBackground(Color.decode("#F4F9FB"));
        setSize(1100, 680);
        setLayout(null);

        JPanel panelTarjeta = new JPanel();
        panelTarjeta.setBackground(Color.WHITE);
        panelTarjeta.setBounds(330, 80, 440, 505);
        panelTarjeta.setBorder(new LineBorder(new Color(224, 224, 224), 1, true));
        panelTarjeta.setLayout(null);
        add(panelTarjeta);

        JPanel franjaSuperior = new JPanel();
        franjaSuperior.setBackground(Color.decode("#DCDCDC"));
        franjaSuperior.setBounds(0, 0, 440, 8);
        panelTarjeta.add(franjaSuperior);

        JLabel lblIconoLlave = new JLabel("★", SwingConstants.CENTER);
        lblIconoLlave.setOpaque(true);
        lblIconoLlave.setBackground(Color.decode("#BAC8FF"));
        lblIconoLlave.setForeground(Color.decode("#1E2A78"));
        lblIconoLlave.setFont(new Font("Segoe UI", Font.BOLD, 24));
        lblIconoLlave.setBounds(190, 26, 60, 60);
        lblIconoLlave.setBorder(new LineBorder(Color.decode("#A5B8FF"), 1, true));
        panelTarjeta.add(lblIconoLlave);

        JLabel lblTitulo = new JLabel("Recuperar Acceso", SwingConstants.CENTER);
        lblTitulo.setForeground(new Color(33, 33, 33));
        lblTitulo.setFont(new Font("Segoe UI", Font.BOLD, 20));
        lblTitulo.setBounds(30, 96, 380, 28);
        panelTarjeta.add(lblTitulo);

        JLabel lblSubtitulo = new JLabel(
                "<html><center>Valide su identidad institucional (RF-09). Se enviará una<br>solicitud al equipo de TI para generar un código temporal.</center></html>",
                SwingConstants.CENTER);
        lblSubtitulo.setForeground(new Color(120, 130, 140));
        lblSubtitulo.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblSubtitulo.setBounds(35, 128, 370, 36);
        panelTarjeta.add(lblSubtitulo);

        // Campo 1: Usuario de Red
        JLabel lblUsuario = new JLabel("Usuario de Red Institucional *");
        lblUsuario.setForeground(new Color(66, 66, 66));
        lblUsuario.setFont(new Font("Segoe UI", Font.BOLD, 11));
        lblUsuario.setBounds(45, 176, 350, 16);
        panelTarjeta.add(lblUsuario);

        txtUsuarioRed = new JTextField();
        txtUsuarioRed.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        txtUsuarioRed.setBounds(45, 194, 350, 36);
        txtUsuarioRed.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(210, 215, 220), 1, true),
                BorderFactory.createEmptyBorder(4, 10, 4, 10)));
        panelTarjeta.add(txtUsuarioRed);

        // Campo 2: Cédula
        JLabel lblCedula = new JLabel("Número de Cédula *");
        lblCedula.setForeground(new Color(66, 66, 66));
        lblCedula.setFont(new Font("Segoe UI", Font.BOLD, 11));
        lblCedula.setBounds(45, 242, 350, 16);
        panelTarjeta.add(lblCedula);

        txtCedula = new JTextField();
        txtCedula.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        txtCedula.setBounds(45, 260, 350, 36);
        txtCedula.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(210, 215, 220), 1, true),
                BorderFactory.createEmptyBorder(4, 10, 4, 10)));
        panelTarjeta.add(txtCedula);

        // Campo 3: Área Clínica
        JLabel lblArea = new JLabel("Área Clínica / Servicio *");
        lblArea.setForeground(new Color(66, 66, 66));
        lblArea.setFont(new Font("Segoe UI", Font.BOLD, 11));
        lblArea.setBounds(45, 308, 350, 16);
        panelTarjeta.add(lblArea);

        cmbAreaClinica = new JComboBox<String>();
        cmbAreaClinica.setModel(new DefaultComboBoxModel<String>(CatalogoClinica.obtenerAreasClinicas(false)));
        cmbAreaClinica.setBackground(Color.WHITE);
        cmbAreaClinica.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        cmbAreaClinica.setBounds(45, 326, 350, 36);
        panelTarjeta.add(cmbAreaClinica);

        // Botón Enviar Solicitud
        JButton btnEnviarSolicitud = new JButton("Enviar Solicitud a TI");
        btnEnviarSolicitud.setBackground(Color.decode("#0095D9"));
        btnEnviarSolicitud.setForeground(Color.WHITE);
        btnEnviarSolicitud.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnEnviarSolicitud.setFocusPainted(false);
        btnEnviarSolicitud.setBorderPainted(false);
        btnEnviarSolicitud.setOpaque(true);
        btnEnviarSolicitud.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnEnviarSolicitud.setBounds(45, 384, 350, 40);
        panelTarjeta.add(btnEnviarSolicitud);

        JLabel lblVolverLogin = new JLabel("←  Volver al Inicio de Sesión", SwingConstants.CENTER);
        lblVolverLogin.setForeground(new Color(110, 120, 130));
        lblVolverLogin.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblVolverLogin.setCursor(new Cursor(Cursor.HAND_CURSOR));
        lblVolverLogin.setBounds(100, 442, 240, 25);
        panelTarjeta.add(lblVolverLogin);

        btnEnviarSolicitud.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                enviarSolicitudRecuperacion();
            }
        });

        lblVolverLogin.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                limpiarCampos();
                if (marcoPadre != null) {
                    marcoPadre.mostrarPantalla("PANTALLA_LOGIN");
                }
            }
        });
    }

    private void enviarSolicitudRecuperacion() {
        String usuario = txtUsuarioRed.getText().trim();
        String cedula = txtCedula.getText().trim();
        String area = cmbAreaClinica.getSelectedItem().toString();

        if (usuario.isEmpty() || cedula.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Diligencie su usuario de red institucional y su número de cédula (RF-09).",
                    "Campos Obligatorios", JOptionPane.WARNING_MESSAGE);
            return;
        }

        limpiarCampos();

        if (marcoPadre != null) {
            // Registra la solicitud en la bandeja de TI (si no hay ya una pendiente) y muestra el aviso estándar (Pantalla 5)
            marcoPadre.registrarSolicitudRecuperacion(usuario, cedula, area);
        }
    }

    private void limpiarCampos() {
        txtUsuarioRed.setText("");
        txtCedula.setText("");
        cmbAreaClinica.setSelectedIndex(0);
    }
}