package com.netcom.helpdesk.repository;

import com.netcom.helpdesk.entity.Notificacion;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificacionRepository extends JpaRepository<Notificacion, Long> {

    @EntityGraph(attributePaths = {"ticket"})
    List<Notificacion> findByUsuarioDestinoIdOrderByCreadoEnDesc(Long usuarioDestinoId);

    long countByUsuarioDestinoIdAndLeidaFalse(Long usuarioDestinoId);
}
