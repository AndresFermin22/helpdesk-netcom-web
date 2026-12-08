package com.netcom.helpdesk.repository;

import com.netcom.helpdesk.entity.EstadoUsuario;
import com.netcom.helpdesk.entity.RolUsuario;
import com.netcom.helpdesk.entity.Usuario;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByUsuarioRedIgnoreCase(String usuarioRed);

    @EntityGraph(attributePaths = {"sede", "area"})
    Optional<Usuario> findWithUbicacionById(Long id);

    @EntityGraph(attributePaths = {"sede", "area"})
    Optional<Usuario> findWithUbicacionByUsuarioRedIgnoreCase(String usuarioRed);

    boolean existsByCedula(String cedula);

    boolean existsByUsuarioRedIgnoreCase(String usuarioRed);

    boolean existsByCorreoInstitucionalIgnoreCase(String correoInstitucional);

    boolean existsByCedulaAndIdNot(String cedula, Long id);

    boolean existsByUsuarioRedIgnoreCaseAndIdNot(String usuarioRed, Long id);

    boolean existsByCorreoInstitucionalIgnoreCaseAndIdNot(String correoInstitucional, Long id);

    long countByRolAndEstado(RolUsuario rol, EstadoUsuario estado);

    List<Usuario> findByRolInAndEstadoOrderByNombresApellidosAsc(
            Collection<RolUsuario> roles,
            EstadoUsuario estado
    );

    List<Usuario> findByRolInAndEstadoAndIdNotOrderByNombresApellidosAsc(
            Collection<RolUsuario> roles,
            EstadoUsuario estado,
            Long idExcluido
    );

    @Query("""
        SELECT u FROM Usuario u
        JOIN FETCH u.sede s
        JOIN FETCH u.area a
        WHERE (:texto IS NULL
               OR LOWER(u.nombresApellidos) LIKE LOWER(CONCAT('%', :texto, '%'))
               OR LOWER(u.cedula) LIKE LOWER(CONCAT('%', :texto, '%'))
               OR LOWER(u.usuarioRed) LIKE LOWER(CONCAT('%', :texto, '%'))
               OR LOWER(u.correoInstitucional) LIKE LOWER(CONCAT('%', :texto, '%')))
          AND (:sedeId IS NULL OR s.id = :sedeId)
          AND (:rol IS NULL OR u.rol = :rol)
          AND (:estado IS NULL OR u.estado = :estado)
        ORDER BY u.nombresApellidos ASC
        """)
    List<Usuario> buscarConFiltros(
            @Param("texto") String texto,
            @Param("sedeId") Long sedeId,
            @Param("rol") RolUsuario rol,
            @Param("estado") EstadoUsuario estado
    );
}
