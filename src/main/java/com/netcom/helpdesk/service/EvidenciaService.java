package com.netcom.helpdesk.service;

import com.netcom.helpdesk.entity.EvidenciaTicket;
import com.netcom.helpdesk.entity.RolUsuario;
import com.netcom.helpdesk.entity.Ticket;
import com.netcom.helpdesk.entity.Usuario;
import com.netcom.helpdesk.repository.EvidenciaTicketRepository;
import com.netcom.helpdesk.repository.UsuarioRepository;
import com.netcom.helpdesk.service.ValidadorArchivosService.ResultadoValidacionArchivo;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class EvidenciaService {

    private final Path directorioBase;
    private final ValidadorArchivosService validadorArchivosService;
    private final EvidenciaTicketRepository evidenciaRepository;
    private final UsuarioRepository usuarioRepository;

    public EvidenciaService(
            @Value("${app.evidencias.dir:uploads/evidencias}") String evidenciasDir,
            ValidadorArchivosService validadorArchivosService,
            EvidenciaTicketRepository evidenciaRepository,
            UsuarioRepository usuarioRepository) {
        this.directorioBase = Paths.get(evidenciasDir).toAbsolutePath().normalize();
        this.validadorArchivosService = validadorArchivosService;
        this.evidenciaRepository = evidenciaRepository;
        this.usuarioRepository = usuarioRepository;
    }

    public record DescargaEvidencia(
            EvidenciaTicket evidencia,
            Resource recurso
    ) {
    }

    @Transactional
    public EvidenciaTicket guardarEvidencia(
            Ticket ticket,
            Usuario subidoPor,
            MultipartFile archivo) {

        ResultadoValidacionArchivo validacion = validadorArchivosService.validar(archivo);
        String nombreAlmacenado = UUID.randomUUID() + "." + validacion.extensionValidada();

        try {
            Files.createDirectories(directorioBase);
            Path destino = directorioBase.resolve(nombreAlmacenado).normalize();
            if (!destino.startsWith(directorioBase)) {
                throw new IllegalArgumentException("Ruta de almacenamiento de evidencia no válida.");
            }
            try (InputStream inputStream = archivo.getInputStream()) {
                Files.copy(inputStream, destino, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException ex) {
            throw new IllegalStateException("No fue posible almacenar el archivo de evidencia en el servidor.", ex);
        }

        EvidenciaTicket evidencia = new EvidenciaTicket();
        evidencia.setTicket(ticket);
        evidencia.setNombreOriginal(validacion.nombreOriginalLimpio());
        evidencia.setNombreAlmacenado(nombreAlmacenado);
        evidencia.setRutaRelativa(nombreAlmacenado);
        evidencia.setTipoMime(validacion.tipoMimeCanonico());
        evidencia.setPesoBytes(validacion.pesoBytes());
        evidencia.setSubidoPor(subidoPor);

        return evidenciaRepository.save(evidencia);
    }

    @Transactional(readOnly = true)
    public List<EvidenciaTicket> listarPorTicket(Long ticketId) {
        return evidenciaRepository.findByTicketIdOrderBySubidoEnAsc(ticketId);
    }

    /**
     * Valida permisos (solo personal TI o el solicitante titular del ticket - RF-21, RNF-31/RNF-32)
     * y verifica que la ruta física permanezca contenida dentro del directorio de evidencias.
     */
    @Transactional(readOnly = true)
    public DescargaEvidencia cargarParaDescarga(Long evidenciaId, String usuarioRedAutenticado) {
        EvidenciaTicket evidencia = evidenciaRepository.findWithTicketById(evidenciaId)
                .orElseThrow(() -> new IllegalArgumentException("La evidencia solicitada no existe."));

        Usuario usuario = usuarioRepository.findByUsuarioRedIgnoreCase(usuarioRedAutenticado)
                .orElseThrow(() -> new AccessDeniedException("Usuario no autorizado."));

        boolean esPersonalTi = usuario.getRol() == RolUsuario.ADMINISTRADOR_TI
                || usuario.getRol() == RolUsuario.INGENIERO_SOPORTE;
        boolean esTitularTicket = evidencia.getTicket() != null
                && evidencia.getTicket().getSolicitante() != null
                && evidencia.getTicket().getSolicitante().getId().equals(usuario.getId());

        if (!esPersonalTi && !esTitularTicket) {
            throw new AccessDeniedException("No tiene permisos para acceder a esta evidencia.");
        }

        Path rutaArchivo = directorioBase.resolve(evidencia.getRutaRelativa()).normalize();
        if (!rutaArchivo.startsWith(directorioBase) || !Files.isRegularFile(rutaArchivo)) {
            throw new IllegalArgumentException("El archivo físico de la evidencia no se encuentra disponible.");
        }

        try {
            Resource recurso = new UrlResource(rutaArchivo.toUri());
            if (!recurso.exists() || !recurso.isReadable()) {
                throw new IllegalArgumentException("No se pudo leer el archivo de evidencia.");
            }
            return new DescargaEvidencia(evidencia, recurso);
        } catch (IOException ex) {
            throw new IllegalStateException("Error al preparar la descarga de la evidencia.", ex);
        }
    }
}
