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

    @EntityGraph(attributePaths = {"solicitante", "sede", "area", "tecnicoAsignado"})
    List<Ticket> findByEquipoIdOrderByFechaCreacionDesc(Long equipoId);

    long countByTecnicoAsignadoIdAndEstadoIn(Long tecnicoId, Collection<EstadoTicket> estados);

    long countByTecnicoAsignadoIdAndEstadoNot(Long tecnicoId, EstadoTicket estadoExcluido);

    long countBySolicitanteIdAndEstadoIn(Long solicitanteId, Collection<EstadoTicket> estados);

    long countBySolicitanteIdAndEstadoNot(Long solicitanteId, EstadoTicket estadoExcluido);

    long countByEstadoNot(EstadoTicket estadoExcluido);

    long countByEstadoIn(Collection<EstadoTicket> estados);

    long countByEstadoInAndPrioridadAprobadaIn(
            Collection<EstadoTicket> estados,
            Collection<PrioridadTicket> prioridades
    );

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
          AND (:desde IS NULL OR t.fechaCreacion >= :desde)
          AND (:hasta IS NULL OR t.fechaCreacion <= :hasta)
        ORDER BY t.fechaCreacion DESC
        """)
    List<Ticket> buscarTicketsSolicitante(
            @Param("solicitanteId") Long solicitanteId,
            @Param("texto") String texto,
            @Param("estado") EstadoTicket estado,
            @Param("prioridad") PrioridadTicket prioridad,
            @Param("desde") LocalDateTime desde,
            @Param("hasta") LocalDateTime hasta
    );

    @Query("""
        SELECT t FROM Ticket t
        JOIN FETCH t.solicitante sol
        JOIN FETCH t.sede s
        JOIN FETCH t.area a
        LEFT JOIN FETCH t.tecnicoAsignado tec
        LEFT JOIN FETCH t.equipo eqp
        WHERE (:texto IS NULL
               OR LOWER(t.codigoTicket) LIKE LOWER(CONCAT('%', :texto, '%'))
               OR LOWER(t.asunto) LIKE LOWER(CONCAT('%', :texto, '%'))
               OR LOWER(sol.nombresApellidos) LIKE LOWER(CONCAT('%', :texto, '%'))
               OR LOWER(sol.usuarioRed) LIKE LOWER(CONCAT('%', :texto, '%'))
               OR LOWER(COALESCE(sol.cargo, '')) LIKE LOWER(CONCAT('%', :texto, '%'))
               OR LOWER(COALESCE(eqp.codigoActivo, '')) LIKE LOWER(CONCAT('%', :texto, '%')))
          AND (:estado IS NULL OR t.estado = :estado)
          AND (:mostrarAnulados = true OR t.estado <> :estadoAnulado)
          AND (:prioridad IS NULL OR t.prioridadAprobada = :prioridad)
          AND (:sedeId IS NULL OR s.id = :sedeId)
          AND (:areaId IS NULL OR a.id = :areaId)
          AND (:sinAsignar = false OR t.tecnicoAsignado IS NULL)
          AND (:tecnicoId IS NULL OR tec.id = :tecnicoId)
          AND (:categoria IS NULL OR t.categoria = :categoria)
          AND (:codigoEquipo IS NULL
               OR LOWER(COALESCE(eqp.codigoActivo, '')) LIKE LOWER(CONCAT('%', :codigoEquipo, '%')))
          AND (:desde IS NULL OR t.fechaCreacion >= :desde)
          AND (:hasta IS NULL OR t.fechaCreacion <= :hasta)
        ORDER BY
          CASE t.prioridadAprobada
            WHEN com.netcom.helpdesk.entity.PrioridadTicket.CRITICA THEN 1
            WHEN com.netcom.helpdesk.entity.PrioridadTicket.ALTA THEN 2
            WHEN com.netcom.helpdesk.entity.PrioridadTicket.MEDIA THEN 3
            ELSE 4
          END ASC,
          t.fechaCreacion DESC
        """)
    List<Ticket> buscarBandejaGlobal(
            @Param("texto") String texto,
            @Param("estado") EstadoTicket estado,
            @Param("mostrarAnulados") boolean mostrarAnulados,
            @Param("estadoAnulado") EstadoTicket estadoAnulado,
            @Param("prioridad") PrioridadTicket prioridad,
            @Param("sedeId") Long sedeId,
            @Param("areaId") Long areaId,
            @Param("tecnicoId") Long tecnicoId,
            @Param("sinAsignar") boolean sinAsignar,
            @Param("categoria") String categoria,
            @Param("codigoEquipo") String codigoEquipo,
            @Param("desde") LocalDateTime desde,
            @Param("hasta") LocalDateTime hasta
    );

    @Query("""
        SELECT t FROM Ticket t
        JOIN FETCH t.solicitante sol
        LEFT JOIN FETCH t.tecnicoAsignado tec
        WHERE t.estado IN :estadosActivos
          AND t.fechaLimiteSla IS NOT NULL
        ORDER BY t.fechaLimiteSla ASC
        """)
    List<Ticket> findActivosConSla(@Param("estadosActivos") Collection<EstadoTicket> estadosActivos);

    @Query("""
        SELECT t FROM Ticket t
        JOIN FETCH t.solicitante sol
        JOIN FETCH t.sede s
        JOIN FETCH t.area a
        LEFT JOIN FETCH t.tecnicoAsignado tec
        LEFT JOIN FETCH t.equipo eqp
        WHERE (:desde IS NULL OR t.fechaCreacion >= :desde)
          AND (:hasta IS NULL OR t.fechaCreacion <= :hasta)
          AND (:sedeId IS NULL OR s.id = :sedeId)
        ORDER BY t.fechaCreacion DESC
        """)
    List<Ticket> buscarParaDashboard(
            @Param("desde") LocalDateTime desde,
            @Param("hasta") LocalDateTime hasta,
            @Param("sedeId") Long sedeId
    );

    @Query("""
        SELECT t FROM Ticket t
        JOIN FETCH t.solicitante sol
        JOIN FETCH t.sede s
        JOIN FETCH t.area a
        LEFT JOIN FETCH t.tecnicoAsignado tec
        LEFT JOIN FETCH t.equipo eqp
        WHERE (:desde IS NULL OR t.fechaCreacion >= :desde)
          AND (:hasta IS NULL OR t.fechaCreacion <= :hasta)
          AND (:sedeId IS NULL OR s.id = :sedeId)
          AND (:areaId IS NULL OR a.id = :areaId)
          AND (:estado IS NULL OR t.estado = :estado)
          AND (:mostrarAnulados = true OR t.estado <> :estadoAnulado)
          AND (:prioridad IS NULL OR t.prioridadAprobada = :prioridad)
          AND (:tecnicoId IS NULL OR tec.id = :tecnicoId)
          AND (:categoria IS NULL OR t.categoria = :categoria)
          AND (:cargo IS NULL OR LOWER(COALESCE(sol.cargo, '')) LIKE LOWER(CONCAT('%', :cargo, '%')))
          AND (:codigoEquipo IS NULL
               OR LOWER(COALESCE(eqp.codigoActivo, '')) LIKE LOWER(CONCAT('%', :codigoEquipo, '%')))
        ORDER BY t.fechaCreacion DESC
        """)
    List<Ticket> buscarParaExportacion(
            @Param("desde") LocalDateTime desde,
            @Param("hasta") LocalDateTime hasta,
            @Param("sedeId") Long sedeId,
            @Param("areaId") Long areaId,
            @Param("estado") EstadoTicket estado,
            @Param("mostrarAnulados") boolean mostrarAnulados,
            @Param("estadoAnulado") EstadoTicket estadoAnulado,
            @Param("prioridad") PrioridadTicket prioridad,
            @Param("tecnicoId") Long tecnicoId,
            @Param("categoria") String categoria,
            @Param("cargo") String cargo,
            @Param("codigoEquipo") String codigoEquipo
    );
}
