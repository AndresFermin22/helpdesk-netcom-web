package com.netcom.helpdesk.dto;

import com.netcom.helpdesk.entity.EstadoUsuario;
import com.netcom.helpdesk.entity.RolUsuario;

public record PerfilUsuarioDto(
        String nombresApellidos,
        String iniciales,
        boolean tieneFotoPerfil,
        String cedula,
        String usuarioRed,
        String correoInstitucional,
        String sedeNombre,
        String areaNombre,
        String cargo,
        String jefeInmediato,
        RolUsuario rol,
        EstadoUsuario estado,
        long propiosTotal,
        long propiosAbiertos,
        long propiosEnProceso,
        long propiosResueltos,
        long asignadosTotal,
        long asignadosEnProceso,
        long asignadosResueltos
) {

    public String getRolEtiqueta() {
        return switch (rol) {
            case ADMINISTRADOR_TI -> "Administrador de TI";
            case INGENIERO_SOPORTE -> "Ingeniero de Soporte";
            case USUARIO_ESTANDAR -> "Usuario Solicitante";
        };
    }

    public boolean isEsPersonalTi() {
        return rol == RolUsuario.ADMINISTRADOR_TI || rol == RolUsuario.INGENIERO_SOPORTE;
    }
}
