package com.netcom.modelo;

public class Ticket {

    private String codigoTicket;
    private String fechaCreacion;
    private String solicitante;
    private String sede;
    private String area;
    private String categoria;
    private String prioridadSugerida;
    private String prioridadAprobada;
    private String asunto;
    private String descripcion;
    private String estado;
    private String asignadoA;
    private String codigoEquipo;
    private String rutaEvidencia;
    private long pesoEvidenciaBytes;

    public Ticket() {
    }

    public String getCodigoTicket() { return codigoTicket; }
    public void setCodigoTicket(String codigoTicket) { this.codigoTicket = codigoTicket; }

    public String getFechaCreacion() { return fechaCreacion; }
    public void setFechaCreacion(String fechaCreacion) { this.fechaCreacion = fechaCreacion; }

    public String getSolicitante() { return solicitante; }
    public void setSolicitante(String solicitante) { this.solicitante = solicitante; }

    public String getSede() { return sede; }
    public void setSede(String sede) { this.sede = sede; }

    public String getArea() { return area; }
    public void setArea(String area) { this.area = area; }

    public String getCategoria() { return categoria; }
    public void setCategoria(String categoria) { this.categoria = categoria; }

    public String getPrioridadSugerida() { return prioridadSugerida; }
    public void setPrioridadSugerida(String prioridadSugerida) { this.prioridadSugerida = prioridadSugerida; }

    public String getPrioridadAprobada() { return prioridadAprobada; }
    public void setPrioridadAprobada(String prioridadAprobada) { this.prioridadAprobada = prioridadAprobada; }

    public String getAsunto() { return asunto; }
    public void setAsunto(String asunto) { this.asunto = asunto; }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }

    public String getAsignadoA() { return asignadoA; }
    public void setAsignadoA(String asignadoA) { this.asignadoA = asignadoA; }

    public String getCodigoEquipo() { return codigoEquipo; }
    public void setCodigoEquipo(String codigoEquipo) { this.codigoEquipo = codigoEquipo; }

    public String getRutaEvidencia() { return rutaEvidencia; }
    public void setRutaEvidencia(String rutaEvidencia) { this.rutaEvidencia = rutaEvidencia; }

    public long getPesoEvidenciaBytes() { return pesoEvidenciaBytes; }
    public void setPesoEvidenciaBytes(long pesoEvidenciaBytes) { this.pesoEvidenciaBytes = pesoEvidenciaBytes; }
}