package com.netcom.helpdesk.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "equipos")
public class Equipo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "codigo_activo", nullable = false, unique = true, length = 30)
    private String codigoActivo;

    @Column(name = "hostname", nullable = false, length = 100)
    private String hostname;

    @Column(name = "serial_placa", length = 120)
    private String serialPlaca;

    @Column(name = "uuid_sistema", nullable = false, unique = true, length = 120)
    private String uuidSistema;

    @Column(name = "placa_base", length = 150)
    private String placaBase;

    @Column(name = "procesador", length = 180)
    private String procesador;

    @Column(name = "memoria_ram", length = 120)
    private String memoriaRam;

    @Column(name = "almacenamiento", columnDefinition = "TEXT")
    private String almacenamiento;

    @Column(name = "sistema_operativo", length = 150)
    private String sistemaOperativo;

    @Column(name = "direccion_ip", length = 45)
    private String direccionIp;

    @Column(name = "direccion_mac", length = 40)
    private String direccionMac;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sede_id", nullable = false)
    private Sede sede;

    @ManyToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "area_id", nullable = true)
    private Area area;

    @Enumerated(EnumType.STRING)
    @Column(
        name = "estado_sincronizacion",
        nullable = false,
        columnDefinition = "ENUM('SINCRONIZADO_AL_DIA','AUDITORIA_PENDIENTE','SIN_COMUNICACION','AUDITORIA_CON_ERROR','INTERRUPCION_REPORTADA')"
    )
    private EstadoSincronizacion estadoSincronizacion = EstadoSincronizacion.AUDITORIA_PENDIENTE;

    @Column(name = "ultima_auditoria")
    private LocalDateTime ultimaAuditoria;

    @Column(name = "creado_en", nullable = false, updatable = false)
    private LocalDateTime creadoEn;

    @Column(name = "actualizado_en", nullable = false)
    private LocalDateTime actualizadoEn;

    public Equipo() {
    }

    @PrePersist
    protected void onCreate() {
        LocalDateTime ahora = LocalDateTime.now();
        if (this.estadoSincronizacion == null) {
            this.estadoSincronizacion = EstadoSincronizacion.AUDITORIA_PENDIENTE;
        }
        if (this.creadoEn == null) {
            this.creadoEn = ahora;
        }
        this.actualizadoEn = ahora;
    }

    @PreUpdate
    protected void onUpdate() {
        this.actualizadoEn = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCodigoActivo() {
        return codigoActivo;
    }

    public void setCodigoActivo(String codigoActivo) {
        this.codigoActivo = codigoActivo;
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

    public String getUuidSistema() {
        return uuidSistema;
    }

    public void setUuidSistema(String uuidSistema) {
        this.uuidSistema = uuidSistema;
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

    public Sede getSede() {
        return sede;
    }

    public void setSede(Sede sede) {
        this.sede = sede;
    }

    public Area getArea() {
        return area;
    }

    public void setArea(Area area) {
        this.area = area;
    }

    public EstadoSincronizacion getEstadoSincronizacion() {
        return estadoSincronizacion;
    }

    public void setEstadoSincronizacion(EstadoSincronizacion estadoSincronizacion) {
        this.estadoSincronizacion = estadoSincronizacion;
    }

    public LocalDateTime getUltimaAuditoria() {
        return ultimaAuditoria;
    }

    public void setUltimaAuditoria(LocalDateTime ultimaAuditoria) {
        this.ultimaAuditoria = ultimaAuditoria;
    }

    public LocalDateTime getCreadoEn() {
        return creadoEn;
    }

    public void setCreadoEn(LocalDateTime creadoEn) {
        this.creadoEn = creadoEn;
    }

    public LocalDateTime getActualizadoEn() {
        return actualizadoEn;
    }

    public void setActualizadoEn(LocalDateTime actualizadoEn) {
        this.actualizadoEn = actualizadoEn;
    }
}
