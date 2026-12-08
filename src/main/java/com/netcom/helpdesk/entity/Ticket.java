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
@Table(name = "tickets")
public class Ticket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "codigo_ticket", nullable = false, unique = true, length = 20)
    private String codigoTicket;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "solicitante_id", nullable = false)
    private Usuario solicitante;

    @ManyToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "tecnico_asignado_id", nullable = true)
    private Usuario tecnicoAsignado;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sede_id", nullable = false)
    private Sede sede;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "area_id", nullable = false)
    private Area area;

    @ManyToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "equipo_id", nullable = true)
    private Equipo equipo;

    @Column(name = "categoria", nullable = false, length = 80)
    private String categoria;

    @Enumerated(EnumType.STRING)
    @Column(
        name = "prioridad_sugerida",
        nullable = false,
        columnDefinition = "ENUM('BAJA','MEDIA','ALTA','CRITICA')"
    )
    private PrioridadTicket prioridadSugerida;

    @Enumerated(EnumType.STRING)
    @Column(
        name = "prioridad_aprobada",
        nullable = false,
        columnDefinition = "ENUM('BAJA','MEDIA','ALTA','CRITICA')"
    )
    private PrioridadTicket prioridadAprobada;

    @Column(name = "motivo_cambio_prioridad", length = 300)
    private String motivoCambioPrioridad;

    @Column(name = "asunto", nullable = false, length = 180)
    private String asunto;

    @Column(name = "descripcion", nullable = false, columnDefinition = "TEXT")
    private String descripcion;

    @Enumerated(EnumType.STRING)
    @Column(
        name = "estado",
        nullable = false,
        columnDefinition = "ENUM('ABIERTO','EN_PROCESO','PENDIENTE_INFORMACION','RESUELTO','REABIERTO','ANULADO')"
    )
    private EstadoTicket estado = EstadoTicket.ABIERTO;

    @Column(name = "solucion_aplicada", columnDefinition = "TEXT")
    private String solucionAplicada;

    @Column(name = "motivo_anulacion", length = 300)
    private String motivoAnulacion;

    @Column(name = "alerta_sla_75_enviada", nullable = false)
    private Boolean alertaSla75Enviada = Boolean.FALSE;

    @Column(name = "alerta_sla_100_enviada", nullable = false)
    private Boolean alertaSla100Enviada = Boolean.FALSE;

    @Column(name = "fecha_creacion", nullable = false, updatable = false)
    private LocalDateTime fechaCreacion;

    @Column(name = "fecha_asignacion")
    private LocalDateTime fechaAsignacion;

    @Column(name = "fecha_primera_respuesta")
    private LocalDateTime fechaPrimeraRespuesta;

    @Column(name = "fecha_resolucion")
    private LocalDateTime fechaResolucion;

    @Column(name = "fecha_limite_sla")
    private LocalDateTime fechaLimiteSla;

    @Column(name = "actualizado_en", nullable = false)
    private LocalDateTime actualizadoEn;

    public Ticket() {
    }

    @PrePersist
    protected void onCreate() {
        LocalDateTime ahora = LocalDateTime.now();
        if (this.estado == null) {
            this.estado = EstadoTicket.ABIERTO;
        }
        if (this.alertaSla75Enviada == null) {
            this.alertaSla75Enviada = Boolean.FALSE;
        }
        if (this.alertaSla100Enviada == null) {
            this.alertaSla100Enviada = Boolean.FALSE;
        }
        if (this.fechaCreacion == null) {
            this.fechaCreacion = ahora;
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

    public String getCodigoTicket() {
        return codigoTicket;
    }

    public void setCodigoTicket(String codigoTicket) {
        this.codigoTicket = codigoTicket;
    }

    public Usuario getSolicitante() {
        return solicitante;
    }

    public void setSolicitante(Usuario solicitante) {
        this.solicitante = solicitante;
    }

    public Usuario getTecnicoAsignado() {
        return tecnicoAsignado;
    }

    public void setTecnicoAsignado(Usuario tecnicoAsignado) {
        this.tecnicoAsignado = tecnicoAsignado;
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

    public Equipo getEquipo() {
        return equipo;
    }

    public void setEquipo(Equipo equipo) {
        this.equipo = equipo;
    }

    public String getCategoria() {
        return categoria;
    }

    public void setCategoria(String categoria) {
        this.categoria = categoria;
    }

    public PrioridadTicket getPrioridadSugerida() {
        return prioridadSugerida;
    }

    public void setPrioridadSugerida(PrioridadTicket prioridadSugerida) {
        this.prioridadSugerida = prioridadSugerida;
    }

    public PrioridadTicket getPrioridadAprobada() {
        return prioridadAprobada;
    }

    public void setPrioridadAprobada(PrioridadTicket prioridadAprobada) {
        this.prioridadAprobada = prioridadAprobada;
    }

    public String getMotivoCambioPrioridad() {
        return motivoCambioPrioridad;
    }

    public void setMotivoCambioPrioridad(String motivoCambioPrioridad) {
        this.motivoCambioPrioridad = motivoCambioPrioridad;
    }

    public String getAsunto() {
        return asunto;
    }

    public void setAsunto(String asunto) {
        this.asunto = asunto;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public EstadoTicket getEstado() {
        return estado;
    }

    public void setEstado(EstadoTicket estado) {
        this.estado = estado;
    }

    public String getSolucionAplicada() {
        return solucionAplicada;
    }

    public void setSolucionAplicada(String solucionAplicada) {
        this.solucionAplicada = solucionAplicada;
    }

    public String getMotivoAnulacion() {
        return motivoAnulacion;
    }

    public void setMotivoAnulacion(String motivoAnulacion) {
        this.motivoAnulacion = motivoAnulacion;
    }

    public Boolean getAlertaSla75Enviada() {
        return alertaSla75Enviada;
    }

    public void setAlertaSla75Enviada(Boolean alertaSla75Enviada) {
        this.alertaSla75Enviada = alertaSla75Enviada;
    }

    public Boolean getAlertaSla100Enviada() {
        return alertaSla100Enviada;
    }

    public void setAlertaSla100Enviada(Boolean alertaSla100Enviada) {
        this.alertaSla100Enviada = alertaSla100Enviada;
    }

    public LocalDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(LocalDateTime fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }

    public LocalDateTime getFechaAsignacion() {
        return fechaAsignacion;
    }

    public void setFechaAsignacion(LocalDateTime fechaAsignacion) {
        this.fechaAsignacion = fechaAsignacion;
    }

    public LocalDateTime getFechaPrimeraRespuesta() {
        return fechaPrimeraRespuesta;
    }

    public void setFechaPrimeraRespuesta(LocalDateTime fechaPrimeraRespuesta) {
        this.fechaPrimeraRespuesta = fechaPrimeraRespuesta;
    }

    public LocalDateTime getFechaResolucion() {
        return fechaResolucion;
    }

    public void setFechaResolucion(LocalDateTime fechaResolucion) {
        this.fechaResolucion = fechaResolucion;
    }

    public LocalDateTime getFechaLimiteSla() {
        return fechaLimiteSla;
    }

    public void setFechaLimiteSla(LocalDateTime fechaLimiteSla) {
        this.fechaLimiteSla = fechaLimiteSla;
    }

    public LocalDateTime getActualizadoEn() {
        return actualizadoEn;
    }

    public void setActualizadoEn(LocalDateTime actualizadoEn) {
        this.actualizadoEn = actualizadoEn;
    }
}
