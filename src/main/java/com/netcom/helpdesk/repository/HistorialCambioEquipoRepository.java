package com.netcom.helpdesk.repository;

import com.netcom.helpdesk.entity.HistorialCambioEquipo;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HistorialCambioEquipoRepository extends JpaRepository<HistorialCambioEquipo, Long> {

    List<HistorialCambioEquipo> findByEquipoIdOrderByDetectadoEnDesc(Long equipoId);
}
