package com.netcom.helpdesk.service;

import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/**
 * Validación de evidencias adjuntas en servidor con verificación de Magic Bytes reales (RF-21 y RNF-37).
 * Adaptación para Spring MultipartFile de docs/referencia-eclipse/.../ValidadorArchivos.java.
 */
@Service
public class ValidadorArchivosService {

    public static final long TAMANO_MAXIMO_BYTES = 5L * 1024L * 1024L; // 5,00 MB (5242880 bytes)
    public static final long TAMANO_MAXIMO_FOTO_PERFIL_BYTES = 2L * 1024L * 1024L; // 2,00 MB (2097152 bytes)

    private static final byte[] MAGIC_PNG = new byte[] {
        (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A
    };

    public record ResultadoValidacionArchivo(
            String nombreOriginalLimpio,
            String extensionValidada,
            String tipoMimeCanonico,
            long pesoBytes
    ) {
    }

    public ResultadoValidacionArchivo validar(MultipartFile archivo) {
        if (archivo == null || archivo.isEmpty() || archivo.getSize() <= 0) {
            throw new IllegalArgumentException("El archivo seleccionado está vacío (0 bytes).");
        }

        long peso = archivo.getSize();
        if (peso > TAMANO_MAXIMO_BYTES) {
            throw new IllegalArgumentException(
                    "El archivo supera el límite máximo permitido de 5,00 MB (peso actual: "
                            + formatearTamano(peso) + ").");
        }

        String nombreOriginal = extraerNombreBaseSeguro(archivo.getOriginalFilename());
        String nombreLower = nombreOriginal.toLowerCase(Locale.ROOT);

        String extension;
        String tipoEsperado;
        String mimeCanonico;

        if (nombreLower.endsWith(".jpg")) {
            extension = "jpg";
            tipoEsperado = "JPG";
            mimeCanonico = "image/jpeg";
        } else if (nombreLower.endsWith(".jpeg")) {
            extension = "jpeg";
            tipoEsperado = "JPG";
            mimeCanonico = "image/jpeg";
        } else if (nombreLower.endsWith(".png")) {
            extension = "png";
            tipoEsperado = "PNG";
            mimeCanonico = "image/png";
        } else if (nombreLower.endsWith(".pdf")) {
            extension = "pdf";
            tipoEsperado = "PDF";
            mimeCanonico = "application/pdf";
        } else {
            throw new IllegalArgumentException(
                    "Formato no permitido. Solo se aceptan archivos .jpg, .jpeg, .png o .pdf.");
        }

        if (!coincideFirmaBinaria(archivo, tipoEsperado)) {
            throw new IllegalArgumentException(
                    "El contenido real del archivo no coincide con su extensión (." + extension
                            + "). Archivo rechazado por seguridad.");
        }

        return new ResultadoValidacionArchivo(nombreOriginal, extension, mimeCanonico, peso);
    }

    /**
     * Valida una foto de perfil: únicamente imágenes reales .jpg, .jpeg o .png (sin PDF),
     * tamaño máximo de 2,00 MB y verificación de firma binaria real (Magic Bytes).
     */
    public ResultadoValidacionArchivo validarFotoPerfil(MultipartFile archivo) {
        if (archivo == null || archivo.isEmpty() || archivo.getSize() <= 0) {
            throw new IllegalArgumentException("Debe seleccionar una imagen de perfil válida.");
        }

        long peso = archivo.getSize();
        if (peso > TAMANO_MAXIMO_FOTO_PERFIL_BYTES) {
            throw new IllegalArgumentException(
                    "La foto de perfil supera el límite máximo permitido de 2,00 MB (peso actual: "
                            + formatearTamano(peso) + ").");
        }

        String nombreOriginal = extraerNombreBaseSeguro(archivo.getOriginalFilename());
        String nombreLower = nombreOriginal.toLowerCase(Locale.ROOT);

        String extension;
        String tipoEsperado;
        String mimeCanonico;

        if (nombreLower.endsWith(".jpg")) {
            extension = "jpg";
            tipoEsperado = "JPG";
            mimeCanonico = "image/jpeg";
        } else if (nombreLower.endsWith(".jpeg")) {
            extension = "jpeg";
            tipoEsperado = "JPG";
            mimeCanonico = "image/jpeg";
        } else if (nombreLower.endsWith(".png")) {
            extension = "png";
            tipoEsperado = "PNG";
            mimeCanonico = "image/png";
        } else {
            throw new IllegalArgumentException(
                    "Formato no permitido para foto de perfil. Solo se aceptan imágenes .jpg, .jpeg o .png.");
        }

        if (!coincideFirmaBinaria(archivo, tipoEsperado)) {
            throw new IllegalArgumentException(
                    "El archivo seleccionado no corresponde a una imagen real (." + extension
                            + "). Archivo rechazado por seguridad.");
        }

        return new ResultadoValidacionArchivo(nombreOriginal, extension, mimeCanonico, peso);
    }

    private boolean coincideFirmaBinaria(MultipartFile archivo, String tipo) {
        byte[] cabecera = new byte[8];
        int totalLeidos = 0;

        try (InputStream is = archivo.getInputStream()) {
            while (totalLeidos < cabecera.length) {
                int n = is.read(cabecera, totalLeidos, cabecera.length - totalLeidos);
                if (n == -1) {
                    break;
                }
                totalLeidos += n;
            }
        } catch (IOException ex) {
            return false;
        }

        if ("JPG".equals(tipo)) {
            return totalLeidos >= 3
                    && cabecera[0] == (byte) 0xFF
                    && cabecera[1] == (byte) 0xD8
                    && cabecera[2] == (byte) 0xFF;
        }

        if ("PNG".equals(tipo)) {
            if (totalLeidos < MAGIC_PNG.length) {
                return false;
            }
            for (int i = 0; i < MAGIC_PNG.length; i++) {
                if (cabecera[i] != MAGIC_PNG[i]) {
                    return false;
                }
            }
            return true;
        }

        if ("PDF".equals(tipo)) {
            return totalLeidos >= 4
                    && cabecera[0] == 0x25 // %
                    && cabecera[1] == 0x50 // P
                    && cabecera[2] == 0x44 // D
                    && cabecera[3] == 0x46; // F
        }

        return false;
    }

    private String extraerNombreBaseSeguro(String originalFilename) {
        if (originalFilename == null || originalFilename.isBlank()) {
            throw new IllegalArgumentException("El archivo adjunto no tiene un nombre válido.");
        }
        String sinBackslash = originalFilename.replace("\\", "/");
        int ultimaBarra = sinBackslash.lastIndexOf('/');
        String nombreBase = (ultimaBarra >= 0) ? sinBackslash.substring(ultimaBarra + 1) : sinBackslash;
        nombreBase = nombreBase.trim();
        if (nombreBase.isEmpty()) {
            throw new IllegalArgumentException("El archivo adjunto no tiene un nombre válido.");
        }
        return nombreBase.length() > 255 ? nombreBase.substring(nombreBase.length() - 255) : nombreBase;
    }

    public String formatearTamano(long bytes) {
        if (bytes < 1024) {
            return bytes + " B";
        }
        if (bytes < 1024 * 1024) {
            return String.format(Locale.US, "%.1f KB", bytes / 1024.0);
        }
        return String.format(Locale.US, "%.2f MB", bytes / (1024.0 * 1024.0));
    }
}
