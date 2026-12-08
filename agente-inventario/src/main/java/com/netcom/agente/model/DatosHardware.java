package com.netcom.agente.model;

public record DatosHardware(
        String hostname,
        String uuidSistema,
        String serialPlaca,
        String placaBase,
        String procesador,
        String memoriaRam,
        String almacenamiento,
        String sistemaOperativo,
        String direccionIp,
        String direccionMac
) {
}
