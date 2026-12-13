package com.netcom.agente;

import com.netcom.agente.service.EjecutorAuditoriaAutomatica;
import com.netcom.agente.ui.VentanaAgenteInventario;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

public class AgenteInventarioApp {

    public static void main(String[] args) {
        boolean modoAuto = false;
        String rutaConfig = null;

        if (args != null) {
            for (String arg : args) {
                if ("--auto".equalsIgnoreCase(arg)) {
                    modoAuto = true;
                } else if (arg != null && arg.startsWith("--config=")) {
                    rutaConfig = arg.substring("--config=".length()).trim();
                }
            }
        }

        if (modoAuto) {
            System.setProperty("java.awt.headless", "true");
            EjecutorAuditoriaAutomatica ejecutor = new EjecutorAuditoriaAutomatica();
            int codigoSalida = ejecutor.ejecutar(rutaConfig);
            System.exit(codigoSalida);
            return;
        }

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
