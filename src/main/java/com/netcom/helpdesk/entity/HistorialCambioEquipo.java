package com.netcom.helpdesk.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
@Table(name = "historial_cambios_equipo")
public class HistorialCambioEquipo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "equipo_id", nullable = false)
    private Equipo equipo;

    @Column(name = "componente", nullable = false, length = 60)
    private String componente;

    @Column(name = "valor_anterior", length = 255)
    private String valorAnterior;

    @Column(name = "valor_nuevo", length = 255)
    private String valorNuevo;

    @Column(name = "detectado_en", nullable = false, updatable = false)
    private LocalDateTime detectadoEn;

    public HistorialCambioEquipo() {
    }

    public HistorialCambioEquipo(Equipo equipo, String componente, String valorAnterior, String valorNuevo) {
        this.equipo = equipo;
        this.componente = componente;
        this.valorAnterior = valorAnterior;
        this.valorNuevo = valorNuevo;
    }

    @PrePersist
    protected void onCreate() {
        if (this.detectadoEn == null) {
            this.detectadoEn = LocalDateTime.now();
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Equipo getEquipo() {
        return equipo;
    }

    public void setEquipo(Equipo equipo) {
        this.equipo = equipo;
    }

    public String getComponente() {
        return componente;
    }

    public void setComponente(String componente) {
        this.componente = componente;
    }

    public String getValorAnterior() {
        return valorAnterior;
    }

    public void setValorAnterior(String valorAnterior) {
        this.valorAnterior = valorAnterior;
    }

    public String getValorNuevo() {
        return valorNuevo;
    }

    public void setValorNuevo(String valorNuevo) {
        this.valorNuevo = valorNuevo;
    }

    public LocalDateTime getDetectadoEn() {
        return detectadoEn;
    }

    public void setDetectadoEn(LocalDateTime detectadoEn) {
        this.detectadoEn = detectadoEn;
    }
}
