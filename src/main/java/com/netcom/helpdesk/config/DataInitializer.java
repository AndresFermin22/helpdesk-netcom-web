package com.netcom.helpdesk.config;

import com.netcom.helpdesk.entity.Area;
import com.netcom.helpdesk.entity.EstadoUsuario;
import com.netcom.helpdesk.entity.RolUsuario;
import com.netcom.helpdesk.entity.Sede;
import com.netcom.helpdesk.entity.Usuario;
import com.netcom.helpdesk.repository.AreaRepository;
import com.netcom.helpdesk.repository.SedeRepository;
import com.netcom.helpdesk.repository.UsuarioRepository;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private static final String SEDE_CLINICA_GIRON = "Clínica Girón";
    private static final String AREA_SOPORTE_TI = "Soporte TI";
    private static final String AREA_URGENCIAS_TRIAGE = "Urgencias - Triage";

    private final UsuarioRepository usuarioRepository;
    private final SedeRepository sedeRepository;
    private final AreaRepository areaRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(
            UsuarioRepository usuarioRepository,
            SedeRepository sedeRepository,
            AreaRepository areaRepository,
            PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.sedeRepository = sedeRepository;
        this.areaRepository = areaRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (usuarioRepository.count() > 0) {
            return;
        }

        Sede clinicaGiron = sedeRepository.findByNombre(SEDE_CLINICA_GIRON)
                .orElseThrow(() -> new IllegalStateException(
                        "No se encontró la sede base '" + SEDE_CLINICA_GIRON + "' en la base de datos."));

        Area soporteTi = areaRepository.findBySedeAndNombre(clinicaGiron, AREA_SOPORTE_TI)
                .orElseThrow(() -> new IllegalStateException(
                        "No se encontró el área base '" + AREA_SOPORTE_TI + "' para '" + SEDE_CLINICA_GIRON + "'."));

        Area urgenciasTriage = areaRepository.findBySedeAndNombre(clinicaGiron, AREA_URGENCIAS_TRIAGE)
                .orElseThrow(() -> new IllegalStateException(
                        "No se encontró el área base '" + AREA_URGENCIAS_TRIAGE + "' para '" + SEDE_CLINICA_GIRON + "'."));

        Usuario admin = crearUsuarioBase(
                "1000000001",
                "Administrador TI NETCOM",
                "admin",
                "admin.ti@clinicagiron.gov.co",
                clinicaGiron,
                soporteTi,
                "Administrador de TI",
                "Gerencia General",
                RolUsuario.ADMINISTRADOR_TI,
                "Admin123*"
        );

        Usuario ingeniero = crearUsuarioBase(
                "1000000002",
                "Ingeniero de Soporte TI",
                "ingeniero",
                "soporte.ti@clinicagiron.gov.co",
                clinicaGiron,
                soporteTi,
                "Ingeniero de Soporte TI",
                "Administrador de TI",
                RolUsuario.INGENIERO_SOPORTE,
                "Soporte123*"
        );

        Usuario solicitante = crearUsuarioBase(
                "1098765432",
                "Fermín López",
                "f.lopez",
                "f.lopez@clinicagiron.gov.co",
                clinicaGiron,
                urgenciasTriage,
                "Médico General",
                "Coordinación de Urgencias",
                RolUsuario.USUARIO_ESTANDAR,
                "Clinica123*"
        );

        usuarioRepository.saveAll(List.of(admin, ingeniero, solicitante));
        log.info("Usuarios base iniciales cargados correctamente (3 registros).");
    }

    private Usuario crearUsuarioBase(
            String cedula,
            String nombresApellidos,
            String usuarioRed,
            String correoInstitucional,
            Sede sede,
            Area area,
            String cargo,
            String jefeInmediato,
            RolUsuario rol,
            String clavePlano) {
        Usuario usuario = new Usuario();
        usuario.setCedula(cedula);
        usuario.setNombresApellidos(nombresApellidos);
        usuario.setUsuarioRed(usuarioRed);
        usuario.setCorreoInstitucional(correoInstitucional);
        usuario.setSede(sede);
        usuario.setArea(area);
        usuario.setCargo(cargo);
        usuario.setJefeInmediato(jefeInmediato);
        usuario.setRol(rol);
        usuario.setClaveHash(passwordEncoder.encode(clavePlano));
        usuario.setRequiereCambioClave(Boolean.FALSE);
        usuario.setIntentosFallidos(0);
        usuario.setEstado(EstadoUsuario.ACTIVO);
        return usuario;
    }
}
