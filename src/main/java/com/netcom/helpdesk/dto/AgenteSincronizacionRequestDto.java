package com.netcom.helpdesk.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class AgenteSincronizacionRequestDto {

    @NotBlank(message = "El UUID del sistema es obligatorio.")
    @Size(max = 120, message = "El UUID no debe superar 120 caracteres.")
    private String uuidSistema;

    @NotBlank(message = "El hostname del equipo es obligatorio.")
    @Size(max = 100, message = "El hostname no debe superar 100 caracteres.")
    private String hostname;

    @Size(max = 120, message = "El serial de placa no debe superar 120 caracteres.")
    private String serialPlaca;

    @Size(max = 150, message = "La placa base no debe superar 150 caracteres.")
    private String placaBase;

    @Size(max = 180, message = "El procesador no debe superar 180 caracteres.")
    private String procesador;

    @Size(max = 120, message = "La memoria RAM no debe superar 120 caracteres.")
    private String memoriaRam;

    private String almacenamiento;

    @Size(max = 150, message = "El sistema operativo no debe superar 150 caracteres.")
    private String sistemaOperativo;

    @Size(max = 45, message = "La dirección IP no debe superar 45 caracteres.")
    private String direccionIp;

    @Size(max = 40, message = "La dirección MAC no debe superar 40 caracteres.")
    private String direccionMac;

    @NotNull(message = "Debe indicar la sede institucional del equipo.")
    private Long sedeId;

    private Long areaId;

    public AgenteSincronizacionRequestDto() {
    }

    public String getUuidSistema() {
        return uuidSistema;
    }

    public void setUuidSistema(String uuidSistema) {
        this.uuidSistema = uuidSistema;
    }

    public String getHostname() {
        return hostname;
    }

    public void setHostname(String hostname) {
        this.hostname = hostname;
    }

    public String getSerialPlaca() {
        return serialPlaca;
    }

    public void setSerialPlaca(String serialPlaca) {
        this.serialPlaca = serialPlaca;
    }

    public String getPlacaBase() {
        return placaBase;
    }

    public void setPlacaBase(String placaBase) {
        this.placaBase = placaBase;
    }

    public String getProcesador() {
        return procesador;
    }

    public void setProcesador(String procesador) {
        this.procesador = procesador;
    }

    public String getMemoriaRam() {
        return memoriaRam;
    }

    public void setMemoriaRam(String memoriaRam) {
        this.memoriaRam = memoriaRam;
    }

    public String getAlmacenamiento() {
        return almacenamiento;
    }

    public void setAlmacenamiento(String almacenamiento) {
        this.almacenamiento = almacenamiento;
    }

    public String getSistemaOperativo() {
        return sistemaOperativo;
    }

    public void setSistemaOperativo(String sistemaOperativo) {
        this.sistemaOperativo = sistemaOperativo;
    }

    public String getDireccionIp() {
        return direccionIp;
    }

    public void setDireccionIp(String direccionIp) {
        this.direccionIp = direccionIp;
    }

    public String getDireccionMac() {
        return direccionMac;
    }

    public void setDireccionMac(String direccionMac) {
        this.direccionMac = direccionMac;
    }

    public Long getSedeId() {
        return sedeId;
    }

    public void setSedeId(Long sedeId) {
        this.sedeId = sedeId;
    }

    public Long getAreaId() {
        return areaId;
    }

    public void setAreaId(Long areaId) {
        this.areaId = areaId;
    }
}
