package com.netcom.agente.model;

import java.util.List;

public final class CatalogosRemotos {

    private CatalogosRemotos() {
    }

    public record SedeItem(long id, String nombre, List<AreaItem> areas) {
        @Override
        public String toString() {
            return nombre;
        }
    }

    public record AreaItem(Long id, String nombre) {
        public static final AreaItem SIN_AREA = new AreaItem(null, "Sin área específica");

        @Override
        public String toString() {
            return nombre;
        }
    }
}
