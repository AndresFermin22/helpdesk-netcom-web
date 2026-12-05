package com.netcom.vista;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Desktop;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;
import javax.swing.border.LineBorder;
import javax.swing.border.MatteBorder;

import com.netcom.modelo.Comentario;
import com.netcom.modelo.Ticket;

public class PanelDetallesTicket extends JPanel {

    private static final long serialVersionUID = 1L;

    private BarraSuperior barraSuperior;
    private ventanaPrincipal marcoPadre;

    // Encabezado del ticket
    private JLabel lblIdTicket;
    private JLabel lblBadgeEstado;
    private JLabel lblBadgePrioridad;
    private JLabel lblAsuntoTicket;
    private JLabel lblFechaReporte;
    private JButton btnMarcarResuelto;
    private JButton btnReabrirTicket;
    private JButton btnVerEvidencia;

    // Columna izquierda (Descripción + Actualizaciones)
    private JTextArea txtDescripcionLectura;
    private JTextArea txtHistorialComentarios;
    private JTextArea txtNuevoComentario;
    private JCheckBox chkNotaInterna;

    // Columna derecha (Ficha + Controles exclusivos TI)
    private JLabel lblInicialSolicitante;
    private JLabel lblNombreSolicitante;
    private JLabel lblAreaSolicitante;
    private JLabel lblCategoriaTicket;
    private JLabel lblAsignadoA;
    private JLabel lblEquipoSoloLectura;

    private JPanel panelGestionTI;
    private JComboBox<String> cmbEquipoVinculado;
    private JComboBox<String> cmbPrioridadTI;
    private JComboBox<String> cmbEstadoTI;

    // Estado en memoria del ticket abierto y comentarios por ticket
    private String idTicketActual = "TK-101";
    private String rutaEvidenciaActual = "";
    private String prioridadActual = "ALTA";
    private String estadoActual = "ABIERTO";
    private boolean esPersonalTIActual = false;

    private Map<String, List<Comentario>> historialPorTicket = new HashMap<>();

