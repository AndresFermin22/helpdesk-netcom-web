package com.netcom.helpdesk.repository;

import com.netcom.helpdesk.entity.ParametroSla;
import com.netcom.helpdesk.entity.PrioridadTicket;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ParametroSlaRepository extends JpaRepository<ParametroSla, Long> {

    Optional<ParametroSla> findByPrioridad(PrioridadTicket prioridad);
}
