package com.netcom.helpdesk.repository;

import com.netcom.helpdesk.entity.HistorialCambioEquipo;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface HistorialCambioEquipoRepository extends JpaRepository<HistorialCambioEquipo, Long> {

    List<HistorialCambioEquipo> findByEquipoIdOrderByDetectadoEnDesc(Long equipoId);

    long countByDetectadoEnGreaterThanEqual(LocalDateTime desde);

    @Query("SELECT COUNT(DISTINCT h.equipo.id) FROM HistorialCambioEquipo h WHERE h.detectadoEn >= :desde")
    long countEquiposConCambiosDesde(@Param("desde") LocalDateTime desde);
}
