package com.netcom.agente;

import com.netcom.agente.ui.VentanaAgenteInventario;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

public class AgenteInventarioApp {

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            // Usa LookAndFeel por defecto si falla el nativo
        }

        SwingUtilities.invokeLater(() -> {
            VentanaAgenteInventario ventana = new VentanaAgenteInventario();
            ventana.setVisible(true);
        });
    }
}
