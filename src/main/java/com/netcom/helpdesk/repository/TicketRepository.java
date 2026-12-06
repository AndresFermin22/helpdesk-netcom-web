package com.netcom.helpdesk.repository;

import com.netcom.helpdesk.entity.EstadoTicket;
import com.netcom.helpdesk.entity.PrioridadTicket;
import com.netcom.helpdesk.entity.Ticket;
import com.netcom.helpdesk.entity.Usuario;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TicketRepository extends JpaRepository<Ticket, Long> {

    boolean existsByCodigoTicket(String codigoTicket);

    @Query("SELECT COALESCE(MAX(t.id), 0) FROM Ticket t")
    Long obtenerUltimoId();

    @EntityGraph(attributePaths = {"solicitante", "tecnicoAsignado", "sede", "area", "equipo"})
    Optional<Ticket> findWithRelacionesById(Long id);

    long countByTecnicoAsignadoIdAndEstadoIn(Long tecnicoId, Collection<EstadoTicket> estados);

    long countByTecnicoAsignadoIdAndEstadoNot(Long tecnicoId, EstadoTicket estadoExcluido);

    long countBySolicitanteIdAndEstadoIn(Long solicitanteId, Collection<EstadoTicket> estados);

    long countBySolicitanteIdAndEstadoNot(Long solicitanteId, EstadoTicket estadoExcluido);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
        UPDATE Ticket t
           SET t.tecnicoAsignado = :tecnicoDestino,
               t.actualizadoEn = :ahora
         WHERE t.tecnicoAsignado.id = :tecnicoOrigenId
           AND t.estado IN :estadosActivos
        """)
    int reasignarTicketsActivos(
            @Param("tecnicoOrigenId") Long tecnicoOrigenId,
            @Param("tecnicoDestino") Usuario tecnicoDestino,
            @Param("estadosActivos") Collection<EstadoTicket> estadosActivos,
            @Param("ahora") LocalDateTime ahora
    );

    @Query("""
        SELECT t FROM Ticket t
        JOIN FETCH t.solicitante sol
        JOIN FETCH t.area a
        WHERE t.categoria = :categoria
          AND t.estado IN :estadosActivos
          AND t.fechaCreacion >= :desde
          AND (sol.id = :solicitanteId OR a.id = :areaId)
        ORDER BY t.fechaCreacion DESC
        """)
    List<Ticket> buscarCandidatosDuplicados(
            @Param("solicitanteId") Long solicitanteId,
            @Param("areaId") Long areaId,
            @Param("categoria") String categoria,
            @Param("estadosActivos") Collection<EstadoTicket> estadosActivos,
            @Param("desde") LocalDateTime desde
    );

    @Query("""
        SELECT t FROM Ticket t
        JOIN FETCH t.sede s
        JOIN FETCH t.area a
        LEFT JOIN FETCH t.tecnicoAsignado tec
        WHERE t.solicitante.id = :solicitanteId
          AND (:texto IS NULL
               OR LOWER(t.codigoTicket) LIKE LOWER(CONCAT('%', :texto, '%'))
               OR LOWER(t.asunto) LIKE LOWER(CONCAT('%', :texto, '%')))
          AND (:estado IS NULL OR t.estado = :estado)
          AND (:prioridad IS NULL OR t.prioridadAprobada = :prioridad)
        ORDER BY t.fechaCreacion DESC
        """)
    List<Ticket> buscarTicketsSolicitante(
            @Param("solicitanteId") Long solicitanteId,
            @Param("texto") String texto,
            @Param("estado") EstadoTicket estado,
            @Param("prioridad") PrioridadTicket prioridad
    );
}
