package com.netcom.agente.service;

import com.netcom.agente.AgenteInventarioApp;
import com.netcom.agente.model.DatosHardware;
import com.netcom.agente.service.PortalApiClient.RespuestaSincronizacion;
import java.io.BufferedReader;
import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Properties;

/**
 * Ejecutor silencioso (headless) para auditoría mensual automatizada del Agente Valforyen (--auto).
 * Lee agente.properties, recolecta hardware real, reintenta hasta 3 veces ante fallos de red (RNF-40),
 * sincroniza contra POST /api/agente/sincronizar y deja rastro en agente-inventario.log.
 */
public class EjecutorAuditoriaAutomatica {

    private static final int MAX_REINTENTOS = 3;
    private static final long ESPERA_REINTENTO_MS = 5000L;
    private static final DateTimeFormatter FMT_LOG = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final RecolectorHardwareWindows recolector = new RecolectorHardwareWindows();
    private final PortalApiClient apiClient = new PortalApiClient();

    public int ejecutar(String rutaConfigExplicita) {
        Path rutaConfig = resolverRutaConfiguracion(rutaConfigExplicita);
        Path rutaLog = resolverRutaLog(rutaConfig);

        escribirLog(rutaLog, "INFO", "=== Inicio de auditoría automática mensual (Valforyen Agente --auto) ===");
        escribirLog(rutaLog, "INFO", "Archivo de configuración: " + rutaConfig.toAbsolutePath());

        Properties props;
        try {
            props = cargarPropiedades(rutaConfig);
        } catch (IOException ex) {
            escribirLog(rutaLog, "ERROR", "No se pudo leer agente.properties: " + ex.getMessage());
            return 1;
        }

        String urlServidor = leerObligatorio(props, "urlServidor", rutaLog);
        String usuarioTi = leerObligatorio(props, "usuarioTi", rutaLog);
        String claveTi = leerObligatorio(props, "claveTi", rutaLog);
        String sedeIdTxt = leerObligatorio(props, "sedeId", rutaLog);

        if (urlServidor == null || usuarioTi == null || claveTi == null || sedeIdTxt == null) {
            return 1;
        }

        long sedeId;
        Long areaId = null;
        try {
            sedeId = Long.parseLong(sedeIdTxt.trim());
            String areaIdTxt = props.getProperty("areaId");
            if (areaIdTxt != null && !areaIdTxt.isBlank()) {
                areaId = Long.parseLong(areaIdTxt.trim());
            }
        } catch (NumberFormatException ex) {
            escribirLog(rutaLog, "ERROR", "sedeId o areaId inválido en agente.properties: " + ex.getMessage());
            return 1;
        }

        DatosHardware hardware;
        try {
            escribirLog(rutaLog, "INFO", "Iniciando recolección de hardware Windows (CIM/WMI)...");
            hardware = recolector.recolectar(paso -> {
                // Silencioso en modo headless para no inflar el log
            });
            escribirLog(
                    rutaLog,
                    "INFO",
                    "Hardware recolectado: Hostname=" + hardware.hostname()
                            + " | UUID=" + hardware.uuidSistema()
                            + " | IP=" + hardware.direccionIp()
            );
        } catch (Exception ex) {
            String detalleError = "Fallo durante la recolección local de hardware: " + ex.getMessage();
            escribirLog(rutaLog, "ERROR", detalleError);
            return 1;
        }

        Exception ultimoError = null;
        for (int intento = 1; intento <= MAX_REINTENTOS; intento++) {
            try {
                escribirLog(rutaLog, "INFO", "Sincronizando con " + urlServidor + " (intento " + intento + "/" + MAX_REINTENTOS + ")...");
                RespuestaSincronizacion resp = apiClient.sincronizarEquipo(
                        urlServidor,
                        usuarioTi,
                        claveTi,
                        hardware,
                        sedeId,
                        areaId
                );
                escribirLog(
                        rutaLog,
                        "OK",
                        "Sincronización exitosa: codigoActivo=" + resp.codigoActivo()
                                + " | accion=" + resp.accion()
                                + " | cambiosDetectados=" + resp.cambiosDetectados()
                                + " | ultimaAuditoria=" + resp.ultimaAuditoria()
                );
                escribirLog(rutaLog, "INFO", "=== Fin de auditoría automática mensual (EXITOSO) ===");
                return 0;
            } catch (Exception ex) {
                ultimoError = ex;
                escribirLog(rutaLog, "WARN", "Intento " + intento + " fallido: " + ex.getMessage());
                if (intento < MAX_REINTENTOS) {
                    try {
                        Thread.sleep(ESPERA_REINTENTO_MS);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }
            }
        }

        String mensajeFinalError = ultimoError != null ? ultimoError.getMessage() : "Error desconocido al sincronizar.";
        escribirLog(rutaLog, "ERROR", "Sincronización fallida tras " + MAX_REINTENTOS + " intentos: " + mensajeFinalError);

        // Intenta reportar AUDITORIA_CON_ERROR al servidor si hay conectividad parcial
        if (hardware.uuidSistema() != null && !hardware.uuidSistema().isBlank()) {
            try {
                String detalle = "Fallo en auditoría automática mensual (--auto): " + mensajeFinalError;
                if (detalle.length() > 280) {
                    detalle = detalle.substring(0, 280);
                }
                apiClient.reportarEstado(
                        urlServidor,
                        usuarioTi,
                        claveTi,
                        hardware.uuidSistema(),
                        "AUDITORIA_CON_ERROR",
                        detalle
                );
                escribirLog(rutaLog, "INFO", "Estado AUDITORIA_CON_ERROR reportado correctamente al portal.");
            } catch (Exception exReporte) {
                escribirLog(
                        rutaLog,
                        "WARN",
                        "No fue posible reportar AUDITORIA_CON_ERROR al servidor (sin conexión o credenciales): " + exReporte.getMessage()
                );
            }
        }

        escribirLog(rutaLog, "INFO", "=== Fin de auditoría automática mensual (CON ERROR) ===");
        return 1;
    }

    private Path resolverRutaConfiguracion(String rutaExplicita) {
        if (rutaExplicita != null && !rutaExplicita.isBlank()) {
            return Paths.get(rutaExplicita.trim()).toAbsolutePath().normalize();
        }
        Path dirJar = obtenerDirectorioJar();
        Path juntoAlJar = dirJar.resolve("agente.properties");
        if (Files.exists(juntoAlJar)) {
            return juntoAlJar;
        }
        Path enDirActual = Paths.get("agente.properties").toAbsolutePath().normalize();
        if (Files.exists(enDirActual)) {
            return enDirActual;
        }
        return juntoAlJar;
    }

    private Path resolverRutaLog(Path rutaConfig) {
        Path padre = rutaConfig.getParent();
        if (padre != null && Files.exists(padre)) {
            return padre.resolve("agente-inventario.log");
        }
        return obtenerDirectorioJar().resolve("agente-inventario.log");
    }

    private Path obtenerDirectorioJar() {
        try {
            Path ubicacion = Paths.get(
                    AgenteInventarioApp.class.getProtectionDomain().getCodeSource().getLocation().toURI()
            ).toAbsolutePath().normalize();
            return Files.isDirectory(ubicacion) ? ubicacion : ubicacion.getParent();
        } catch (URISyntaxException | SecurityException ex) {
            return Paths.get(".").toAbsolutePath().normalize();
        }
    }

    private Properties cargarPropiedades(Path rutaConfig) throws IOException {
        if (!Files.exists(rutaConfig) || !Files.isRegularFile(rutaConfig)) {
            throw new IOException("No existe el archivo de configuración en " + rutaConfig.toAbsolutePath());
        }
        Properties props = new Properties();
        try (BufferedReader reader = Files.newBufferedReader(rutaConfig, StandardCharsets.UTF_8)) {
            props.load(reader);
        }
        return props;
    }

    private String leerObligatorio(Properties props, String clave, Path rutaLog) {
        String valor = props.getProperty(clave);
        if (valor == null || valor.isBlank()) {
            escribirLog(rutaLog, "ERROR", "Falta la propiedad obligatoria '" + clave + "' en agente.properties.");
            return null;
        }
        return valor.trim();
    }

    private void escribirLog(Path rutaLog, String nivel, String mensaje) {
        String linea = "[" + LocalDateTime.now().format(FMT_LOG) + "] [" + nivel + "] " + mensaje;
        System.out.println(linea);
        try {
            Path dir = rutaLog.getParent();
            if (dir != null) {
                Files.createDirectories(dir);
            }
            Files.writeString(
                    rutaLog,
                    linea + System.lineSeparator(),
                    StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.APPEND
            );
        } catch (IOException ex) {
            System.err.println("No se pudo escribir en el archivo de log " + rutaLog + ": " + ex.getMessage());
        }
    }
}
