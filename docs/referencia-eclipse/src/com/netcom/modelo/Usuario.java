package com.netcom.modelo;

public class Usuario {

    private int idUsuario;
    private String cedula;
    private String nombresApellidos;
    private String usuarioRed;
    private String correoInstitucional;
    private String sede;
    private String area;
    private String cargo;
    private String jefeInmediato;
    private String rolSistema;
    private String estado; // Activo / Inactivo
    private String claveHash;

    public Usuario() {
    }

    public Usuario(String cedula, String nombresApellidos, String usuarioRed, String correoInstitucional,
            String sede, String area, String cargo, String jefeInmediato, String rolSistema, String estado) {
        this.cedula = cedula;
        this.nombresApellidos = nombresApellidos;
        this.usuarioRed = usuarioRed;
        this.correoInstitucional = correoInstitucional;
        this.sede = sede;
        this.area = area;
        this.cargo = cargo;
        this.jefeInmediato = jefeInmediato;
        this.rolSistema = rolSistema;
        this.estado = estado;
    }

    public int getIdUsuario() { return idUsuario; }
    public void setIdUsuario(int idUsuario) { this.idUsuario = idUsuario; }

    public String getCedula() { return cedula; }
    public void setCedula(String cedula) { this.cedula = cedula; }

    public String getNombresApellidos() { return nombresApellidos; }
    public void setNombresApellidos(String nombresApellidos) { this.nombresApellidos = nombresApellidos; }

    public String getUsuarioRed() { return usuarioRed; }
    public void setUsuarioRed(String usuarioRed) { this.usuarioRed = usuarioRed; }

    public String getCorreoInstitucional() { return correoInstitucional; }
    public void setCorreoInstitucional(String correoInstitucional) { this.correoInstitucional = correoInstitucional; }

    public String getSede() { return sede; }
    public void setSede(String sede) { this.sede = sede; }

    public String getArea() { return area; }
    public void setArea(String area) { this.area = area; }

    public String getCargo() { return cargo; }
    public void setCargo(String cargo) { this.cargo = cargo; }

    public String getJefeInmediato() { return jefeInmediato; }
    public void setJefeInmediato(String jefeInmediato) { this.jefeInmediato = jefeInmediato; }

    public String getRolSistema() { return rolSistema; }
    public void setRolSistema(String rolSistema) { this.rolSistema = rolSistema; }

    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }

    public String getClaveHash() { return claveHash; }
    public void setClaveHash(String claveHash) { this.claveHash = claveHash; }
}