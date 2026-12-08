package com.netcom.helpdesk.repository;

import com.netcom.helpdesk.entity.Sede;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SedeRepository extends JpaRepository<Sede, Long> {

    Optional<Sede> findByNombre(String nombre);

    List<Sede> findByActivaTrueOrderByNombreAsc();
}
