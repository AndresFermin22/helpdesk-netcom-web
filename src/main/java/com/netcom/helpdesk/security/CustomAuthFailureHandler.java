package com.netcom.helpdesk.security;

import com.netcom.helpdesk.entity.EstadoUsuario;
import com.netcom.helpdesk.entity.Usuario;
import com.netcom.helpdesk.repository.UsuarioRepository;
import com.netcom.helpdesk.service.BitacoraService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class CustomAuthFailureHandler implements AuthenticationFailureHandler {

    private static final int MAX_INTENTOS_FALLIDOS = 5;
    private static final int MINUTOS_BLOQUEO = 15;

    private final UsuarioRepository usuarioRepository;
    private final BitacoraService bitacoraService;

    public CustomAuthFailureHandler(
            UsuarioRepository usuarioRepository,
            BitacoraService bitacoraService) {
        this.usuarioRepository = usuarioRepository;
        this.bitacoraService = bitacoraService;
    }

    @Override
    @Transactional
    public void onAuthenticationFailure(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException exception) throws IOException, ServletException {

        String contextPath = request.getContextPath();

        if (exception instanceof LockedException) {
            response.sendRedirect(contextPath + "/login?locked");
            return;
        }

        String username = request.getParameter("username");
        if (exception instanceof BadCredentialsException && username != null && !username.isBlank()) {
            Optional<Usuario> usuarioOpt = usuarioRepository.findByUsuarioRedIgnoreCase(username.trim());
            if (usuarioOpt.isPresent()) {
                Usuario usuario = usuarioOpt.get();
                if (usuario.getEstado() == EstadoUsuario.ACTIVO) {
                    LocalDateTime ahora = LocalDateTime.now();

                    if (usuario.getBloqueadoHasta() != null && usuario.getBloqueadoHasta().isAfter(ahora)) {
                        response.sendRedirect(contextPath + "/login?locked");
                        return;
                    }

                    // Si un bloqueo previo ya venció, se reinicia el contador antes de sumar el nuevo fallo (RF-04).
                    if (usuario.getBloqueadoHasta() != null && !usuario.getBloqueadoHasta().isAfter(ahora)) {
                        usuario.setBloqueadoHasta(null);
                        usuario.setIntentosFallidos(0);
                    }

                    int intentos = (usuario.getIntentosFallidos() == null ? 0 : usuario.getIntentosFallidos()) + 1;
                    usuario.setIntentosFallidos(intentos);

                    if (intentos >= MAX_INTENTOS_FALLIDOS) {
                        usuario.setBloqueadoHasta(ahora.plusMinutes(MINUTOS_BLOQUEO));
                        usuarioRepository.save(usuario);

                        bitacoraService.registrar(
                                usuario,
                                "CUENTA_BLOQUEADA",
                                "USUARIO",
                                String.valueOf(usuario.getId()),
                                "Cuenta bloqueada temporalmente por " + MINUTOS_BLOQUEO
                                        + " minutos al alcanzar " + MAX_INTENTOS_FALLIDOS
                                        + " intentos fallidos consecutivos (RF-04).",
                                bitacoraService.obtenerIpCliente(request)
                        );

                        response.sendRedirect(contextPath + "/login?locked");
                        return;
                    }

                    usuarioRepository.save(usuario);
                }
            }
        }

        response.sendRedirect(contextPath + "/login?error");
    }
}