    public PanelDetallesTicket(ventanaPrincipal marcoPadre) {
        this.marcoPadre = marcoPadre;

        setBackground(Color.decode("#F4F9FB"));
        setSize(1100, 680);
        setLayout(null);

        // =========================================================================
        // 1. BARRA SUPERIOR ("Detalles Tickets")
        // =========================================================================
        barraSuperior = new BarraSuperior(marcoPadre);
        barraSuperior.cambiarTitulo("Detalles Tickets", "Admin. TI");
        add(barraSuperior);

        JLabel lblVolverBandeja = new JLabel("← Volver a la Bandeja");
        lblVolverBandeja.setForeground(new Color(100, 116, 139));
        lblVolverBandeja.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblVolverBandeja.setCursor(new Cursor(Cursor.HAND_CURSOR));
        lblVolverBandeja.setBounds(80, 70, 170, 22);
        add(lblVolverBandeja);

        lblVolverBandeja.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (marcoPadre != null) {
                    marcoPadre.volverPantallaAnterior();
                }
            }
        });

        // =========================================================================
        // 2. CONTENEDOR PRINCIPAL DEL EXPEDIENTE (940x530)
        // =========================================================================
        JPanel panelContenedor = new JPanel();
        panelContenedor.setBackground(Color.WHITE);
        panelContenedor.setBounds(80, 96, 940, 530);
        panelContenedor.setBorder(new LineBorder(new Color(225, 230, 235), 1, true));
        panelContenedor.setLayout(null);
        add(panelContenedor);

        // --- A. ENCABEZADO DEL TICKET ---
        JPanel panelEncabezadoTicket = new JPanel();
        panelEncabezadoTicket.setBackground(Color.decode("#FCFDFE"));
        panelEncabezadoTicket.setBounds(1, 1, 938, 94);
        panelEncabezadoTicket.setBorder(new MatteBorder(0, 0, 1, 0, new Color(235, 240, 245)));
        panelEncabezadoTicket.setLayout(null);
        panelContenedor.add(panelEncabezadoTicket);

        lblIdTicket = new JLabel("TK-101");
        lblIdTicket.setForeground(new Color(25, 25, 25));
        lblIdTicket.setFont(new Font("Segoe UI", Font.BOLD, 22));
        lblIdTicket.setBounds(22, 12, 100, 26);
        panelEncabezadoTicket.add(lblIdTicket);

        lblBadgeEstado = new JLabel("ABIERTO", SwingConstants.CENTER);
        lblBadgeEstado.setOpaque(true);
        lblBadgeEstado.setBackground(Color.decode("#DBEAFE"));
        lblBadgeEstado.setForeground(Color.decode("#2563EB"));
        lblBadgeEstado.setFont(new Font("Segoe UI", Font.BOLD, 10));
        lblBadgeEstado.setBounds(126, 15, 130, 22);
        panelEncabezadoTicket.add(lblBadgeEstado);

        lblBadgePrioridad = new JLabel("PRIORIDAD ALTA", SwingConstants.CENTER);
        lblBadgePrioridad.setOpaque(true);
        lblBadgePrioridad.setBackground(Color.decode("#FEE2E2"));
        lblBadgePrioridad.setForeground(Color.decode("#DC2626"));
        lblBadgePrioridad.setFont(new Font("Segoe UI", Font.BOLD, 10));
        lblBadgePrioridad.setBounds(266, 15, 120, 22);
        panelEncabezadoTicket.add(lblBadgePrioridad);

        lblAsuntoTicket = new JLabel("No enciende el computador del consultorio 3");
        lblAsuntoTicket.setForeground(new Color(45, 55, 72));
        lblAsuntoTicket.setFont(new Font("Segoe UI", Font.BOLD, 14));
        lblAsuntoTicket.setBounds(22, 44, 680, 20);
        panelEncabezadoTicket.add(lblAsuntoTicket);

        lblFechaReporte = new JLabel("Reportado el 25/09/2026 a las 08:30 AM");
        lblFechaReporte.setForeground(new Color(130, 140, 150));
        lblFechaReporte.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblFechaReporte.setBounds(22, 68, 420, 16);
        panelEncabezadoTicket.add(lblFechaReporte);

        // Botón Resolver (Solo TI - RF-36)
        btnMarcarResuelto = new JButton("✔  Marcar como Resuelto");
        btnMarcarResuelto.setBackground(Color.decode("#8BC53F"));
        btnMarcarResuelto.setForeground(Color.WHITE);
        btnMarcarResuelto.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnMarcarResuelto.setFocusPainted(false);
        btnMarcarResuelto.setBorderPainted(false);
        btnMarcarResuelto.setOpaque(true);
        btnMarcarResuelto.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnMarcarResuelto.setBounds(730, 12, 186, 34);
        panelEncabezadoTicket.add(btnMarcarResuelto);

        // Botón Reabrir Ticket (Solo Médico cuando está RESUELTO - RF-27)
        btnReabrirTicket = new JButton("↺  Reabrir Ticket");
        btnReabrirTicket.setBackground(Color.decode("#D97706"));
        btnReabrirTicket.setForeground(Color.WHITE);
        btnReabrirTicket.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnReabrirTicket.setFocusPainted(false);
        btnReabrirTicket.setBorderPainted(false);
        btnReabrirTicket.setOpaque(true);
        btnReabrirTicket.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnReabrirTicket.setBounds(730, 12, 186, 34);
        btnReabrirTicket.setVisible(false);
        panelEncabezadoTicket.add(btnReabrirTicket);

        // Botón Ver Evidencia Adjunta (RF-21)
        btnVerEvidencia = new JButton("Ver Evidencia Adjunta");
        btnVerEvidencia.setBackground(Color.decode("#EBF3FA"));
        btnVerEvidencia.setForeground(Color.decode("#2B3990"));
        btnVerEvidencia.setFont(new Font("Segoe UI", Font.BOLD, 11));
        btnVerEvidencia.setBorder(new LineBorder(Color.decode("#0095D9"), 1, true));
        btnVerEvidencia.setFocusPainted(false);
        btnVerEvidencia.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnVerEvidencia.setBounds(730, 54, 186, 28);
        panelEncabezadoTicket.add(btnVerEvidencia);

        // --- B. COLUMNA IZQUIERDA: DESCRIPCIÓN + HISTORIAL + COMENTARIO ---
        JLabel lblTitDescripcion = new JLabel("DESCRIPCIÓN DETALLADA");
        lblTitDescripcion.setForeground(Color.decode("#2B3990"));
        lblTitDescripcion.setFont(new Font("Segoe UI", Font.BOLD, 11));
        lblTitDescripcion.setBounds(22, 106, 250, 16);
        panelContenedor.add(lblTitDescripcion);

        txtDescripcionLectura = new JTextArea();
        txtDescripcionLectura.setEditable(false);
        txtDescripcionLectura.setLineWrap(true);
        txtDescripcionLectura.setWrapStyleWord(true);
        txtDescripcionLectura.setBackground(Color.decode("#F8FAFC"));
        txtDescripcionLectura.setForeground(new Color(60, 70, 80));
        txtDescripcionLectura.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        txtDescripcionLectura.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));

        JScrollPane scrollDescripcion = new JScrollPane(txtDescripcionLectura);
        scrollDescripcion.setBounds(22, 124, 590, 86);
        scrollDescripcion.setBorder(new LineBorder(new Color(226, 232, 240), 1, true));
        panelContenedor.add(scrollDescripcion);

        JLabel lblTitActualizaciones = new JLabel("HISTORIAL DE ACTUALIZACIONES Y NOTAS");
        lblTitActualizaciones.setForeground(Color.decode("#2B3990"));
        lblTitActualizaciones.setFont(new Font("Segoe UI", Font.BOLD, 11));
        lblTitActualizaciones.setBounds(22, 220, 320, 16);
        panelContenedor.add(lblTitActualizaciones);

        txtHistorialComentarios = new JTextArea();
        txtHistorialComentarios.setEditable(false);
        txtHistorialComentarios.setLineWrap(true);
        txtHistorialComentarios.setWrapStyleWord(true);
        txtHistorialComentarios.setBackground(Color.decode("#F8FAFC"));
        txtHistorialComentarios.setForeground(new Color(45, 55, 72));
        txtHistorialComentarios.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        txtHistorialComentarios.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));

        JScrollPane scrollHistorial = new JScrollPane(txtHistorialComentarios);
        scrollHistorial.setBounds(22, 238, 590, 125);
        scrollHistorial.setBorder(new LineBorder(new Color(226, 232, 240), 1, true));
        panelContenedor.add(scrollHistorial);

        txtNuevoComentario = new JTextArea();
        txtNuevoComentario.setLineWrap(true);
        txtNuevoComentario.setWrapStyleWord(true);
        txtNuevoComentario.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        txtNuevoComentario.setToolTipText("Escriba una actualización o respuesta técnica...");
        txtNuevoComentario.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));

        JScrollPane scrollNuevoComentario = new JScrollPane(txtNuevoComentario);
        scrollNuevoComentario.setBounds(22, 372, 590, 84);
        scrollNuevoComentario.setBorder(new LineBorder(new Color(210, 215, 220), 1, true));
        panelContenedor.add(scrollNuevoComentario);

        // Casilla de Nota Interna (Visible solo para TI - RF-35)
        chkNotaInterna = new JCheckBox("Marcar como Nota Interna (Solo visible para TI)");
        chkNotaInterna.setBackground(Color.WHITE);
        chkNotaInterna.setForeground(Color.decode("#B45309"));
        chkNotaInterna.setFont(new Font("Segoe UI", Font.BOLD, 11));
        chkNotaInterna.setFocusPainted(false);
        chkNotaInterna.setCursor(new Cursor(Cursor.HAND_CURSOR));
        chkNotaInterna.setBounds(20, 470, 310, 24);
        panelContenedor.add(chkNotaInterna);

        JButton btnAnadirComentario = new JButton("►  Añadir Comentario");
        btnAnadirComentario.setBackground(Color.decode("#004A8F"));
        btnAnadirComentario.setForeground(Color.WHITE);
        btnAnadirComentario.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnAnadirComentario.setFocusPainted(false);
        btnAnadirComentario.setBorderPainted(false);
        btnAnadirComentario.setOpaque(true);
        btnAnadirComentario.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnAnadirComentario.setBounds(442, 466, 170, 36);
        panelContenedor.add(btnAnadirComentario);

        // --- C. TARJETA LATERAL DERECHA: DATOS + PANEL GESTIÓN TI ---
        JPanel panelLateral = new JPanel();
        panelLateral.setBackground(Color.decode("#F8FAFC"));
        panelLateral.setBounds(632, 110, 286, 400);
        panelLateral.setBorder(new LineBorder(new Color(226, 232, 240), 1, true));
        panelLateral.setLayout(null);
        panelContenedor.add(panelLateral);

        JLabel lblTitSolicitante = new JLabel("SOLICITANTE");
        lblTitSolicitante.setForeground(new Color(148, 163, 184));
        lblTitSolicitante.setFont(new Font("Segoe UI", Font.BOLD, 10));
        lblTitSolicitante.setBounds(16, 12, 150, 14);
        panelLateral.add(lblTitSolicitante);

        lblInicialSolicitante = new JLabel("F", SwingConstants.CENTER);
        lblInicialSolicitante.setOpaque(true);
        lblInicialSolicitante.setBackground(Color.decode("#DBEAFE"));
        lblInicialSolicitante.setForeground(Color.decode("#2563EB"));
        lblInicialSolicitante.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblInicialSolicitante.setBounds(16, 30, 26, 26);
        panelLateral.add(lblInicialSolicitante);

        lblNombreSolicitante = new JLabel("Fermin López");
        lblNombreSolicitante.setForeground(new Color(30, 41, 59));
        lblNombreSolicitante.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblNombreSolicitante.setBounds(50, 32, 220, 20);
        panelLateral.add(lblNombreSolicitante);

        JLabel lblTitArea = new JLabel("ÁREA / SERVICIO");
        lblTitArea.setForeground(new Color(148, 163, 184));
        lblTitArea.setFont(new Font("Segoe UI", Font.BOLD, 10));
        lblTitArea.setBounds(16, 66, 150, 14);
        panelLateral.add(lblTitArea);

        lblAreaSolicitante = new JLabel("Urgencias");
        lblAreaSolicitante.setForeground(new Color(30, 41, 59));
        lblAreaSolicitante.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblAreaSolicitante.setBounds(16, 82, 254, 18);
        panelLateral.add(lblAreaSolicitante);

        JLabel lblTitCategoria = new JLabel("CATEGORÍA");
        lblTitCategoria.setForeground(new Color(148, 163, 184));
        lblTitCategoria.setFont(new Font("Segoe UI", Font.BOLD, 10));
        lblTitCategoria.setBounds(16, 108, 150, 14);
        panelLateral.add(lblTitCategoria);

        lblCategoriaTicket = new JLabel("Hardware (PC)");
        lblCategoriaTicket.setForeground(new Color(30, 41, 59));
        lblCategoriaTicket.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblCategoriaTicket.setBounds(16, 124, 254, 18);
        panelLateral.add(lblCategoriaTicket);

        JLabel lblTitAsignado = new JLabel("ASIGNADO A");
        lblTitAsignado.setForeground(new Color(148, 163, 184));
        lblTitAsignado.setFont(new Font("Segoe UI", Font.BOLD, 10));
        lblTitAsignado.setBounds(16, 150, 150, 14);
        panelLateral.add(lblTitAsignado);

        lblAsignadoA = new JLabel("Sin asignar");
        lblAsignadoA.setForeground(new Color(100, 116, 139));
        lblAsignadoA.setFont(new Font("Segoe UI", Font.ITALIC, 12));
        lblAsignadoA.setBounds(16, 166, 254, 18);
        panelLateral.add(lblAsignadoA);

        JLabel lblTitEquipo = new JLabel("EQUIPO VINCULADO (RF-33)");
        lblTitEquipo.setForeground(new Color(148, 163, 184));
        lblTitEquipo.setFont(new Font("Segoe UI", Font.BOLD, 10));
        lblTitEquipo.setBounds(16, 192, 200, 14);
        panelLateral.add(lblTitEquipo);

        // Para el médico se muestra en texto simple
        lblEquipoSoloLectura = new JLabel("Sin equipo vinculado");
        lblEquipoSoloLectura.setForeground(new Color(30, 41, 59));
        lblEquipoSoloLectura.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblEquipoSoloLectura.setBounds(16, 210, 254, 20);
        panelLateral.add(lblEquipoSoloLectura);

        // Panel exclusivo de Soporte TI (Equipo, Prioridad y Estado)
        panelGestionTI = new JPanel();
        panelGestionTI.setBackground(Color.decode("#F8FAFC"));
        panelGestionTI.setBounds(10, 208, 266, 184);
        panelGestionTI.setLayout(null);
        panelLateral.add(panelGestionTI);

        cmbEquipoVinculado = new JComboBox<String>();
        cmbEquipoVinculado.setBackground(Color.WHITE);
        cmbEquipoVinculado.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        cmbEquipoVinculado.setBounds(6, 2, 254, 28);
        panelGestionTI.add(cmbEquipoVinculado);

        JLabel lblPrioTI = new JLabel("AJUSTAR PRIORIDAD APROBADA (RF-32)");
        lblPrioTI.setForeground(Color.decode("#2B3990"));
        lblPrioTI.setFont(new Font("Segoe UI", Font.BOLD, 9));
        lblPrioTI.setBounds(6, 38, 240, 14);
        panelGestionTI.add(lblPrioTI);

        cmbPrioridadTI = new JComboBox<String>();
        cmbPrioridadTI.setModel(new DefaultComboBoxModel<String>(new String[] { "BAJA", "MEDIA", "ALTA", "CRÍTICA" }));
        cmbPrioridadTI.setBackground(Color.WHITE);
        cmbPrioridadTI.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        cmbPrioridadTI.setBounds(6, 54, 254, 28);
        panelGestionTI.add(cmbPrioridadTI);

        JLabel lblEstTI = new JLabel("CAMBIAR ESTADO OPERATIVO (RF-34)");
        lblEstTI.setForeground(Color.decode("#2B3990"));
        lblEstTI.setFont(new Font("Segoe UI", Font.BOLD, 9));
        lblEstTI.setBounds(6, 90, 240, 14);
        panelGestionTI.add(lblEstTI);

        cmbEstadoTI = new JComboBox<String>();
        cmbEstadoTI.setModel(new DefaultComboBoxModel<String>(new String[] {
            "ABIERTO", "EN PROCESO", "PENDIENTE DE INFORMACIÓN"
        }));
        cmbEstadoTI.setBackground(Color.WHITE);
        cmbEstadoTI.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        cmbEstadoTI.setBounds(6, 106, 254, 28);
        panelGestionTI.add(cmbEstadoTI);

        JButton btnGuardarGestionTI = new JButton("Aplicar Cambios TI");
        btnGuardarGestionTI.setBackground(Color.decode("#2B3990"));
        btnGuardarGestionTI.setForeground(Color.WHITE);
        btnGuardarGestionTI.setFont(new Font("Segoe UI", Font.BOLD, 11));
        btnGuardarGestionTI.setFocusPainted(false);
        btnGuardarGestionTI.setBorderPainted(false);
        btnGuardarGestionTI.setOpaque(true);
        btnGuardarGestionTI.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnGuardarGestionTI.setBounds(6, 144, 254, 32);
        panelGestionTI.add(btnGuardarGestionTI);

        // =========================================================================
        // 3. EVENTOS
        // =========================================================================
        btnAnadirComentario.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                agregarComentarioAlHistorial();
            }
        });

        btnMarcarResuelto.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                confirmarYResolverTicket();
            }
        });

        btnReabrirTicket.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                reabrirTicketPorUsuario();
            }
        });

        btnVerEvidencia.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                abrirEvidenciaAdjunta();
            }
        });

        btnGuardarGestionTI.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                aplicarCambiosTecnicosTI();
            }
        });
    }

    private void abrirEvidenciaAdjunta() {
        if (rutaEvidenciaActual == null || rutaEvidenciaActual.trim().isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Este ticket no cuenta con archivos de evidencia adjuntos.",
                    "Sin Evidencia", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        File archivo = new File(rutaEvidenciaActual);
        if (!archivo.exists()) {
            JOptionPane.showMessageDialog(this,
                    "El archivo adjunto ya no se encuentra en la ruta local:\n" + rutaEvidenciaActual,
                    "Archivo No Encontrado", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().open(archivo);
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this,
                    "No se pudo abrir el visor del sistema para este archivo.",
                    "Error al Abrir Evidencia", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void aplicarCambiosTecnicosTI() {
        String nuevoEquipo = cmbEquipoVinculado.getSelectedItem().toString();
        String nuevaPrioridad = cmbPrioridadTI.getSelectedItem().toString();
        String nuevoEstado = cmbEstadoTI.getSelectedItem().toString();

        // RF-32: Si cambia la prioridad, exige justificación escrita
        if (!nuevaPrioridad.equalsIgnoreCase(prioridadActual)) {
            String motivo = JOptionPane.showInputDialog(this,
                    "Está cambiando la prioridad de " + prioridadActual + " a " + nuevaPrioridad
                            + ".\nIndique el motivo del ajuste (RF-32):",
                    "Justificación Obligatoria", JOptionPane.PLAIN_MESSAGE);

            if (motivo == null || motivo.trim().isEmpty()) {
                cmbPrioridadTI.setSelectedItem(prioridadActual);
                JOptionPane.showMessageDialog(this,
                        "Debe escribir un motivo para modificar la prioridad aprobada.",
                        "Cambio Cancelado", JOptionPane.WARNING_MESSAGE);
                return;
            }
            registrarComentarioDirecto("Ajuste de prioridad (" + prioridadActual + " -> " + nuevaPrioridad
                    + "). Motivo: " + motivo.trim(), true);
        }

        this.prioridadActual = nuevaPrioridad;
        this.estadoActual = nuevoEstado;
        actualizarEtiquetaPrioridad(nuevaPrioridad);
        actualizarEtiquetaEstado(nuevoEstado);

        if (marcoPadre != null) {
            marcoPadre.sincronizarGestionTITicket(idTicketActual, nuevaPrioridad, nuevoEstado, nuevoEquipo);
        }

        JOptionPane.showMessageDialog(this,
                "Cambios técnicos guardados para " + idTicketActual + " (Equipo: " + nuevoEquipo + ").",
                "Expediente Actualizado", JOptionPane.INFORMATION_MESSAGE);
    }

    private void reabrirTicketPorUsuario() {
        // RF-27: Exige motivo obligatorio para reabrir un ticket resuelto
        String motivo = JOptionPane.showInputDialog(this,
                "Indique el motivo por el cual persiste la falla para reabrir el ticket " + idTicketActual + " (RF-27):",
                "Reapertura de Ticket", JOptionPane.PLAIN_MESSAGE);

        if (motivo == null) {
            return;
        }
        if (motivo.trim().isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Debe escribir obligatoriamente el motivo de la reapertura.",
                    "Motivo Obligatorio", JOptionPane.WARNING_MESSAGE);
            return;
        }

        registrarComentarioDirecto("REAPERTURA SOLICITADA: " + motivo.trim(), false);
        this.estadoActual = "REABIERTO";
        actualizarEtiquetaEstado("REABIERTO");
        btnReabrirTicket.setVisible(false);

        if (marcoPadre != null) {
            marcoPadre.sincronizarGestionTITicket(idTicketActual, prioridadActual, "REABIERTO", null);
        }

        JOptionPane.showMessageDialog(this,
                "El ticket " + idTicketActual + " ha cambiado a estado REABIERTO y se notificó a Soporte TI.",
                "Ticket Reabierto", JOptionPane.INFORMATION_MESSAGE);
    }

    private void agregarComentarioAlHistorial() {
        String comentario = txtNuevoComentario.getText().trim();
        if (comentario.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Por favor escriba un comentario o actualización antes de enviarlo.",
                    "Comentario Vacío", JOptionPane.WARNING_MESSAGE);
            return;
        }
        boolean esInterna = esPersonalTIActual && chkNotaInterna.isSelected();
        registrarComentarioDirecto(comentario, esInterna);
        txtNuevoComentario.setText("");
        chkNotaInterna.setSelected(false);
    }

    private void registrarComentarioDirecto(String mensaje, boolean esInterna) {
        String horaActual = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy hh:mm a"));
        String autor = (marcoPadre != null) ? marcoPadre.getNombreSesionActiva() : "Usuario";

        Comentario nuevo = new Comentario(idTicketActual, autor, horaActual, mensaje, esInterna);
        historialPorTicket.computeIfAbsent(idTicketActual, k -> new ArrayList<>()).add(nuevo);
        renderizarHistorialComentarios();
    }

    private void renderizarHistorialComentarios() {
        List<Comentario> lista = historialPorTicket.get(idTicketActual);
        if (lista == null || lista.isEmpty()) {
            txtHistorialComentarios.setText("Sin comentarios previos. Escriba una actualización abajo.");
            return;
        }

        StringBuilder sb = new StringBuilder();
        for (Comentario c : lista) {
            // RF-25 y RF-35: El médico NUNCA visualiza las notas marcadas como internas
            if (c.isEsInterno() && !esPersonalTIActual) {
                continue;
            }
            String prefijo = c.isEsInterno() ? "[NOTA INTERNA TI] " : "[PÚBLICA] ";
            sb.append(prefijo).append("[").append(c.getFechaHora()).append("] ")
              .append(c.getAutor()).append(": ").append(c.getMensaje()).append("\n");
        }

        if (sb.length() == 0) {
            txtHistorialComentarios.setText("Sin comentarios públicos registrados aún.");
        } else {
            txtHistorialComentarios.setText(sb.toString().trim());
        }
    }

    private void confirmarYResolverTicket() {
        String textoEnCaja = txtNuevoComentario.getText().trim();

        int respuesta = JOptionPane.showConfirmDialog(this,
                "¿Está seguro de que desea confirmar y marcar el ticket " + idTicketActual + " como RESUELTO?",
                "Confirmar Resolución de Ticket", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);

        if (respuesta == JOptionPane.YES_OPTION) {
            if (!textoEnCaja.isEmpty()) {
                registrarComentarioDirecto("SOLUCIÓN: " + textoEnCaja, false);
                txtNuevoComentario.setText("");
            } else {
                String solucion = JOptionPane.showInputDialog(this,
                        "Ingrese el diagnóstico y la solución técnica aplicada para cerrar " + idTicketActual + " (RF-36):",
                        "Documentar Solución", JOptionPane.PLAIN_MESSAGE);
                if (solucion == null || solucion.trim().isEmpty()) {
                    JOptionPane.showMessageDialog(this,
                            "Debe registrar la solución aplicada para marcar el ticket como Resuelto.",
                            "Solución Requerida", JOptionPane.WARNING_MESSAGE);
                    return;
                }
                registrarComentarioDirecto("SOLUCIÓN: " + solucion.trim(), false);
            }

            this.estadoActual = "RESUELTO";
            actualizarEtiquetaEstado("RESUELTO");
            btnMarcarResuelto.setEnabled(false);

            if (marcoPadre != null) {
                marcoPadre.sincronizarTicketResueltoEnTablas(idTicketActual);
            }
        }
    }

    /**
     * Carga el expediente completo y adapta los botones según el rol (Médico vs TI)
     */
    public void cargarDatosTicket(Ticket ticket, boolean esPersonalTI, String[] equiposDisponibles) {
        this.idTicketActual = ticket.getCodigoTicket();
        this.prioridadActual = ticket.getPrioridadAprobada();
        this.estadoActual = ticket.getEstado();
        this.rutaEvidenciaActual = (ticket.getRutaEvidencia() != null) ? ticket.getRutaEvidencia() : "";
        this.esPersonalTIActual = esPersonalTI;

        lblIdTicket.setText(ticket.getCodigoTicket());
        lblAsuntoTicket.setText(ticket.getAsunto() != null && !ticket.getAsunto().isEmpty()
                ? ticket.getAsunto() : "Incidente reportado en " + ticket.getArea());
        lblFechaReporte.setText("Reportado el " + ticket.getFechaCreacion());
        txtDescripcionLectura.setText(ticket.getDescripcion() != null && !ticket.getDescripcion().isEmpty()
                ? ticket.getDescripcion()
                : "Detalle del incidente registrado desde el portal institucional para el área de " + ticket.getArea() + ".");

        lblNombreSolicitante.setText(ticket.getSolicitante());
        lblInicialSolicitante.setText(ticket.getSolicitante().substring(0, 1).toUpperCase());
        lblAreaSolicitante.setText(ticket.getArea());
        lblCategoriaTicket.setText(ticket.getCategoria());
        lblAsignadoA.setText(ticket.getAsignadoA());

        // Evidencia adjunta
        boolean tieneEvidencia = !rutaEvidenciaActual.isEmpty();
        btnVerEvidencia.setText(tieneEvidencia ? "Ver Evidencia Adjunta ✔" : "Sin Evidencia Adjunta");
        btnVerEvidencia.setEnabled(tieneEvidencia);

        // Prioridad y Estado
        actualizarEtiquetaPrioridad(prioridadActual);
        actualizarEtiquetaEstado(estadoActual);

        // Controles por rol (RF-25, RF-27, RF-32, RF-33, RF-35, RF-36)
        boolean yaResuelto = estadoActual.equalsIgnoreCase("RESUELTO");
        btnMarcarResuelto.setVisible(esPersonalTI);
        btnMarcarResuelto.setEnabled(esPersonalTI && !yaResuelto);

        btnReabrirTicket.setVisible(!esPersonalTI && yaResuelto);
        chkNotaInterna.setVisible(esPersonalTI);
        chkNotaInterna.setSelected(false);

        panelGestionTI.setVisible(esPersonalTI);
        lblEquipoSoloLectura.setVisible(!esPersonalTI);

        String equipoActual = (ticket.getCodigoEquipo() != null && !ticket.getCodigoEquipo().isEmpty())
                ? ticket.getCodigoEquipo() : "Sin asignar";
        lblEquipoSoloLectura.setText(equipoActual);

        if (esPersonalTI) {
            cmbEquipoVinculado.setModel(new DefaultComboBoxModel<String>(equiposDisponibles));
            cmbEquipoVinculado.setSelectedItem(equipoActual);
            cmbPrioridadTI.setSelectedItem(prioridadActual.toUpperCase());
            if (!yaResuelto) {
                cmbEstadoTI.setSelectedItem(estadoActual.toUpperCase());
            }
        }

        txtNuevoComentario.setText("");
        renderizarHistorialComentarios();
    }

    private void actualizarEtiquetaPrioridad(String prioridad) {
        lblBadgePrioridad.setText("PRIORIDAD " + prioridad.toUpperCase());
        if (prioridad.equalsIgnoreCase("ALTA") || prioridad.equalsIgnoreCase("CRÍTICA")) {
            lblBadgePrioridad.setBackground(Color.decode("#FEE2E2"));
            lblBadgePrioridad.setForeground(Color.decode("#DC2626"));
        } else if (prioridad.equalsIgnoreCase("MEDIA")) {
            lblBadgePrioridad.setBackground(Color.decode("#FFEDD5"));
            lblBadgePrioridad.setForeground(Color.decode("#D97706"));
        } else {
            lblBadgePrioridad.setBackground(Color.decode("#DCFCE7"));
            lblBadgePrioridad.setForeground(Color.decode("#16A34A"));
        }
    }

    private void actualizarEtiquetaEstado(String estado) {
        lblBadgeEstado.setText(estado.toUpperCase());
        if (estado.equalsIgnoreCase("RESUELTO")) {
            lblBadgeEstado.setBackground(Color.decode("#DCFCE7"));
            lblBadgeEstado.setForeground(Color.decode("#16A34A"));
        } else if (estado.equalsIgnoreCase("EN PROCESO")) {
            lblBadgeEstado.setBackground(Color.decode("#F3E8FF"));
            lblBadgeEstado.setForeground(Color.decode("#7E22CE"));
        } else if (estado.equalsIgnoreCase("REABIERTO") || estado.contains("PENDIENTE")) {
            lblBadgeEstado.setBackground(Color.decode("#FEF3C7"));
            lblBadgeEstado.setForeground(Color.decode("#B45309"));
        } else {
            lblBadgeEstado.setBackground(Color.decode("#DBEAFE"));
            lblBadgeEstado.setForeground(Color.decode("#2563EB"));
        }
    }

    public BarraSuperior getBarraSuperior() {
        return barraSuperior;
    }
}