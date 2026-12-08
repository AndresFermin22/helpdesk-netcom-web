package com.netcom.helpdesk.dto;

import java.util.List;

public record AgenteCatalogosResponseDto(
        List<SedeCatalogoDto> sedes
) {

    public record SedeCatalogoDto(
            Long id,
            String nombre,
            List<AreaCatalogoDto> areas
    ) {
    }

    public record AreaCatalogoDto(
            Long id,
            String nombre
    ) {
    }
}
