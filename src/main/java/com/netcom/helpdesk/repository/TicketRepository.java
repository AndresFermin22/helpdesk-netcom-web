package com.netcom.helpdesk.repository;

import com.netcom.helpdesk.entity.EstadoTicket;
import com.netcom.helpdesk.entity.Ticket;
import com.netcom.helpdesk.entity.Usuario;
import java.time.LocalDateTime;
import java.util.Collection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TicketRepository extends JpaRepository<Ticket, Long> {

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
}
