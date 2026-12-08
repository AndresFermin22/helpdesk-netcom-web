package com.netcom.helpdesk.dto;

import com.netcom.helpdesk.entity.EstadoSincronizacion;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class AgenteEstadoRequestDto {

    @NotBlank(message = "El UUID del sistema es obligatorio.")
    @Size(max = 120, message = "El UUID no debe superar 120 caracteres.")
    private String uuidSistema;

    @NotNull(message = "Debe indicar el estado reportado por el agente.")
    private EstadoSincronizacion estado;

    @Size(max = 500, message = "El detalle no debe superar 500 caracteres.")
    private String detalle;

    public AgenteEstadoRequestDto() {
    }

    public String getUuidSistema() {
        return uuidSistema;
    }

    public void setUuidSistema(String uuidSistema) {
        this.uuidSistema = uuidSistema;
    }

    public EstadoSincronizacion getEstado() {
        return estado;
    }

    public void setEstado(EstadoSincronizacion estado) {
        this.estado = estado;
    }

    public String getDetalle() {
        return detalle;
    }

    public void setDetalle(String detalle) {
        this.detalle = detalle;
    }
}
