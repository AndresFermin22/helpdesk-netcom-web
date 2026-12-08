package com.netcom.agente.service;

import com.netcom.agente.model.DatosHardware;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * Recolector real de hardware para Windows 10/11 usando PowerShell CIM/WMI y red nativa Java (RF-45, RNF-45).
 * Adaptado de docs/referencia-eclipse/src/com/netcom/utilidades/RecolectorInventario.java.
 */
public class RecolectorHardwareWindows {

    private static final String NO_DISPONIBLE = "NO DISPONIBLE";

    public DatosHardware recolectar(Consumer<String> progreso) {
        notificar(progreso, "Leyendo nombre del equipo (Hostname)...");
        String hostname = obtenerNombreEquipo();

        notificar(progreso, "Consultando UUID del sistema (Win32_ComputerSystemProduct)...");
        String uuid = obtenerUuidSistema();

        notificar(progreso, "Consultando Placa Base y Serial de fábrica...");
        String placaBase = obtenerPlacaBase();
        String serialPlaca = obtenerSerialPlaca();

        notificar(progreso, "Consultando Procesador (CPU)...");
        String procesador = obtenerProcesador();

        notificar(progreso, "Consultando Memoria RAM instalada...");
        String memoriaRam = obtenerMemoriaRam();

        notificar(progreso, "Consultando Unidades de Almacenamiento...");
        List<String> discos = obtenerDiscosAlmacenamiento();
        String almacenamiento = String.join(" | ", discos);

        notificar(progreso, "Consultando Sistema Operativo...");
        String sistemaOperativo = obtenerSistemaOperativo();

        notificar(progreso, "Detectando adaptador de red activo (IPv4 y MAC)...");
        String[] ipMac = obtenerIpYMacActiva();

        notificar(progreso, "Lectura de hardware completada.");
        return new DatosHardware(
                hostname,
                uuid,
                serialPlaca,
                placaBase,
                procesador,
                memoriaRam,
                almacenamiento,
                sistemaOperativo,
                ipMac[0],
                ipMac[1]
        );
    }

    private void notificar(Consumer<String> progreso, String mensaje) {
        if (progreso != null) {
            progreso.accept(mensaje);
        }
    }

    private List<String> ejecutarConsultaWindows(String comandoPowerShell) {
        List<String> lineas = new ArrayList<>();
        try {
            ProcessBuilder pb = new ProcessBuilder(
                    "powershell.exe",
                    "-NoProfile",
                    "-ExecutionPolicy", "Bypass",
                    "-Command",
                    "[Console]::OutputEncoding = [System.Text.Encoding]::UTF8; " + comandoPowerShell
            );
            pb.redirectErrorStream(true);
            Process proceso = pb.start();

            try (BufferedReader lector = new BufferedReader(
                    new InputStreamReader(proceso.getInputStream(), StandardCharsets.UTF_8))) {
                String linea;
                while ((linea = lector.readLine()) != null) {
                    String limpia = linea.trim();
                    if (!limpia.isEmpty()) {
                        lineas.add(limpia);
                    }
                }
            }
            proceso.waitFor();
        } catch (Exception ex) {
            lineas.add(NO_DISPONIBLE);
        }
        return lineas;
    }

    private String validarDatoFabrica(String valor) {
        if (valor == null || valor.isBlank()) {
            return NO_DISPONIBLE;
        }
        String limpio = valor.trim();
        String lower = limpio.toLowerCase(Locale.ROOT);
        if (lower.contains("to be filled")
                || lower.contains("default string")
                || lower.equals("none")
                || lower.equals("o.e.m.")
                || lower.equals("00000000")
                || lower.equals("ffffffff-ffff-ffff-ffff-ffffffffffff")) {
            return NO_DISPONIBLE;
        }
        return limpio;
    }

    private String obtenerPlacaBase() {
        List<String> res = ejecutarConsultaWindows(
                "Get-CimInstance Win32_BaseBoard | ForEach-Object { ($_.Manufacturer + ' ' + $_.Product).Trim() }");
        return res.isEmpty() ? NO_DISPONIBLE : validarDatoFabrica(res.get(0));
    }

