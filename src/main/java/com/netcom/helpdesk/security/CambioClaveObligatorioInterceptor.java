package com.netcom.helpdesk.security;

import com.netcom.helpdesk.entity.Usuario;
import com.netcom.helpdesk.repository.UsuarioRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Optional;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Impide que un usuario con cambio de contraseña obligatorio pendiente (RF-05)
 * navegue a otros módulos antes de completar /cambiar-clave.
 */
@Component
public class CambioClaveObligatorioInterceptor implements HandlerInterceptor {

    private final UsuarioRepository usuarioRepository;

    public CambioClaveObligatorioInterceptor(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    public boolean preHandle(
            HttpServletRequest request,
            HttpServletResponse response,
            Object handler) throws IOException {

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            return true;
        }

        String uri = request.getRequestURI();
        String contextPath = request.getContextPath();
        String rutaRelativa = (contextPath != null && !contextPath.isEmpty() && uri.startsWith(contextPath))
                ? uri.substring(contextPath.length())
                : uri;

        if (rutaRelativa.startsWith("/api/agente/")
                || "/cambiar-clave".equals(rutaRelativa)
                || "/logout".equals(rutaRelativa)
                || "/login".equals(rutaRelativa)
                || "/recuperar-acceso".equals(rutaRelativa)
                || "/restablecer-clave".equals(rutaRelativa)
                || "/error".equals(rutaRelativa)
                || rutaRelativa.startsWith("/css/")
                || rutaRelativa.startsWith("/img/")) {
            return true;
        }

        Optional<Usuario> usuarioOpt = usuarioRepository.findByUsuarioRedIgnoreCase(authentication.getName());
        if (usuarioOpt.isPresent() && Boolean.TRUE.equals(usuarioOpt.get().getRequiereCambioClave())) {
            response.sendRedirect(contextPath + "/cambiar-clave");
            return false;
        }

        return true;
    }
}
