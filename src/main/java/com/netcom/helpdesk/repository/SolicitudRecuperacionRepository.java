package com.netcom.helpdesk.repository;

import com.netcom.helpdesk.entity.EstadoSolicitudRecuperacion;
import com.netcom.helpdesk.entity.SolicitudRecuperacion;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface SolicitudRecuperacionRepository extends JpaRepository<SolicitudRecuperacion, Long> {

    boolean existsByUsuarioIdAndEstado(Long usuarioId, EstadoSolicitudRecuperacion estado);

    long countByEstado(EstadoSolicitudRecuperacion estado);

    boolean existsByCodigoSolicitud(String codigoSolicitud);

    @EntityGraph(attributePaths = {"usuario", "autorizadoPor"})
    List<SolicitudRecuperacion> findAllByOrderByCreadoEnDesc();

    @EntityGraph(attributePaths = {"usuario", "autorizadoPor"})
    Optional<SolicitudRecuperacion> findWithRelacionesById(Long id);

    List<SolicitudRecuperacion> findByEstadoAndExpiraEnLessThanEqual(
            EstadoSolicitudRecuperacion estado,
            LocalDateTime fechaLimite
    );

    List<SolicitudRecuperacion> findByUsuarioIdAndEstadoOrderByProcesadoEnDesc(
            Long usuarioId,
            EstadoSolicitudRecuperacion estado
    );

    @Query("SELECT COALESCE(MAX(s.id), 0) FROM SolicitudRecuperacion s")
    Long obtenerUltimoId();
}
