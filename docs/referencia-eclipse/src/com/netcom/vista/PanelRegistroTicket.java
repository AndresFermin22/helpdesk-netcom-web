package com.netcom.vista;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.border.LineBorder;
import javax.swing.border.MatteBorder;
import javax.swing.filechooser.FileNameExtensionFilter;

import com.netcom.utilidades.CatalogoClinica;
import com.netcom.utilidades.ValidadorArchivos;

public class PanelRegistroTicket extends JPanel {

    private static final long serialVersionUID = 1L;

    private BarraSuperior barraSuperior;
    private ventanaPrincipal marcoPadre;

    // 1. Campos de Datos del Solicitante
    private JTextField txtNombreSolicitante;
    private JComboBox<String> cmbAreaSolicitante;
    private JComboBox<String> cmbCargoSolicitante;

    // 2. Campos de Detalles del Incidente
    private JComboBox<String> cmbCategoria;
    private JComboBox<String> cmbPrioridad;
    private JTextField txtAsuntoBreve;
    private JTextArea txtDescripcionFallo;

    // 3. Evidencia adjunta (RF-21 y RNF-37)
    private File archivoEvidencia = null;
    private JLabel lblArchivoSeleccionado;
    private JButton btnQuitarArchivo;

    public PanelRegistroTicket(ventanaPrincipal marcoPadre) {
        this.marcoPadre = marcoPadre;

        setBackground(Color.decode("#F4F9FB"));
        setSize(1100, 680);
        setLayout(null);

        // =========================================================================
        // 1. BARRA SUPERIOR ("Centro de Registro Incidencias")
        // =========================================================================
        barraSuperior = new BarraSuperior(marcoPadre);
        barraSuperior.cambiarTitulo("Centro de Registro Incidencias", "Admin. TI");
        add(barraSuperior);

        // =========================================================================
        // 2. SUB-BARRA DE NAVEGACIÓN
        // =========================================================================
        JPanel panelSubMenu = new JPanel();
        panelSubMenu.setBackground(Color.WHITE);
        panelSubMenu.setBounds(0, 60, 1100, 44);
        panelSubMenu.setBorder(new MatteBorder(0, 0, 1, 0, new Color(225, 230, 235)));
        panelSubMenu.setLayout(null);
        add(panelSubMenu);

        JLabel lblTabBandeja = new JLabel("Bandeja de Tickets", SwingConstants.CENTER);
        lblTabBandeja.setForeground(new Color(110, 120, 130));
        lblTabBandeja.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblTabBandeja.setCursor(new Cursor(Cursor.HAND_CURSOR));
        lblTabBandeja.setBounds(30, 0, 120, 44);
        panelSubMenu.add(lblTabBandeja);

        lblTabBandeja.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (marcoPadre != null) {
                    marcoPadre.mostrarPantalla("PANTALLA_BANDEJA_TICKETS");
                }
            }
        });

        JLabel lblTabRegistrar = new JLabel("Registrar Incidencia", SwingConstants.CENTER);
        lblTabRegistrar.setForeground(Color.decode("#0095D9"));
        lblTabRegistrar.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblTabRegistrar.setBorder(new MatteBorder(0, 0, 3, 0, Color.decode("#0095D9")));
        lblTabRegistrar.setCursor(new Cursor(Cursor.HAND_CURSOR));
        lblTabRegistrar.setBounds(165, 0, 130, 44);
        panelSubMenu.add(lblTabRegistrar);

        // =========================================================================
        // 3. TARJETA 1: "1. Datos del Solicitante"
        // =========================================================================
        JPanel cardSolicitante = new JPanel();
        cardSolicitante.setBackground(Color.WHITE);
        cardSolicitante.setBounds(160, 114, 780, 102);
        cardSolicitante.setBorder(new LineBorder(new Color(225, 230, 235), 1, true));
        cardSolicitante.setLayout(null);
        add(cardSolicitante);

        JLabel lblTitulo1 = new JLabel("●  1. Datos del Solicitante");
        lblTitulo1.setForeground(Color.decode("#2B3990"));
        lblTitulo1.setFont(new Font("Segoe UI", Font.BOLD, 14));
        lblTitulo1.setBounds(25, 12, 300, 20);
        cardSolicitante.add(lblTitulo1);

        JLabel lblNombre = new JLabel("Nombre Completo");
        lblNombre.setForeground(new Color(66, 66, 66));
        lblNombre.setFont(new Font("Segoe UI", Font.BOLD, 11));
        lblNombre.setBounds(25, 38, 200, 16);
        cardSolicitante.add(lblNombre);

        txtNombreSolicitante = new JTextField();
        txtNombreSolicitante.setEditable(false);
        txtNombreSolicitante.setBackground(Color.decode("#F8FAFC"));
        txtNombreSolicitante.setFont(new Font("Segoe UI", Font.BOLD, 12));
        txtNombreSolicitante.setBounds(25, 56, 230, 32);
        txtNombreSolicitante.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(215, 220, 225), 1, true),
                BorderFactory.createEmptyBorder(4, 10, 4, 10)));
        cardSolicitante.add(txtNombreSolicitante);

        JLabel lblArea = new JLabel("Área / Servicio");
        lblArea.setForeground(new Color(66, 66, 66));
        lblArea.setFont(new Font("Segoe UI", Font.BOLD, 11));
        lblArea.setBounds(275, 38, 200, 16);
        cardSolicitante.add(lblArea);

        cmbAreaSolicitante = new JComboBox<String>();
        cmbAreaSolicitante.setModel(new DefaultComboBoxModel<String>(CatalogoClinica.obtenerAreasClinicas(false)));
        cmbAreaSolicitante.setEnabled(true);
        cmbAreaSolicitante.setBackground(Color.WHITE);
        cmbAreaSolicitante.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        cmbAreaSolicitante.setBounds(275, 56, 230, 32);
        cardSolicitante.add(cmbAreaSolicitante);

        JLabel lblCargo = new JLabel("Rol / Cargo");
        lblCargo.setForeground(new Color(66, 66, 66));
        lblCargo.setFont(new Font("Segoe UI", Font.BOLD, 11));
        lblCargo.setBounds(525, 38, 200, 16);
        cardSolicitante.add(lblCargo);

        cmbCargoSolicitante = new JComboBox<String>();
        cmbCargoSolicitante.setModel(new DefaultComboBoxModel<String>(new String[] {
            "-- Seleccione --", "Médico General", "Enfermería", "Recepción", "Ingeniero de Soporte", "Administrador de TI"
        }));
        cmbCargoSolicitante.setEnabled(false);
        cmbCargoSolicitante.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        cmbCargoSolicitante.setBounds(525, 56, 230, 32);
        cardSolicitante.add(cmbCargoSolicitante);

        // =========================================================================
        // 4. TARJETA 2: "2. Detalles del Incidente" + Evidencia Adjunta
        // =========================================================================
        JPanel cardDetalles = new JPanel();
        cardDetalles.setBackground(Color.WHITE);
        cardDetalles.setBounds(160, 226, 780, 344);
        cardDetalles.setBorder(new LineBorder(new Color(225, 230, 235), 1, true));
        cardDetalles.setLayout(null);
        add(cardDetalles);

        JLabel lblTitulo2 = new JLabel("●  2. Detalles del Incidente");
        lblTitulo2.setForeground(Color.decode("#2B3990"));
        lblTitulo2.setFont(new Font("Segoe UI", Font.BOLD, 14));
        lblTitulo2.setBounds(25, 12, 300, 20);
        cardDetalles.add(lblTitulo2);

        // Fila 1: Categoría y Prioridad
        JLabel lblCategoria = new JLabel("Categoría");
        lblCategoria.setForeground(new Color(66, 66, 66));
        lblCategoria.setFont(new Font("Segoe UI", Font.BOLD, 11));
        lblCategoria.setBounds(25, 40, 250, 16);
        cardDetalles.add(lblCategoria);

        cmbCategoria = new JComboBox<String>();
        cmbCategoria.setModel(new DefaultComboBoxModel<String>(new String[] {
            "Hardware (PC, Impresoras)", "Software (Historia Clínica)", "Redes (Sin Internet)", "Periféricos / Telefonía"
        }));
        cmbCategoria.setBackground(Color.WHITE);
        cmbCategoria.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        cmbCategoria.setBounds(25, 58, 350, 32);
        cardDetalles.add(cmbCategoria);

        JLabel lblPrioridad = new JLabel("Prioridad Sugerida");
        lblPrioridad.setForeground(new Color(66, 66, 66));
        lblPrioridad.setFont(new Font("Segoe UI", Font.BOLD, 11));
        lblPrioridad.setBounds(405, 40, 250, 16);
        cardDetalles.add(lblPrioridad);

        cmbPrioridad = new JComboBox<String>();
        cmbPrioridad.setModel(new DefaultComboBoxModel<String>(new String[] {
            "ALTA (Crítico - Urgente)", "MEDIA (Normal)", "BAJA (Consulta)"
        }));
        cmbPrioridad.setBackground(Color.WHITE);
        cmbPrioridad.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        cmbPrioridad.setBounds(405, 58, 350, 32);
        cardDetalles.add(cmbPrioridad);

        // Fila 2: Asunto Breve
        JLabel lblAsunto = new JLabel("Asunto Breve");
        lblAsunto.setForeground(new Color(66, 66, 66));
        lblAsunto.setFont(new Font("Segoe UI", Font.BOLD, 11));
        lblAsunto.setBounds(25, 98, 300, 16);
        cardDetalles.add(lblAsunto);

        txtAsuntoBreve = new JTextField();
        txtAsuntoBreve.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        txtAsuntoBreve.setToolTipText("Ej: No enciende el computador del consultorio 3");
        txtAsuntoBreve.setBounds(25, 116, 730, 32);
        txtAsuntoBreve.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(215, 220, 225), 1, true),
                BorderFactory.createEmptyBorder(4, 10, 4, 10)));
        cardDetalles.add(txtAsuntoBreve);

        // Fila 3: Descripción Detallada del Fallo
        JLabel lblDescripcion = new JLabel("Descripción Detallada del Fallo");
        lblDescripcion.setForeground(new Color(66, 66, 66));
        lblDescripcion.setFont(new Font("Segoe UI", Font.BOLD, 11));
        lblDescripcion.setBounds(25, 156, 300, 16);
        cardDetalles.add(lblDescripcion);

        txtDescripcionFallo = new JTextArea();
        txtDescripcionFallo.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        txtDescripcionFallo.setLineWrap(true);
        txtDescripcionFallo.setWrapStyleWord(true);
        txtDescripcionFallo.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));

        JScrollPane scrollDescripcion = new JScrollPane(txtDescripcionFallo);
        scrollDescripcion.setBounds(25, 174, 730, 78);
        scrollDescripcion.setBorder(new LineBorder(new Color(215, 220, 225), 1, true));
        cardDetalles.add(scrollDescripcion);

        // Fila 4 (NUEVA): Adjuntar Evidencia (RF-21 y RNF-37)
        JLabel lblEvidencia = new JLabel("Evidencia Adjunta (Opcional — Formatos .jpg, .png o .pdf | Máximo 5 MB)");
        lblEvidencia.setForeground(new Color(66, 66, 66));
        lblEvidencia.setFont(new Font("Segoe UI", Font.BOLD, 11));
        lblEvidencia.setBounds(25, 264, 500, 16);
        cardDetalles.add(lblEvidencia);

        JButton btnAdjuntar = new JButton("+ Adjuntar Archivo");
        btnAdjuntar.setBackground(Color.decode("#EBF3FA"));
        btnAdjuntar.setForeground(Color.decode("#2B3990"));
        btnAdjuntar.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnAdjuntar.setBorder(new LineBorder(Color.decode("#0095D9"), 1, true));
        btnAdjuntar.setFocusPainted(false);
        btnAdjuntar.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnAdjuntar.setBounds(25, 284, 150, 34);
        cardDetalles.add(btnAdjuntar);

        lblArchivoSeleccionado = new JLabel("  Ningún archivo adjunto");
        lblArchivoSeleccionado.setOpaque(true);
        lblArchivoSeleccionado.setBackground(Color.decode("#F8FAFC"));
        lblArchivoSeleccionado.setForeground(new Color(115, 125, 135));
        lblArchivoSeleccionado.setFont(new Font("Segoe UI", Font.ITALIC, 12));
        lblArchivoSeleccionado.setBorder(new LineBorder(new Color(215, 220, 225), 1, true));
        lblArchivoSeleccionado.setBounds(185, 284, 480, 34);
        cardDetalles.add(lblArchivoSeleccionado);

        btnQuitarArchivo = new JButton("Quitar");
        btnQuitarArchivo.setBackground(Color.decode("#FEE2E2"));
        btnQuitarArchivo.setForeground(Color.decode("#DC2626"));
        btnQuitarArchivo.setFont(new Font("Segoe UI", Font.BOLD, 11));
        btnQuitarArchivo.setBorder(new LineBorder(Color.decode("#FECACA"), 1, true));
        btnQuitarArchivo.setFocusPainted(false);
        btnQuitarArchivo.setEnabled(false);
        btnQuitarArchivo.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnQuitarArchivo.setBounds(675, 284, 80, 34);
        cardDetalles.add(btnQuitarArchivo);

        // =========================================================================
        // 5. BOTÓN INFERIOR "► Generar Ticket de Soporte" (#0095D9)
        // =========================================================================
        JButton btnGenerarTicket = new JButton("►  Generar Ticket de Soporte");
        btnGenerarTicket.setBackground(Color.decode("#0095D9"));
        btnGenerarTicket.setForeground(Color.WHITE);
        btnGenerarTicket.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnGenerarTicket.setFocusPainted(false);
        btnGenerarTicket.setBorderPainted(false);
        btnGenerarTicket.setOpaque(true);
        btnGenerarTicket.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnGenerarTicket.setBounds(430, 582, 240, 40);
        add(btnGenerarTicket);

        // =========================================================================
        // 6. EVENTOS DE ADJUNTOS Y REGISTRO
        // =========================================================================
        btnAdjuntar.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                seleccionarArchivoEvidencia();
            }
        });

        btnQuitarArchivo.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                limpiarEvidencia();
            }
        });

        btnGenerarTicket.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                procesarNuevoTicket();
            }
        });
    }

    /**
     * Abre el explorador de Windows filtrando solo imágenes y PDF, y valida peso + firma real
     */
    private void seleccionarArchivoEvidencia() {
        JFileChooser selector = new JFileChooser();
        selector.setDialogTitle("Seleccionar evidencia del fallo (Máx. 5 MB)");
        selector.setAcceptAllFileFilterUsed(false);
        selector.addChoosableFileFilter(new FileNameExtensionFilter(
                "Evidencias permitidas (*.jpg, *.jpeg, *.png, *.pdf)", "jpg", "jpeg", "png", "pdf"));

        int resultado = selector.showOpenDialog(this);
        if (resultado == JFileChooser.APPROVE_OPTION) {
            File elegido = selector.getSelectedFile();
            String error = ValidadorArchivos.validarEvidencia(elegido);

            if (error != null) {
                JOptionPane.showMessageDialog(this, error, "Archivo Rechazado (RF-21)", JOptionPane.ERROR_MESSAGE);
                return;
            }

            this.archivoEvidencia = elegido;
            String textoArchivo = "  " + elegido.getName() + " (" + ValidadorArchivos.formatearTamano(elegido.length()) + ")";
            lblArchivoSeleccionado.setText(textoArchivo);
            lblArchivoSeleccionado.setForeground(Color.decode("#15803D"));
            lblArchivoSeleccionado.setFont(new Font("Segoe UI", Font.BOLD, 12));
            btnQuitarArchivo.setEnabled(true);
        }
    }

    private void limpiarEvidencia() {
        this.archivoEvidencia = null;
        lblArchivoSeleccionado.setText("  Ningún archivo adjunto");
        lblArchivoSeleccionado.setForeground(new Color(115, 125, 135));
        lblArchivoSeleccionado.setFont(new Font("Segoe UI", Font.ITALIC, 12));
        btnQuitarArchivo.setEnabled(false);
    }

    public void autocompletarSolicitante(String nombreCompleto, String area, String cargo) {
        txtNombreSolicitante.setText(nombreCompleto);
        cmbCargoSolicitante.setSelectedItem(cargo);

        for (int i = 0; i < cmbAreaSolicitante.getItemCount(); i++) {
            if (cmbAreaSolicitante.getItemAt(i).toLowerCase().startsWith(area.toLowerCase())) {
                cmbAreaSolicitante.setSelectedIndex(i);
                break;
            }
        }
    }

    private void procesarNuevoTicket() {
        String asunto = txtAsuntoBreve.getText().trim();
        String descripcion = txtDescripcionFallo.getText().trim();

        if (asunto.isEmpty() || descripcion.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Por favor diligencie el Asunto Breve y la Descripción Detallada del Fallo.",
                    "Campos Obligatorios", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String solicitante = txtNombreSolicitante.getText();
        String area = cmbAreaSolicitante.getSelectedItem().toString();
        String categoriaCompleta = cmbCategoria.getSelectedItem().toString();
        String prioridadCompleta = cmbPrioridad.getSelectedItem().toString();

        String categoriaCorta = categoriaCompleta.split(" ")[0];
        String prioridadCorta = prioridadCompleta.split(" ")[0];
        String fechaHoy = LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));

        long pesoEvidenciaBytes = (archivoEvidencia != null) ? archivoEvidencia.length() : 0L;
        String rutaEvidencia = (archivoEvidencia != null) ? archivoEvidencia.getAbsolutePath() : "";

        // Limpiamos el formulario para el siguiente reporte
        txtAsuntoBreve.setText("");
        txtDescripcionFallo.setText("");
        cmbCategoria.setSelectedIndex(0);
        cmbPrioridad.setSelectedIndex(0);
        limpiarEvidencia();

        if (marcoPadre != null) {
            marcoPadre.registrarTicketYMostrarConfirmacion(
                    fechaHoy, solicitante, area, categoriaCorta, prioridadCorta,
                    asunto, descripcion, rutaEvidencia, pesoEvidenciaBytes);
        }
    }

    public BarraSuperior getBarraSuperior() {
        return barraSuperior;
    }
}