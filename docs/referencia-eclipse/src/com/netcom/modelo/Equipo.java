package com.netcom.modelo;

public class Equipo {

    private int idActivo;
    private String codigoActivo; // Ej: PC-URG-01
    private String hostname;
    private String serialPlaca;
    private String uuidSistema;
    private String placaBase;
    private String procesador;
    private String memoriaRam;
    private String discos;
    private String sistemaOperativo;
    private String ipMac;
    private String sede;
    private String area;
    private String estadoSincronizacion; // Sincronizado al día, Sin comunicación, etc.
    private String ultimaAuditoria;

    public Equipo() {
    }

    public int getIdActivo() { return idActivo; }
    public void setIdActivo(int idActivo) { this.idActivo = idActivo; }

    public String getCodigoActivo() { return codigoActivo; }
    public void setCodigoActivo(String codigoActivo) { this.codigoActivo = codigoActivo; }

    public String getHostname() { return hostname; }
    public void setHostname(String hostname) { this.hostname = hostname; }

    public String getSerialPlaca() { return serialPlaca; }
    public void setSerialPlaca(String serialPlaca) { this.serialPlaca = serialPlaca; }

    public String getUuidSistema() { return uuidSistema; }
    public void setUuidSistema(String uuidSistema) { this.uuidSistema = uuidSistema; }

    public String getPlacaBase() { return placaBase; }
    public void setPlacaBase(String placaBase) { this.placaBase = placaBase; }

    public String getProcesador() { return procesador; }
    public void setProcesador(String procesador) { this.procesador = procesador; }

    public String getMemoriaRam() { return memoriaRam; }
    public void setMemoriaRam(String memoriaRam) { this.memoriaRam = memoriaRam; }

    public String getDiscos() { return discos; }
    public void setDiscos(String discos) { this.discos = discos; }

    public String getSistemaOperativo() { return sistemaOperativo; }
    public void setSistemaOperativo(String sistemaOperativo) { this.sistemaOperativo = sistemaOperativo; }

    public String getIpMac() { return ipMac; }
    public void setIpMac(String ipMac) { this.ipMac = ipMac; }

    public String getSede() { return sede; }
    public void setSede(String sede) { this.sede = sede; }

    public String getArea() { return area; }
    public void setArea(String area) { this.area = area; }

    public String getEstadoSincronizacion() { return estadoSincronizacion; }
    public void setEstadoSincronizacion(String estadoSincronizacion) { this.estadoSincronizacion = estadoSincronizacion; }

    public String getUltimaAuditoria() { return ultimaAuditoria; }
    public void setUltimaAuditoria(String ultimaAuditoria) { this.ultimaAuditoria = ultimaAuditoria; }
}