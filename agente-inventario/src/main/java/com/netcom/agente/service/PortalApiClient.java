package com.netcom.agente.service;

import com.netcom.agente.model.CatalogosRemotos.AreaItem;
import com.netcom.agente.model.CatalogosRemotos.SedeItem;
import com.netcom.agente.model.DatosHardware;
import com.netcom.agente.util.JsonUtil;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Cliente HTTP REST con autenticación Basic Auth hacia /api/agente/** del portal NETCOM.
 */
public class PortalApiClient {

    private final HttpClient httpClient;

    public PortalApiClient() {
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    public record RespuestaSincronizacion(
            String codigoActivo,
            String accion,
            int cambiosDetectados,
            String ultimaAuditoria,
            String mensaje
    ) {
    }

    @SuppressWarnings("unchecked")
    public List<SedeItem> cargarCatalogos(String baseUrl, String usuario, String clave) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(limpiarUrl(baseUrl) + "/api/agente/catalogos"))
                .timeout(Duration.ofSeconds(15))
                .header("Authorization", construirBasicAuth(usuario, clave))
                .header("Accept", "application/json")
                .GET()
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        validarCodigoHttp(response);

        Map<String, Object> root = JsonUtil.parseObject(response.body());
        List<Object> sedesRaw = (List<Object>) root.get("sedes");
        List<SedeItem> sedes = new ArrayList<>();

        if (sedesRaw != null) {
            for (Object itemObj : sedesRaw) {
                Map<String, Object> sedeMap = (Map<String, Object>) itemObj;
                long sedeId = ((Number) sedeMap.get("id")).longValue();
                String sedeNombre = String.valueOf(sedeMap.get("nombre"));
                List<AreaItem> areas = new ArrayList<>();
                List<Object> areasRaw = (List<Object>) sedeMap.get("areas");
                if (areasRaw != null) {
                    for (Object areaObj : areasRaw) {
                        Map<String, Object> areaMap = (Map<String, Object>) areaObj;
                        long areaId = ((Number) areaMap.get("id")).longValue();
                        String areaNombre = String.valueOf(areaMap.get("nombre"));
                        areas.add(new AreaItem(areaId, areaNombre));
                    }
                }
                sedes.add(new SedeItem(sedeId, sedeNombre, areas));
            }
        }
        return sedes;
    }

    public RespuestaSincronizacion sincronizarEquipo(
            String baseUrl,
            String usuario,
            String clave,
            DatosHardware hw,
            long sedeId,
            Long areaId) throws IOException, InterruptedException {

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("uuidSistema", hw.uuidSistema());
        payload.put("hostname", hw.hostname());
        payload.put("serialPlaca", hw.serialPlaca());
        payload.put("placaBase", hw.placaBase());
        payload.put("procesador", hw.procesador());
        payload.put("memoriaRam", hw.memoriaRam());
        payload.put("almacenamiento", hw.almacenamiento());
        payload.put("sistemaOperativo", hw.sistemaOperativo());
        payload.put("direccionIp", hw.direccionIp());
        payload.put("direccionMac", hw.direccionMac());
        payload.put("sedeId", sedeId);
        if (areaId != null) {
            payload.put("areaId", areaId);
        }

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(limpiarUrl(baseUrl) + "/api/agente/sincronizar"))
                .timeout(Duration.ofSeconds(20))
                .header("Authorization", construirBasicAuth(usuario, clave))
                .header("Content-Type", "application/json; charset=UTF-8")
                .header("Accept", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(JsonUtil.toJsonObject(payload), StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        validarCodigoHttp(response);

        Map<String, Object> json = JsonUtil.parseObject(response.body());
        String codigoActivo = String.valueOf(json.get("codigoActivo"));
        String accion = String.valueOf(json.get("accion"));
        int cambios = json.get("cambiosDetectados") instanceof Number n ? n.intValue() : 0;
        String ultimaAuditoria = json.get("ultimaAuditoria") != null ? String.valueOf(json.get("ultimaAuditoria")) : "";
        String mensaje = json.get("mensaje") != null ? String.valueOf(json.get("mensaje")) : "Sincronización completada.";

        return new RespuestaSincronizacion(codigoActivo, accion, cambios, ultimaAuditoria, mensaje);
    }

    public String reportarEstado(
            String baseUrl,
            String usuario,
            String clave,
            String uuidSistema,
            String estado,
            String detalle) throws IOException, InterruptedException {

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("uuidSistema", uuidSistema);
        payload.put("estado", estado);
        payload.put("detalle", detalle);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(limpiarUrl(baseUrl) + "/api/agente/estado"))
                .timeout(Duration.ofSeconds(15))
                .header("Authorization", construirBasicAuth(usuario, clave))
                .header("Content-Type", "application/json; charset=UTF-8")
                .header("Accept", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(JsonUtil.toJsonObject(payload), StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        validarCodigoHttp(response);

        Map<String, Object> json = JsonUtil.parseObject(response.body());
        return json.get("mensaje") != null ? String.valueOf(json.get("mensaje")) : "Estado reportado correctamente.";
    }

    private void validarCodigoHttp(HttpResponse<String> response) throws IOException {
        int code = response.statusCode();
        if (code >= 200 && code < 300) {
            return;
        }
        if (code == 401) {
            throw new IOException("Credenciales inválidas o usuario inactivo/bloqueado (HTTP 401).");
        }
        if (code == 403) {
            throw new IOException("Acceso denegado (HTTP 403): se requiere rol Ingeniero de Soporte o Administrador de TI.");
        }
        String detalle = "";
        try {
            Map<String, Object> err = JsonUtil.parseObject(response.body());
            if (err.get("error") != null) {
                detalle = ": " + err.get("error");
            }
        } catch (Exception ignored) {
            // Cuerpo no JSON
        }
        throw new IOException("El servidor respondió con error HTTP " + code + detalle);
    }

    private String construirBasicAuth(String usuario, String clave) {
        String token = (usuario == null ? "" : usuario.trim()) + ":" + (clave == null ? "" : clave);
        String encoded = Base64.getEncoder().encodeToString(token.getBytes(StandardCharsets.UTF_8));
        return "Basic " + encoded;
    }

    private String limpiarUrl(String baseUrl) {
        String limpia = (baseUrl == null ? "" : baseUrl.trim());
        while (limpia.endsWith("/")) {
            limpia = limpia.substring(0, limpia.length() - 1);
        }
        return limpia;
    }
}
