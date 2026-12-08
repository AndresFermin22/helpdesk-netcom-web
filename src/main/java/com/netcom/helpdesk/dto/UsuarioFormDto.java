package com.netcom.helpdesk.dto;

import com.netcom.helpdesk.entity.RolUsuario;
import com.netcom.helpdesk.entity.Usuario;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class UsuarioFormDto {

    private Long id;

    @NotBlank(message = "Los nombres y apellidos son obligatorios.")
    @Size(max = 150, message = "Máximo 150 caracteres.")
    private String nombresApellidos;

    @NotBlank(message = "El número de cédula es obligatorio.")
    @Size(max = 20, message = "Máximo 20 caracteres.")
    private String cedula;

    @NotBlank(message = "El nombre de usuario de red es obligatorio.")
    @Size(max = 60, message = "Máximo 60 caracteres.")
    private String usuarioRed;

    @NotBlank(message = "El correo institucional es obligatorio.")
    @Email(message = "Ingrese un correo institucional válido.")
    @Size(max = 150, message = "Máximo 150 caracteres.")
    private String correoInstitucional;

    @NotNull(message = "Debe seleccionar una sede institucional.")
    private Long sedeId;

    @NotNull(message = "Debe seleccionar un área o departamento.")
    private Long areaId;

    @NotBlank(message = "El cargo institucional es obligatorio.")
    @Size(max = 100, message = "Máximo 100 caracteres.")
    private String cargo;

    @Size(max = 150, message = "Máximo 150 caracteres.")
    private String jefeInmediato;

    @NotNull(message = "Debe seleccionar un rol del sistema.")
    private RolUsuario rol;

    private String claveTemporal;

    public UsuarioFormDto() {
    }

    public static UsuarioFormDto desdeEntidad(Usuario usuario) {
        UsuarioFormDto dto = new UsuarioFormDto();
        dto.setId(usuario.getId());
        dto.setNombresApellidos(usuario.getNombresApellidos());
        dto.setCedula(usuario.getCedula());
        dto.setUsuarioRed(usuario.getUsuarioRed());
        dto.setCorreoInstitucional(usuario.getCorreoInstitucional());
        dto.setSedeId(usuario.getSede() != null ? usuario.getSede().getId() : null);
        dto.setAreaId(usuario.getArea() != null ? usuario.getArea().getId() : null);
        dto.setCargo(usuario.getCargo());
        dto.setJefeInmediato(usuario.getJefeInmediato());
        dto.setRol(usuario.getRol());
        return dto;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNombresApellidos() {
        return nombresApellidos;
    }

    public void setNombresApellidos(String nombresApellidos) {
        this.nombresApellidos = nombresApellidos;
    }

    public String getCedula() {
        return cedula;
    }

    public void setCedula(String cedula) {
        this.cedula = cedula;
    }

    public String getUsuarioRed() {
        return usuarioRed;
    }

    public void setUsuarioRed(String usuarioRed) {
        this.usuarioRed = usuarioRed;
    }

    public String getCorreoInstitucional() {
        return correoInstitucional;
    }

    public void setCorreoInstitucional(String correoInstitucional) {
        this.correoInstitucional = correoInstitucional;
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

    public String getCargo() {
        return cargo;
    }

    public void setCargo(String cargo) {
        this.cargo = cargo;
    }

    public String getJefeInmediato() {
        return jefeInmediato;
    }

    public void setJefeInmediato(String jefeInmediato) {
        this.jefeInmediato = jefeInmediato;
    }

    public RolUsuario getRol() {
        return rol;
    }

    public void setRol(RolUsuario rol) {
        this.rol = rol;
    }

    public String getClaveTemporal() {
        return claveTemporal;
    }

    public void setClaveTemporal(String claveTemporal) {
        this.claveTemporal = claveTemporal;
    }
}
