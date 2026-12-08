package com.netcom.helpdesk.repository;

import com.netcom.helpdesk.entity.EvidenciaTicket;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface EvidenciaTicketRepository extends JpaRepository<EvidenciaTicket, Long> {

    @EntityGraph(attributePaths = {"subidoPor"})
    List<EvidenciaTicket> findByTicketIdOrderBySubidoEnAsc(Long ticketId);

    @EntityGraph(attributePaths = {"ticket", "ticket.solicitante", "subidoPor"})
    Optional<EvidenciaTicket> findWithTicketById(Long id);

    @Query("SELECT COALESCE(SUM(e.pesoBytes), 0) FROM EvidenciaTicket e")
    Long sumarPesoTotalBytes();
}
