package com.netcom.helpdesk.repository;

import com.netcom.helpdesk.entity.ComentarioTicket;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ComentarioTicketRepository extends JpaRepository<ComentarioTicket, Long> {

    @EntityGraph(attributePaths = {"autor"})
    List<ComentarioTicket> findByTicketIdOrderByCreadoEnAsc(Long ticketId);

    @EntityGraph(attributePaths = {"autor"})
    List<ComentarioTicket> findByTicketIdAndEsInternoFalseOrderByCreadoEnAsc(Long ticketId);
}
