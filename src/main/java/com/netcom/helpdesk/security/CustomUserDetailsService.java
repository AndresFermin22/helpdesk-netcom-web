package com.netcom.helpdesk.security;

import com.netcom.helpdesk.entity.Usuario;
import com.netcom.helpdesk.repository.UsuarioRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UsuarioRepository usuarioRepository;

    public CustomUserDetailsService(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        if (username == null || username.isBlank()) {
            throw new UsernameNotFoundException("Usuario o contraseña incorrectos.");
        }

        Usuario usuario = usuarioRepository.findByUsuarioRedIgnoreCase(username.trim())
                .orElseThrow(() -> new UsernameNotFoundException("Usuario o contraseña incorrectos."));

        return new UsuarioPrincipal(usuario);
    }
}
