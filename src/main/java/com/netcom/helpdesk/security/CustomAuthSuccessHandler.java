package com.netcom.helpdesk.security;

import com.netcom.helpdesk.entity.RolUsuario;
import com.netcom.helpdesk.entity.Usuario;
import com.netcom.helpdesk.repository.UsuarioRepository;
import com.netcom.helpdesk.service.BitacoraService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class CustomAuthSuccessHandler implements AuthenticationSuccessHandler {

    private final UsuarioRepository usuarioRepository;
    private final BitacoraService bitacoraService;

    public CustomAuthSuccessHandler(
            UsuarioRepository usuarioRepository,
            BitacoraService bitacoraService) {
        this.usuarioRepository = usuarioRepository;
        this.bitacoraService = bitacoraService;
    }

    @Override
    @Transactional
    public void onAuthenticationSuccess(
            HttpServletRequest request,
            HttpServletResponse response,
            Authentication authentication) throws IOException, ServletException {

        Usuario usuario = usuarioRepository.findByUsuarioRedIgnoreCase(authentication.getName())
                .orElseThrow(() -> new IllegalStateException("Usuario autenticado no encontrado en base de datos."));

        usuario.setIntentosFallidos(0);
        usuario.setBloqueadoHasta(null);
        usuarioRepository.save(usuario);

        bitacoraService.registrar(
                usuario,
                "INICIO_SESION",
                "USUARIO",
                String.valueOf(usuario.getId()),
                "Inicio de sesión exitoso para el usuario '" + usuario.getUsuarioRed()
                        + "' con rol " + usuario.getRol().name() + ".",
                bitacoraService.obtenerIpCliente(request)
        );

        String contextPath = request.getContextPath();

        if (Boolean.TRUE.equals(usuario.getRequiereCambioClave())) {
            response.sendRedirect(contextPath + "/cambiar-clave");
            return;
        }

        if (usuario.getRol() == RolUsuario.ADMINISTRADOR_TI || usuario.getRol() == RolUsuario.INGENIERO_SOPORTE) {
            response.sendRedirect(contextPath + "/ti/bandeja");
            return;
        }

        response.sendRedirect(contextPath + "/mis-tickets");
    }
}
