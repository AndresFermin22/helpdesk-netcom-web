package com.netcom.helpdesk.dto;

import java.util.ArrayList;
import java.util.List;

/**
 * Contenedor inmutable de paginación para listados del portal (RNF-05: hasta 100 registros por página).
 */
public record PaginaResultado<T>(
        List<T> contenido,
        int paginaActual,
        int tamanoPagina,
        int totalRegistros,
        int totalPaginas,
        int desdeRegistro,
        int hastaRegistro,
        boolean tieneAnterior,
        boolean tieneSiguiente,
        List<Integer> paginasVisibles
) {
    public static final int TAMANO_DEFECTO = 25;
    public static final int TAMANO_MAXIMO = 100;

    public static int normalizarTamano(Integer tamanoSolicitado) {
        if (tamanoSolicitado == null || tamanoSolicitado <= 0) {
            return TAMANO_DEFECTO;
        }
        return Math.min(tamanoSolicitado, TAMANO_MAXIMO);
    }

    public static <T> PaginaResultado<T> paginar(List<T> listaCompleta, Integer paginaSolicitada, Integer tamanoSolicitado) {
        List<T> fuente = listaCompleta != null ? listaCompleta : List.of();
        int tamano = normalizarTamano(tamanoSolicitado);
        int total = fuente.size();
        int totalPags = total == 0 ? 1 : (int) Math.ceil((double) total / tamano);

        int pag = (paginaSolicitada == null || paginaSolicitada < 1) ? 1 : Math.min(paginaSolicitada, totalPags);
        int inicio = (pag - 1) * tamano;
        int fin = Math.min(inicio + tamano, total);

        List<T> corte = total == 0 ? List.of() : fuente.subList(inicio, fin);
        int desde = total == 0 ? 0 : inicio + 1;
        int hasta = fin;

        int ventanaInicio = Math.max(1, pag - 2);
        int ventanaFin = Math.min(totalPags, ventanaInicio + 4);
        ventanaInicio = Math.max(1, ventanaFin - 4);
        List<Integer> visibles = new ArrayList<>();
        for (int i = ventanaInicio; i <= ventanaFin; i++) {
            visibles.add(i);
        }

        return new PaginaResultado<>(
                corte,
                pag,
                tamano,
                total,
                totalPags,
                desde,
                hasta,
                pag > 1,
                pag < totalPags,
                visibles
        );
    }
}
