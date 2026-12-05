package com.netcom.modelo;

public class Comentario {

    private int idComentario;
    private String codigoTicket;
    private String autor;
    private String fechaHora;
    private String mensaje;
    private boolean esInterno; // true = solo TI (RF-35), false = nota pública

    public Comentario() {
    }

    public Comentario(String codigoTicket, String autor, String fechaHora, String mensaje, boolean esInterno) {
        this.codigoTicket = codigoTicket;
        this.autor = autor;
        this.fechaHora = fechaHora;
        this.mensaje = mensaje;
        this.esInterno = esInterno;
    }

    public int getIdComentario() { return idComentario; }
    public void setIdComentario(int idComentario) { this.idComentario = idComentario; }

    public String getCodigoTicket() { return codigoTicket; }
    public void setCodigoTicket(String codigoTicket) { this.codigoTicket = codigoTicket; }

    public String getAutor() { return autor; }
    public void setAutor(String autor) { this.autor = autor; }

    public String getFechaHora() { return fechaHora; }
    public void setFechaHora(String fechaHora) { this.fechaHora = fechaHora; }

    public String getMensaje() { return mensaje; }
    public void setMensaje(String mensaje) { this.mensaje = mensaje; }

    public boolean isEsInterno() { return esInterno; }
    public void setEsInterno(boolean esInterno) { this.esInterno = esInterno; }
}