    private String obtenerSerialPlaca() {
        List<String> res = ejecutarConsultaWindows("(Get-CimInstance Win32_BaseBoard).SerialNumber");
        return res.isEmpty() ? NO_DISPONIBLE : validarDatoFabrica(res.get(0));
    }

    private String obtenerUuidSistema() {
        List<String> res = ejecutarConsultaWindows("(Get-CimInstance Win32_ComputerSystemProduct).UUID");
        return res.isEmpty() ? NO_DISPONIBLE : validarDatoFabrica(res.get(0));
    }

    private String obtenerProcesador() {
        List<String> res = ejecutarConsultaWindows(
                "(Get-CimInstance Win32_Processor | Select-Object -First 1).Name");
        return res.isEmpty() ? NO_DISPONIBLE : res.get(0).replaceAll("\\s+", " ");
    }

    private String obtenerMemoriaRam() {
        String cmd = "$m = Get-CimInstance Win32_PhysicalMemory; "
                + "$gb = [math]::Round(($m | Measure-Object Capacity -Sum).Sum / 1GB); "
                + "$c = ($m | Measure-Object).Count; "
                + "$v = ($m | Select-Object -First 1).Speed; "
                + "$t = ($m | Select-Object -First 1).SMBIOSMemoryType; "
                + "$d = if($t -eq 34){'DDR5'}elseif($t -eq 26){'DDR4'}elseif($t -eq 24){'DDR3'}else{'RAM'}; "
                + "'' + $gb + ' GB ' + $d + ' (' + $c + ' modulos @ ' + $v + ' MHz)'";
        List<String> res = ejecutarConsultaWindows(cmd);
        return res.isEmpty() ? NO_DISPONIBLE : res.get(0);
    }

    private List<String> obtenerDiscosAlmacenamiento() {
        String cmd = "$d = Get-PhysicalDisk -ErrorAction SilentlyContinue; "
                + "if (-not $d) { Get-CimInstance Win32_DiskDrive | ForEach-Object { $_.Model + ' (' + [math]::Round($_.Size/1GB) + ' GB)' } } "
                + "else { $d | ForEach-Object { $_.FriendlyName + ' - ' + [math]::Round($_.Size/1GB) + ' GB ' + $_.MediaType + ' (' + $_.BusType + ')' } }";
        List<String> res = ejecutarConsultaWindows(cmd);
        if (res.isEmpty()) {
            res.add(NO_DISPONIBLE);
        }
        return res;
    }

    private String obtenerSistemaOperativo() {
        List<String> res = ejecutarConsultaWindows(
                "Get-CimInstance Win32_OperatingSystem | ForEach-Object { $_.Caption + ' (' + $_.OSArchitecture + ')' }");
        return res.isEmpty() ? System.getProperty("os.name", NO_DISPONIBLE) : res.get(0);
    }

    private String obtenerNombreEquipo() {
        try {
            return InetAddress.getLocalHost().getHostName();
        } catch (Exception ex) {
            return NO_DISPONIBLE;
        }
    }

    private String[] obtenerIpYMacActiva() {
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            while (interfaces != null && interfaces.hasMoreElements()) {
                NetworkInterface ni = interfaces.nextElement();
                if (!ni.isUp() || ni.isLoopback() || ni.isVirtual()) {
                    continue;
                }
                byte[] macBytes = ni.getHardwareAddress();
                if (macBytes == null || macBytes.length == 0) {
                    continue;
                }
                Enumeration<InetAddress> direcciones = ni.getInetAddresses();
                while (direcciones.hasMoreElements()) {
                    InetAddress addr = direcciones.nextElement();
                    if (addr instanceof Inet4Address && !addr.isLoopbackAddress()) {
                        StringBuilder mac = new StringBuilder();
                        for (int i = 0; i < macBytes.length; i++) {
                            mac.append(String.format("%02X%s", macBytes[i], (i < macBytes.length - 1) ? ":" : ""));
                        }
                        return new String[] { addr.getHostAddress(), mac.toString() };
                    }
                }
            }
        } catch (Exception ignored) {
            // Retorna NO DISPONIBLE si falla lectura de red
        }
        return new String[] { NO_DISPONIBLE, NO_DISPONIBLE };
    }
}
