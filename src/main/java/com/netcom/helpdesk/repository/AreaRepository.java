package com.netcom.helpdesk.repository;

import com.netcom.helpdesk.entity.Area;
import com.netcom.helpdesk.entity.Sede;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AreaRepository extends JpaRepository<Area, Long> {

    Optional<Area> findBySedeAndNombre(Sede sede, String nombre);

    @EntityGraph(attributePaths = {"sede"})
    Optional<Area> findWithSedeById(Long id);

    @EntityGraph(attributePaths = {"sede"})
    List<Area> findByActivaTrueOrderByNombreAsc();
}
