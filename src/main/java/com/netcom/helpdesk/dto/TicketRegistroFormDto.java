package com.netcom.helpdesk.dto;

import com.netcom.helpdesk.entity.PrioridadTicket;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class TicketRegistroFormDto {

    @NotBlank(message = "Debe seleccionar una categoría técnica.")
    @Size(max = 80, message = "La categoría no debe superar 80 caracteres.")
    private String categoria;

    @NotNull(message = "Debe seleccionar una prioridad sugerida.")
    private PrioridadTicket prioridadSugerida = PrioridadTicket.MEDIA;

    @NotBlank(message = "El asunto breve es obligatorio.")
    @Size(max = 180, message = "El asunto no debe superar 180 caracteres.")
    private String asunto;

    @NotBlank(message = "La descripción detallada del fallo es obligatoria.")
    private String descripcion;

    private boolean confirmarDuplicado = false;

    public TicketRegistroFormDto() {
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

    public boolean isConfirmarDuplicado() {
        return confirmarDuplicado;
    }

    public void setConfirmarDuplicado(boolean confirmarDuplicado) {
        this.confirmarDuplicado = confirmarDuplicado;
    }
}
