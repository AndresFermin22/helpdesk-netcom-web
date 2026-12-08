package com.netcom.helpdesk.repository;

import com.netcom.helpdesk.entity.Equipo;
import com.netcom.helpdesk.entity.EstadoSincronizacion;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EquipoRepository extends JpaRepository<Equipo, Long> {

    @Query("""
        SELECT e FROM Equipo e
        JOIN FETCH e.sede s
        LEFT JOIN FETCH e.area a
        WHERE LOWER(e.uuidSistema) = LOWER(:uuidSistema)
        """)
    Optional<Equipo> findByUuidSistemaIgnoreCase(@Param("uuidSistema") String uuidSistema);

    boolean existsByCodigoActivo(String codigoActivo);

    boolean existsByCodigoActivoIgnoreCaseAndIdNot(String codigoActivo, Long id);

    @Query("SELECT COALESCE(MAX(e.id), 0) FROM Equipo e")
    Long obtenerUltimoId();

    @Query("""
        SELECT e FROM Equipo e
        JOIN FETCH e.sede s
        LEFT JOIN FETCH e.area a
        WHERE e.id = :id
        """)
    Optional<Equipo> findWithUbicacionById(@Param("id") Long id);

    @Query("""
        SELECT e FROM Equipo e
        JOIN FETCH e.sede s
        LEFT JOIN FETCH e.area a
        ORDER BY e.codigoActivo ASC
        """)
    List<Equipo> findAllByOrderByCodigoActivoAsc();

    long countByEstadoSincronizacion(EstadoSincronizacion estado);

    @Query("""
        SELECT e FROM Equipo e
        JOIN FETCH e.sede s
        LEFT JOIN FETCH e.area a
        WHERE e.estadoSincronizacion = :estado
          AND e.ultimaAuditoria < :fechaLimite
        """)
    List<Equipo> findByEstadoSincronizacionAndUltimaAuditoriaBefore(
            @Param("estado") EstadoSincronizacion estado,
            @Param("fechaLimite") LocalDateTime fechaLimite
    );

    @Query("""
        SELECT e FROM Equipo e
        JOIN FETCH e.sede s
        LEFT JOIN FETCH e.area a
        WHERE (:texto IS NULL
               OR LOWER(e.codigoActivo) LIKE LOWER(CONCAT('%', :texto, '%'))
               OR LOWER(e.hostname) LIKE LOWER(CONCAT('%', :texto, '%'))
               OR LOWER(COALESCE(e.serialPlaca, '')) LIKE LOWER(CONCAT('%', :texto, '%'))
               OR LOWER(COALESCE(e.direccionIp, '')) LIKE LOWER(CONCAT('%', :texto, '%'))
               OR LOWER(COALESCE(e.procesador, '')) LIKE LOWER(CONCAT('%', :texto, '%'))
               OR LOWER(COALESCE(e.memoriaRam, '')) LIKE LOWER(CONCAT('%', :texto, '%'))
               OR LOWER(COALESCE(e.almacenamiento, '')) LIKE LOWER(CONCAT('%', :texto, '%')))
          AND (:sedeId IS NULL OR s.id = :sedeId)
          AND (:areaId IS NULL OR a.id = :areaId)
          AND (:estado IS NULL OR e.estadoSincronizacion = :estado)
        ORDER BY e.codigoActivo ASC
        """)
    List<Equipo> buscarConFiltros(
            @Param("texto") String texto,
            @Param("sedeId") Long sedeId,
            @Param("areaId") Long areaId,
            @Param("estado") EstadoSincronizacion estado
    );
}
