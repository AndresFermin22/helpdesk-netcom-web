package com.netcom.helpdesk.service;

import com.netcom.helpdesk.entity.Usuario;
import com.netcom.helpdesk.repository.UsuarioRepository;
import java.util.regex.Pattern;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CambioClaveService {

    private static final int LONGITUD_MINIMA = 8;
    private static final Pattern TIENE_MAYUSCULA = Pattern.compile("[A-Z]");
    private static final Pattern TIENE_MINUSCULA = Pattern.compile("[a-z]");
    private static final Pattern TIENE_NUMERO = Pattern.compile("[0-9]");
    private static final Pattern TIENE_ESPECIAL = Pattern.compile("[^A-Za-z0-9\\s]");

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final BitacoraService bitacoraService;

    public CambioClaveService(
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder,
            BitacoraService bitacoraService) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.bitacoraService = bitacoraService;
    }

    /**
     * Valida la política de contraseña personal (RF-05), guarda el nuevo hash BCrypt
     * y desactiva el indicador de cambio obligatorio de clave.
     */
    @Transactional
    public Usuario cambiarClave(
            String usuarioRed,
            String nuevaClave,
            String confirmarClave,
            String ipOrigen) {
        if (nuevaClave == null || nuevaClave.isBlank() || confirmarClave == null || confirmarClave.isBlank()) {
            throw new IllegalArgumentException("Debe ingresar y confirmar su nueva contraseña.");
        }

        if (!nuevaClave.equals(confirmarClave)) {
            throw new IllegalArgumentException("La confirmación no coincide con la nueva contraseña.");
        }

        validarPoliticaClave(nuevaClave);

        Usuario usuario = usuarioRepository.findByUsuarioRedIgnoreCase(usuarioRed)
                .orElseThrow(() -> new IllegalStateException("No se encontró el usuario autenticado."));

        if (passwordEncoder.matches(nuevaClave, usuario.getClaveHash())) {
            throw new IllegalArgumentException("La nueva contraseña debe ser distinta a la contraseña actual.");
        }

        usuario.setClaveHash(passwordEncoder.encode(nuevaClave));
        usuario.setRequiereCambioClave(Boolean.FALSE);
        Usuario actualizado = usuarioRepository.save(usuario);

        bitacoraService.registrar(
                actualizado,
                "CAMBIO_CLAVE",
                "USUARIO",
                String.valueOf(actualizado.getId()),
                "El usuario actualizó su contraseña personal cumpliendo la política de seguridad (RF-05).",
                ipOrigen
        );

        return actualizado;
    }

    @Transactional(readOnly = true)
    public boolean requiereCambioClave(String usuarioRed) {
        if (usuarioRed == null || usuarioRed.isBlank()) {
            return false;
        }
        return usuarioRepository.findByUsuarioRedIgnoreCase(usuarioRed.trim())
                .map(u -> Boolean.TRUE.equals(u.getRequiereCambioClave()))
                .orElse(false);
    }

    public void validarPoliticaClave(String clave) {
        if (clave == null || clave.length() < LONGITUD_MINIMA) {
            throw new IllegalArgumentException("La contraseña debe tener mínimo 8 caracteres.");
        }
        if (!TIENE_MAYUSCULA.matcher(clave).find()) {
            throw new IllegalArgumentException("La contraseña debe incluir al menos una letra mayúscula.");
        }
        if (!TIENE_MINUSCULA.matcher(clave).find()) {
            throw new IllegalArgumentException("La contraseña debe incluir al menos una letra minúscula.");
        }
        if (!TIENE_NUMERO.matcher(clave).find()) {
            throw new IllegalArgumentException("La contraseña debe incluir al menos un número.");
        }
        if (!TIENE_ESPECIAL.matcher(clave).find()) {
            throw new IllegalArgumentException("La contraseña debe incluir al menos un carácter especial (ej. *, #, @, !).");
        }
    }
}
