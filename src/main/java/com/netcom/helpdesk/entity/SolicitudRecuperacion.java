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
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "solicitudes_recuperacion")
public class SolicitudRecuperacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "codigo_solicitud", nullable = false, unique = true, length = 20)
    private String codigoSolicitud;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Column(name = "usuario_red_reportado", nullable = false, length = 60)
    private String usuarioRedReportado;

    @Column(name = "cedula_reportada", nullable = false, length = 20)
    private String cedulaReportada;

    @Column(name = "area_reportada", nullable = false, length = 140)
    private String areaReportada;

    @Enumerated(EnumType.STRING)
    @Column(
        name = "estado",
        nullable = false,
        columnDefinition = "ENUM('PENDIENTE','ATENDIDA','RECHAZADA','EXPIRADA','USADA')"
    )
    private EstadoSolicitudRecuperacion estado = EstadoSolicitudRecuperacion.PENDIENTE;

    @Column(name = "codigo_temporal_hash", length = 255)
    private String codigoTemporalHash;

    @Column(name = "expira_en")
    private LocalDateTime expiraEn;

    @ManyToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "autorizado_por_id", nullable = true)
    private Usuario autorizadoPor;

    @Column(name = "creado_en", nullable = false, updatable = false)
    private LocalDateTime creadoEn;

    @Column(name = "procesado_en")
    private LocalDateTime procesadoEn;

    public SolicitudRecuperacion() {
    }

    @PrePersist
    protected void onCreate() {
        if (this.estado == null) {
            this.estado = EstadoSolicitudRecuperacion.PENDIENTE;
        }
        if (this.creadoEn == null) {
            this.creadoEn = LocalDateTime.now();
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCodigoSolicitud() {
        return codigoSolicitud;
    }

    public void setCodigoSolicitud(String codigoSolicitud) {
        this.codigoSolicitud = codigoSolicitud;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;
    }

    public String getUsuarioRedReportado() {
        return usuarioRedReportado;
    }

    public void setUsuarioRedReportado(String usuarioRedReportado) {
        this.usuarioRedReportado = usuarioRedReportado;
    }

    public String getCedulaReportada() {
        return cedulaReportada;
    }

    public void setCedulaReportada(String cedulaReportada) {
        this.cedulaReportada = cedulaReportada;
    }

    public String getAreaReportada() {
        return areaReportada;
    }

    public void setAreaReportada(String areaReportada) {
        this.areaReportada = areaReportada;
    }

    public EstadoSolicitudRecuperacion getEstado() {
        return estado;
    }

    public void setEstado(EstadoSolicitudRecuperacion estado) {
        this.estado = estado;
    }

    public String getCodigoTemporalHash() {
        return codigoTemporalHash;
    }

    public void setCodigoTemporalHash(String codigoTemporalHash) {
        this.codigoTemporalHash = codigoTemporalHash;
    }

    public LocalDateTime getExpiraEn() {
        return expiraEn;
    }

    public void setExpiraEn(LocalDateTime expiraEn) {
        this.expiraEn = expiraEn;
    }

    public Usuario getAutorizadoPor() {
        return autorizadoPor;
    }

    public void setAutorizadoPor(Usuario autorizadoPor) {
        this.autorizadoPor = autorizadoPor;
    }

    public LocalDateTime getCreadoEn() {
        return creadoEn;
    }

    public void setCreadoEn(LocalDateTime creadoEn) {
        this.creadoEn = creadoEn;
    }

    public LocalDateTime getProcesadoEn() {
        return procesadoEn;
    }

    public void setProcesadoEn(LocalDateTime procesadoEn) {
        this.procesadoEn = procesadoEn;
    }
}
