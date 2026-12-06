package com.netcom.helpdesk.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "parametros_sla")
public class ParametroSla {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(
        name = "prioridad",
        nullable = false,
        unique = true,
        columnDefinition = "ENUM('BAJA','MEDIA','ALTA','CRITICA')"
    )
    private PrioridadTicket prioridad;

    @Column(name = "minutos_respuesta", nullable = false)
    private Integer minutosRespuesta;

    @Column(name = "minutos_resolucion", nullable = false)
    private Integer minutosResolucion;

    @Column(name = "porcentaje_alerta_temprana", nullable = false)
    private Integer porcentajeAlertaTemprana = 75;

    @Column(name = "actualizado_en", nullable = false)
    private LocalDateTime actualizadoEn;

    public ParametroSla() {
    }

    @PrePersist
    protected void onCreate() {
        if (this.porcentajeAlertaTemprana == null) {
            this.porcentajeAlertaTemprana = 75;
        }
        this.actualizadoEn = LocalDateTime.now();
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

    public PrioridadTicket getPrioridad() {
        return prioridad;
    }

    public void setPrioridad(PrioridadTicket prioridad) {
        this.prioridad = prioridad;
    }

    public Integer getMinutosRespuesta() {
        return minutosRespuesta;
    }

    public void setMinutosRespuesta(Integer minutosRespuesta) {
        this.minutosRespuesta = minutosRespuesta;
    }

    public Integer getMinutosResolucion() {
        return minutosResolucion;
    }

    public void setMinutosResolucion(Integer minutosResolucion) {
        this.minutosResolucion = minutosResolucion;
    }

    public Integer getPorcentajeAlertaTemprana() {
        return porcentajeAlertaTemprana;
    }

    public void setPorcentajeAlertaTemprana(Integer porcentajeAlertaTemprana) {
        this.porcentajeAlertaTemprana = porcentajeAlertaTemprana;
    }

    public LocalDateTime getActualizadoEn() {
        return actualizadoEn;
    }

    public void setActualizadoEn(LocalDateTime actualizadoEn) {
        this.actualizadoEn = actualizadoEn;
    }
}
