package com.netcom.helpdesk.repository;

import com.netcom.helpdesk.entity.Usuario;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByUsuarioRedIgnoreCase(String usuarioRed);

    boolean existsByCedula(String cedula);

    boolean existsByUsuarioRedIgnoreCase(String usuarioRed);

    boolean existsByCorreoInstitucionalIgnoreCase(String correoInstitucional);
}
