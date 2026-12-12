package com.netcom.helpdesk.service;

import com.netcom.helpdesk.entity.Usuario;
import com.netcom.helpdesk.repository.UsuarioRepository;
import com.netcom.helpdesk.service.ValidadorArchivosService.ResultadoValidacionArchivo;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class FotoPerfilService {

    private final Path directorioBase;
    private final UsuarioRepository usuarioRepository;
    private final ValidadorArchivosService validadorArchivosService;
    private final BitacoraService bitacoraService;

    public FotoPerfilService(
            @Value("${app.perfiles.dir:uploads/perfiles}") String rutaDirectorio,
            UsuarioRepository usuarioRepository,
            ValidadorArchivosService validadorArchivosService,
            BitacoraService bitacoraService) {
        this.directorioBase = Paths.get(rutaDirectorio).toAbsolutePath().normalize();
        this.usuarioRepository = usuarioRepository;
        this.validadorArchivosService = validadorArchivosService;
        this.bitacoraService = bitacoraService;
    }

    public record RecursoFotoPerfil(
            Resource recurso,
            String contentType
    ) {
    }

    @Transactional
    public void actualizarFotoPerfil(String usuarioRed, MultipartFile archivo, String ipOrigen) {
        ResultadoValidacionArchivo validacion = validadorArchivosService.validarFotoPerfil(archivo);
        Usuario usuario = usuarioRepository.findByUsuarioRedIgnoreCase(usuarioRed)
                .orElseThrow(() -> new IllegalStateException("No se encontró el usuario autenticado."));

        String nombreAnterior = usuario.getFotoPerfil();
        String nombreNuevo = UUID.randomUUID() + "." + validacion.extensionValidada();

        try {
            Files.createDirectories(directorioBase);
            Path destino = resolverRutaSegura(nombreNuevo);
            try (InputStream is = archivo.getInputStream()) {
                Files.copy(is, destino, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException ex) {
            throw new IllegalStateException("No fue posible guardar la foto de perfil en el servidor.", ex);
        }

        usuario.setFotoPerfil(nombreNuevo);
        usuarioRepository.save(usuario);

        eliminarArchivoFisicoSiExiste(nombreAnterior);

        bitacoraService.registrar(
                usuario,
                "FOTO_PERFIL_ACTUALIZADA",
                "USUARIO",
                String.valueOf(usuario.getId()),
                "El usuario '" + usuario.getUsuarioRed() + "' actualizó su foto de perfil ("
                        + validacion.tipoMimeCanonico() + ", "
                        + validadorArchivosService.formatearTamano(validacion.pesoBytes()) + ").",
                ipOrigen
        );
    }

    @Transactional
    public boolean eliminarFotoPerfil(String usuarioRed, String ipOrigen) {
        Usuario usuario = usuarioRepository.findByUsuarioRedIgnoreCase(usuarioRed)
                .orElseThrow(() -> new IllegalStateException("No se encontró el usuario autenticado."));

        String nombreAnterior = usuario.getFotoPerfil();
        if (nombreAnterior == null || nombreAnterior.isBlank()) {
            return false;
        }

        usuario.setFotoPerfil(null);
        usuarioRepository.save(usuario);
        eliminarArchivoFisicoSiExiste(nombreAnterior);

        bitacoraService.registrar(
                usuario,
                "FOTO_PERFIL_ELIMINADA",
                "USUARIO",
                String.valueOf(usuario.getId()),
                "El usuario '" + usuario.getUsuarioRed() + "' eliminó su foto de perfil y restauró el avatar institucional.",
                ipOrigen
        );
        return true;
    }

    @Transactional(readOnly = true)
    public Optional<RecursoFotoPerfil> cargarFotoActual(String usuarioRed) {
        Optional<Usuario> opt = usuarioRepository.findByUsuarioRedIgnoreCase(usuarioRed);
        if (opt.isEmpty()) {
            return Optional.empty();
        }
        String nombreArchivo = opt.get().getFotoPerfil();
        if (nombreArchivo == null || nombreArchivo.isBlank()) {
            return Optional.empty();
        }

        try {
            Path archivo = resolverRutaSegura(nombreArchivo);
            if (!Files.exists(archivo) || !Files.isRegularFile(archivo)) {
                return Optional.empty();
            }
            Resource resource = new UrlResource(archivo.toUri());
            if (!resource.exists() || !resource.isReadable()) {
                return Optional.empty();
            }
            return Optional.of(new RecursoFotoPerfil(resource, resolverMimePorExtension(nombreArchivo)));
        } catch (IOException | IllegalArgumentException ex) {
            return Optional.empty();
        }
    }

    @Transactional(readOnly = true)
    public boolean tieneFotoPerfil(String usuarioRed) {
        return usuarioRepository.findByUsuarioRedIgnoreCase(usuarioRed)
                .map(Usuario::getFotoPerfil)
                .filter(nombre -> !nombre.isBlank())
                .map(nombre -> {
                    try {
                        Path ruta = resolverRutaSegura(nombre);
                        return Files.exists(ruta) && Files.isRegularFile(ruta);
                    } catch (IllegalArgumentException ex) {
                        return false;
                    }
                })
                .orElse(false);
    }

    public static String calcularIniciales(String nombresApellidos) {
        if (nombresApellidos == null || nombresApellidos.isBlank()) {
            return "U";
        }
        String[] partes = nombresApellidos.trim().split("\\s+");
        if (partes.length == 1) {
            return partes[0].substring(0, 1).toUpperCase(Locale.ROOT);
        }
        return (partes[0].substring(0, 1) + partes[partes.length - 1].substring(0, 1)).toUpperCase(Locale.ROOT);
    }

    private Path resolverRutaSegura(String nombreArchivo) {
        if (nombreArchivo == null || nombreArchivo.isBlank()
                || nombreArchivo.contains("/") || nombreArchivo.contains("\\") || nombreArchivo.contains("..")) {
            throw new IllegalArgumentException("Nombre de archivo de perfil inválido.");
        }
        Path resuelta = directorioBase.resolve(nombreArchivo).normalize();
        if (!resuelta.startsWith(directorioBase)) {
            throw new IllegalArgumentException("Ruta de foto de perfil fuera del directorio permitido.");
        }
        return resuelta;
    }

    private void eliminarArchivoFisicoSiExiste(String nombreArchivo) {
        if (nombreArchivo == null || nombreArchivo.isBlank()) {
            return;
        }
        try {
            Path ruta = resolverRutaSegura(nombreArchivo);
            Files.deleteIfExists(ruta);
        } catch (IOException | IllegalArgumentException ignored) {
            // No bloquear la operación si el archivo antiguo ya no existe en disco
        }
    }

    private String resolverMimePorExtension(String nombreArchivo) {
        String lower = nombreArchivo.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".png")) {
            return "image/png";
        }
        return "image/jpeg";
    }
}
