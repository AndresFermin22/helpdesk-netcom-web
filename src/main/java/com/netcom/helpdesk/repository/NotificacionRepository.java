package com.netcom.helpdesk.repository;

import com.netcom.helpdesk.entity.Notificacion;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NotificacionRepository extends JpaRepository<Notificacion, Long> {

    @EntityGraph(attributePaths = {"ticket"})
    List<Notificacion> findByUsuarioDestinoIdOrderByCreadoEnDesc(Long usuarioDestinoId);

    long countByUsuarioDestinoIdAndLeidaFalse(Long usuarioDestinoId);

    Optional<Notificacion> findByIdAndUsuarioDestinoId(Long id, Long usuarioDestinoId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
        UPDATE Notificacion n
           SET n.leida = true
         WHERE n.usuarioDestino.id = :usuarioId
           AND n.leida = false
        """)
    int marcarTodasLeidasPorUsuario(@Param("usuarioId") Long usuarioId);
}
