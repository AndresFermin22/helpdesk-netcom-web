package com.netcom.helpdesk.security;

import com.netcom.helpdesk.entity.EstadoUsuario;
import com.netcom.helpdesk.entity.RolUsuario;
import com.netcom.helpdesk.entity.Usuario;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

public class UsuarioPrincipal implements UserDetails {

    private static final long serialVersionUID = 1L;

    private final Long id;
    private final String usuarioRed;
    private final String nombresApellidos;
    private final String claveHash;
    private final RolUsuario rol;
    private final EstadoUsuario estado;
    private final boolean requiereCambioClave;
    private final LocalDateTime bloqueadoHasta;

    public UsuarioPrincipal(Usuario usuario) {
        this.id = usuario.getId();
        this.usuarioRed = usuario.getUsuarioRed();
        this.nombresApellidos = usuario.getNombresApellidos();
        this.claveHash = usuario.getClaveHash();
        this.rol = usuario.getRol();
        this.estado = usuario.getEstado();
        this.requiereCambioClave = Boolean.TRUE.equals(usuario.getRequiereCambioClave());
        this.bloqueadoHasta = usuario.getBloqueadoHasta();
    }

    public Long getId() {
        return id;
    }

    public String getUsuarioRed() {
        return usuarioRed;
    }

    public String getNombresApellidos() {
        return nombresApellidos;
    }

    public RolUsuario getRol() {
        return rol;
    }

    public boolean isRequiereCambioClave() {
        return requiereCambioClave;
    }

    public String getRolEtiqueta() {
        return switch (rol) {
            case ADMINISTRADOR_TI -> "Administrador de TI";
            case INGENIERO_SOPORTE -> "Ingeniero de Soporte";
            case USUARIO_ESTANDAR -> "Usuario Solicitante";
        };
    }

    public String getRutaInicio() {
        return switch (rol) {
            case ADMINISTRADOR_TI, INGENIERO_SOPORTE -> "/ti/bandeja";
            case USUARIO_ESTANDAR -> "/mis-tickets";
        };
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + rol.name()));
    }

    @Override
    public String getPassword() {
        return claveHash;
    }

    @Override
    public String getUsername() {
        return usuarioRed;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return bloqueadoHasta == null || !bloqueadoHasta.isAfter(LocalDateTime.now());
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return estado == EstadoUsuario.ACTIVO;
    }
}
