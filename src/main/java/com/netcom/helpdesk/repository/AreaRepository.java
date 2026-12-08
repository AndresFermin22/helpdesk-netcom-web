package com.netcom.helpdesk.repository;

import com.netcom.helpdesk.entity.Area;
import com.netcom.helpdesk.entity.Sede;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AreaRepository extends JpaRepository<Area, Long> {

    Optional<Area> findBySedeAndNombre(Sede sede, String nombre);

    @Query("""
        SELECT a FROM Area a
        JOIN FETCH a.sede s
        WHERE a.id = :id
        """)
    Optional<Area> findWithSedeById(@Param("id") Long id);

    @Query("""
        SELECT a FROM Area a
        JOIN FETCH a.sede s
        WHERE a.activa = true
        ORDER BY a.nombre ASC
        """)
    List<Area> findByActivaTrueOrderByNombreAsc();
}
