package com.netcom.utilidades;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;

public class ValidadorArchivos {

    // Límite oficial de los requisitos: 5.00 MB en bytes (RF-21 y RNF-37)
    public static final long TAMANO_MAXIMO_BYTES = 5L * 1024L * 1024L;

    /**
     * Valida existencia, extensión, peso máximo (5 MB) y firma binaria real (Magic Bytes).
     * Devuelve null si el archivo es 100% válido, o un mensaje de error claro si falla.
     */
    public static String validarEvidencia(File archivo) {
        if (archivo == null || !archivo.exists() || !archivo.isFile()) {
            return "El archivo seleccionado no existe o no se puede leer.";
        }

        // 1. Validar peso máximo de 5 MB
        if (archivo.length() == 0) {
            return "El archivo está vacío (0 bytes).";
        }
        if (archivo.length() > TAMANO_MAXIMO_BYTES) {
            return "El archivo supera el límite permitido de 5,00 MB (peso actual: "
                    + formatearTamano(archivo.length()) + ").";
        }

        // 2. Validar extensión permitida (.jpg, .jpeg, .png, .pdf)
        String nombre = archivo.getName().toLowerCase();
        String tipoEsperado;
        if (nombre.endsWith(".jpg") || nombre.endsWith(".jpeg")) {
            tipoEsperado = "JPG";
        } else if (nombre.endsWith(".png")) {
            tipoEsperado = "PNG";
        } else if (nombre.endsWith(".pdf")) {
            tipoEsperado = "PDF";
        } else {
            return "Formato no permitido. Solo se aceptan archivos .jpg, .jpeg, .png o .pdf.";
        }

        // 3. Validar contenido real interno (Magic Bytes - RNF-37)
        if (!coincideFirmaBinaria(archivo, tipoEsperado)) {
            return "El contenido real del archivo no coincide con su extensión (" + tipoEsperado
                    + "). Archivo rechazado por seguridad.";
        }

        return null; // Archivo aprobado
    }

    /**
     * Lee los primeros 4 bytes del archivo para verificar su firma real:
     * JPG: FF D8 FF | PNG: 89 50 4E 47 | PDF: 25 50 44 46 (%PDF)
     */
    private static boolean coincideFirmaBinaria(File archivo, String tipo) {
        byte[] cabecera = new byte[4];
        try (FileInputStream fis = new FileInputStream(archivo)) {
            int leidos = fis.read(cabecera);
            if (leidos < 4) {
                return false;
            }
            if (tipo.equals("JPG")) {
                return (cabecera[0] == (byte) 0xFF && cabecera[1] == (byte) 0xD8 && cabecera[2] == (byte) 0xFF);
            } else if (tipo.equals("PNG")) {
                return (cabecera[0] == (byte) 0x89 && cabecera[1] == (byte) 0x50
                        && cabecera[2] == (byte) 0x4E && cabecera[3] == (byte) 0x47);
            } else if (tipo.equals("PDF")) {
                return (cabecera[0] == (byte) 0x25 && cabecera[1] == (byte) 0x50
                        && cabecera[2] == (byte) 0x44 && cabecera[3] == (byte) 0x46);
            }
        } catch (IOException e) {
            return false;
        }
        return false;
    }

    public static String formatearTamano(long bytes) {
        if (bytes < 1024) {
            return bytes + " B";
        } else if (bytes < 1024 * 1024) {
            return String.format("%.1f KB", bytes / 1024.0);
        } else {
            return String.format("%.2f MB", bytes / (1024.0 * 1024.0));
        }
    }
}