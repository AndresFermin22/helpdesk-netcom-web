-- ============================================================================
-- INSTALACIÓN COMPLETA EN 1 CLIC — PLATAFORMA VALFORYEN
-- Mesa de Ayuda e Inventario TI — NETCOM Ingeniería S.A.S. (Clínica Girón)
-- ============================================================================
-- Este script único crea:
--   1) Base de datos helpdesk_netcom (UTF-8 utf8mb4_0900_ai_ci)
--   2) Usuario de aplicación 'netcom_app'@'localhost' (clave evaluación: NetcomEval2026*)
--   3) Las 12 tablas normalizadas InnoDB (incluyendo fecha_primera_respuesta,
--      foto_perfil y la llave foránea fk_tickets_parametros_sla)
--   4) Carga base: 3 sedes oficiales, 4 parámetros SLA y 44 áreas clínicas/admin.
--
-- Cómo ejecutar: Abrir este archivo en MySQL Workbench (conectado como root)
--                y pulsar el ícono del rayo amarillo (Execute).
-- ============================================================================

CREATE DATABASE IF NOT EXISTS helpdesk_netcom
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_0900_ai_ci;

CREATE USER IF NOT EXISTS 'netcom_app'@'localhost'
    IDENTIFIED BY 'NetcomEval2026*';

ALTER USER 'netcom_app'@'localhost'
    IDENTIFIED BY 'NetcomEval2026*';

GRANT SELECT, INSERT, UPDATE, DELETE ON helpdesk_netcom.* TO 'netcom_app'@'localhost';
FLUSH PRIVILEGES;

USE helpdesk_netcom;

-- 1. SEDES (RNF-14, RNF-48)
CREATE TABLE IF NOT EXISTS sedes (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL UNIQUE,
    activa BOOLEAN NOT NULL DEFAULT TRUE,
    creado_en DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- 2. AREAS / CONSULTORIOS (RNF-14, RNF-48)
CREATE TABLE IF NOT EXISTS areas (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    sede_id BIGINT NOT NULL,
    nombre VARCHAR(140) NOT NULL,
    activa BOOLEAN NOT NULL DEFAULT TRUE,
    creado_en DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_area_sede UNIQUE (sede_id, nombre),
    CONSTRAINT fk_areas_sede FOREIGN KEY (sede_id) REFERENCES sedes(id)
) ENGINE=InnoDB;

-- 3. PARAMETROS SLA POR PRIORIDAD (RF-40 a RF-42, RNF-11)
CREATE TABLE IF NOT EXISTS parametros_sla (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    prioridad ENUM('BAJA', 'MEDIA', 'ALTA', 'CRITICA') NOT NULL UNIQUE,
    minutos_respuesta INT NOT NULL,
    minutos_resolucion INT NOT NULL,
    porcentaje_alerta_temprana INT NOT NULL DEFAULT 75,
    actualizado_en DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- 4. USUARIOS (RF-01 a RF-08, RF-12 a RF-18, RNF-33, Foto de perfil)
CREATE TABLE IF NOT EXISTS usuarios (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    cedula VARCHAR(20) NOT NULL UNIQUE,
    nombres_apellidos VARCHAR(150) NOT NULL,
    usuario_red VARCHAR(60) NOT NULL UNIQUE,
    correo_institucional VARCHAR(150) NOT NULL UNIQUE,
    sede_id BIGINT NOT NULL,
    area_id BIGINT NOT NULL,
    cargo VARCHAR(100) NOT NULL,
    jefe_inmediato VARCHAR(150) NULL,
    rol ENUM('ADMINISTRADOR_TI', 'INGENIERO_SOPORTE', 'USUARIO_ESTANDAR') NOT NULL,
    clave_hash VARCHAR(255) NOT NULL,
    requiere_cambio_clave BOOLEAN NOT NULL DEFAULT TRUE,
    intentos_fallidos INT NOT NULL DEFAULT 0,
    bloqueado_hasta DATETIME NULL,
    estado ENUM('ACTIVO', 'INACTIVO') NOT NULL DEFAULT 'ACTIVO',
    foto_perfil VARCHAR(255) NULL,
    creado_en DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    actualizado_en DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_usuarios_sede FOREIGN KEY (sede_id) REFERENCES sedes(id),
    CONSTRAINT fk_usuarios_area FOREIGN KEY (area_id) REFERENCES areas(id)
) ENGINE=InnoDB;

-- 5. SOLICITUDES DE RECUPERACION DE ACCESO (RF-09, RF-10, RF-11)
CREATE TABLE IF NOT EXISTS solicitudes_recuperacion (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    codigo_solicitud VARCHAR(20) NOT NULL UNIQUE,
    usuario_id BIGINT NOT NULL,
    usuario_red_reportado VARCHAR(60) NOT NULL,
    cedula_reportada VARCHAR(20) NOT NULL,
    area_reportada VARCHAR(140) NOT NULL,
    estado ENUM('PENDIENTE', 'ATENDIDA', 'RECHAZADA', 'EXPIRADA', 'USADA') NOT NULL DEFAULT 'PENDIENTE',
    codigo_temporal_hash VARCHAR(255) NULL,
    expira_en DATETIME NULL,
    autorizado_por_id BIGINT NULL,
    creado_en DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    procesado_en DATETIME NULL,
    CONSTRAINT fk_rec_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios(id),
    CONSTRAINT fk_rec_autorizador FOREIGN KEY (autorizado_por_id) REFERENCES usuarios(id)
) ENGINE=InnoDB;

-- 6. EQUIPOS DE INVENTARIO (RF-44 a RF-48, RF-51)
CREATE TABLE IF NOT EXISTS equipos (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    codigo_activo VARCHAR(30) NOT NULL UNIQUE,
    hostname VARCHAR(100) NOT NULL,
    serial_placa VARCHAR(120) NULL,
    uuid_sistema VARCHAR(120) NOT NULL UNIQUE,
    placa_base VARCHAR(150) NULL,
    procesador VARCHAR(180) NULL,
    memoria_ram VARCHAR(120) NULL,
    almacenamiento TEXT NULL,
    sistema_operativo VARCHAR(150) NULL,
    direccion_ip VARCHAR(45) NULL,
    direccion_mac VARCHAR(40) NULL,
    sede_id BIGINT NOT NULL,
    area_id BIGINT NULL,
    estado_sincronizacion ENUM(
        'SINCRONIZADO_AL_DIA',
        'AUDITORIA_PENDIENTE',
        'SIN_COMUNICACION',
        'AUDITORIA_CON_ERROR',
        'INTERRUPCION_REPORTADA'
    ) NOT NULL DEFAULT 'AUDITORIA_PENDIENTE',
    ultima_auditoria DATETIME NULL,
    creado_en DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    actualizado_en DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_equipos_sede FOREIGN KEY (sede_id) REFERENCES sedes(id),
    CONSTRAINT fk_equipos_area FOREIGN KEY (area_id) REFERENCES areas(id)
) ENGINE=InnoDB;

-- 7. HISTORIAL DE CAMBIOS DE HARDWARE (RF-49)
CREATE TABLE IF NOT EXISTS historial_cambios_equipo (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    equipo_id BIGINT NOT NULL,
    componente VARCHAR(60) NOT NULL,
    valor_anterior VARCHAR(255) NULL,
    valor_nuevo VARCHAR(255) NULL,
    detectado_en DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_hist_equipo FOREIGN KEY (equipo_id) REFERENCES equipos(id)
) ENGINE=InnoDB;

-- 8. TICKETS DE SOPORTE (RF-19 a RF-37, RF-54 + fecha_primera_respuesta + fk_tickets_parametros_sla)
CREATE TABLE IF NOT EXISTS tickets (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    codigo_ticket VARCHAR(20) NOT NULL UNIQUE,
    solicitante_id BIGINT NOT NULL,
    tecnico_asignado_id BIGINT NULL,
    sede_id BIGINT NOT NULL,
    area_id BIGINT NOT NULL,
    equipo_id BIGINT NULL,
    categoria VARCHAR(80) NOT NULL,
    prioridad_sugerida ENUM('BAJA', 'MEDIA', 'ALTA', 'CRITICA') NOT NULL,
    prioridad_aprobada ENUM('BAJA', 'MEDIA', 'ALTA', 'CRITICA') NOT NULL,
    motivo_cambio_prioridad VARCHAR(300) NULL,
    asunto VARCHAR(180) NOT NULL,
    descripcion TEXT NOT NULL,
    estado ENUM(
        'ABIERTO',
        'EN_PROCESO',
        'PENDIENTE_INFORMACION',
        'RESUELTO',
        'REABIERTO',
        'ANULADO'
    ) NOT NULL DEFAULT 'ABIERTO',
    solucion_aplicada TEXT NULL,
    motivo_anulacion VARCHAR(300) NULL,
    alerta_sla_75_enviada BOOLEAN NOT NULL DEFAULT FALSE,
    alerta_sla_100_enviada BOOLEAN NOT NULL DEFAULT FALSE,
    fecha_creacion DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_asignacion DATETIME NULL,
    fecha_primera_respuesta DATETIME NULL,
    fecha_resolucion DATETIME NULL,
    fecha_limite_sla DATETIME NULL,
    actualizado_en DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_tickets_solicitante FOREIGN KEY (solicitante_id) REFERENCES usuarios(id),
    CONSTRAINT fk_tickets_tecnico FOREIGN KEY (tecnico_asignado_id) REFERENCES usuarios(id),
    CONSTRAINT fk_tickets_sede FOREIGN KEY (sede_id) REFERENCES sedes(id),
    CONSTRAINT fk_tickets_area FOREIGN KEY (area_id) REFERENCES areas(id),
    CONSTRAINT fk_tickets_equipo FOREIGN KEY (equipo_id) REFERENCES equipos(id),
    CONSTRAINT fk_tickets_parametros_sla FOREIGN KEY (prioridad_aprobada) REFERENCES parametros_sla(prioridad),
    INDEX idx_tickets_estado_fecha (estado, fecha_creacion),
    INDEX idx_tickets_solicitante (solicitante_id)
) ENGINE=InnoDB;

-- 9. COMENTARIOS Y NOTAS INTERNAS (RF-25, RF-35, RF-36)
CREATE TABLE IF NOT EXISTS comentarios_ticket (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    ticket_id BIGINT NOT NULL,
    autor_id BIGINT NOT NULL,
    mensaje TEXT NOT NULL,
    es_interno BOOLEAN NOT NULL DEFAULT FALSE,
    creado_en DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_com_ticket FOREIGN KEY (ticket_id) REFERENCES tickets(id),
    CONSTRAINT fk_com_autor FOREIGN KEY (autor_id) REFERENCES usuarios(id)
) ENGINE=InnoDB;

-- 10. EVIDENCIAS ADJUNTAS (RF-21, RF-56, RNF-37)
CREATE TABLE IF NOT EXISTS evidencias_ticket (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    ticket_id BIGINT NOT NULL,
    nombre_original VARCHAR(255) NOT NULL,
    nombre_almacenado VARCHAR(255) NOT NULL UNIQUE,
    ruta_relativa VARCHAR(300) NOT NULL,
    tipo_mime VARCHAR(80) NOT NULL,
    peso_bytes BIGINT NOT NULL,
    subido_por_id BIGINT NOT NULL,
    subido_en DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_peso_max_5mb CHECK (peso_bytes > 0 AND peso_bytes <= 5242880),
    CONSTRAINT fk_evid_ticket FOREIGN KEY (ticket_id) REFERENCES tickets(id),
    CONSTRAINT fk_evid_usuario FOREIGN KEY (subido_por_id) REFERENCES usuarios(id)
) ENGINE=InnoDB;

-- 11. NOTIFICACIONES INTERNAS DEL PORTAL (RF-38, RF-40 a RF-42)
CREATE TABLE IF NOT EXISTS notificaciones (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    usuario_destino_id BIGINT NOT NULL,
    ticket_id BIGINT NULL,
    tipo VARCHAR(50) NOT NULL,
    mensaje VARCHAR(300) NOT NULL,
    leida BOOLEAN NOT NULL DEFAULT FALSE,
    creado_en DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_notif_usuario FOREIGN KEY (usuario_destino_id) REFERENCES usuarios(id),
    CONSTRAINT fk_notif_ticket FOREIGN KEY (ticket_id) REFERENCES tickets(id)
) ENGINE=InnoDB;

-- 12. BITACORA DE AUDITORIA INMODIFICABLE (RF-16, RNF-38)
CREATE TABLE IF NOT EXISTS bitacora_auditoria (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    usuario_id BIGINT NULL,
    accion VARCHAR(80) NOT NULL,
    entidad VARCHAR(60) NOT NULL,
    entidad_id VARCHAR(60) NULL,
    detalle TEXT NOT NULL,
    ip_origen VARCHAR(45) NULL,
    creado_en DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_bitacora_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios(id)
) ENGINE=InnoDB;

-- ============================================================================
-- CARGA BASE: 3 SEDES OFICIALES
-- ============================================================================
INSERT IGNORE INTO sedes (nombre) VALUES
    ('Clínica Girón'),
    ('PAS Nuevo Girón'),
    ('PAS Malpaso');

-- ============================================================================
-- CARGA BASE: 4 PARAMETROS SLA POR PRIORIDAD
-- ============================================================================
INSERT IGNORE INTO parametros_sla (prioridad, minutos_respuesta, minutos_resolucion, porcentaje_alerta_temprana) VALUES
    ('CRITICA', 15, 120, 75),
    ('ALTA',    30, 240, 75),
    ('MEDIA',   60, 480, 75),
    ('BAJA',   120, 1440, 75);

-- ============================================================================
-- CARGA OFICIAL DE 44 AREAS Y CONSULTORIOS (02_datos_areas.sql)
-- ============================================================================

-- SEDE: Clínica Girón (34 áreas)
INSERT IGNORE INTO areas (sede_id, nombre) VALUES
    ((SELECT id FROM sedes WHERE nombre = 'Clínica Girón'), 'Urgencias - Hospitalización'),
    ((SELECT id FROM sedes WHERE nombre = 'Clínica Girón'), 'Urgencias - Observación Adultos'),
    ((SELECT id FROM sedes WHERE nombre = 'Clínica Girón'), 'Urgencias - Sala ERA'),
    ((SELECT id FROM sedes WHERE nombre = 'Clínica Girón'), 'Urgencias - Trauma'),
    ((SELECT id FROM sedes WHERE nombre = 'Clínica Girón'), 'Urgencias - Triage'),
    ((SELECT id FROM sedes WHERE nombre = 'Clínica Girón'), 'Urgencias - Parto'),
    ((SELECT id FROM sedes WHERE nombre = 'Clínica Girón'), 'Urgencias - Pediatría'),
    ((SELECT id FROM sedes WHERE nombre = 'Clínica Girón'), 'Consulta Externa - Vacunación'),
    ((SELECT id FROM sedes WHERE nombre = 'Clínica Girón'), 'Consulta Externa - Laboratorio'),
    ((SELECT id FROM sedes WHERE nombre = 'Clínica Girón'), 'Consulta Externa - Estadística'),
    ((SELECT id FROM sedes WHERE nombre = 'Clínica Girón'), 'Consulta Externa - Nutrición'),
    ((SELECT id FROM sedes WHERE nombre = 'Clínica Girón'), 'Consulta Externa - Prenatal'),
    ((SELECT id FROM sedes WHERE nombre = 'Clínica Girón'), 'Consulta Externa - Psicología'),
    ((SELECT id FROM sedes WHERE nombre = 'Clínica Girón'), 'Consulta Externa - Fisioterapia'),
    ((SELECT id FROM sedes WHERE nombre = 'Clínica Girón'), 'Consulta Externa - Consultorio 1'),
    ((SELECT id FROM sedes WHERE nombre = 'Clínica Girón'), 'Consulta Externa - Consultorio 2'),
    ((SELECT id FROM sedes WHERE nombre = 'Clínica Girón'), 'Consulta Externa - Consultorio 3'),
    ((SELECT id FROM sedes WHERE nombre = 'Clínica Girón'), 'Consulta Externa - Consultorio 4'),
    ((SELECT id FROM sedes WHERE nombre = 'Clínica Girón'), 'Consulta Externa - Consultorio 5'),
    ((SELECT id FROM sedes WHERE nombre = 'Clínica Girón'), 'Consulta Externa - Consultorio 6'),
    ((SELECT id FROM sedes WHERE nombre = 'Clínica Girón'), 'Consulta Externa - Consultorio 7'),
    ((SELECT id FROM sedes WHERE nombre = 'Clínica Girón'), 'Consulta Externa - Consultorio 8'),
    ((SELECT id FROM sedes WHERE nombre = 'Clínica Girón'), 'Consulta Externa - Consultorio 9'),
    ((SELECT id FROM sedes WHERE nombre = 'Clínica Girón'), 'Consulta Externa - Consultorio 10'),
    ((SELECT id FROM sedes WHERE nombre = 'Clínica Girón'), 'Consulta Externa - Cartera'),
    ((SELECT id FROM sedes WHERE nombre = 'Clínica Girón'), 'Almacén'),
    ((SELECT id FROM sedes WHERE nombre = 'Clínica Girón'), 'Administrativo - Gerencia'),
    ((SELECT id FROM sedes WHERE nombre = 'Clínica Girón'), 'Administrativo - Financiera'),
    ((SELECT id FROM sedes WHERE nombre = 'Clínica Girón'), 'Administrativo - Contratación'),
    ((SELECT id FROM sedes WHERE nombre = 'Clínica Girón'), 'Administrativo - Calidad'),
    ((SELECT id FROM sedes WHERE nombre = 'Clínica Girón'), 'Administrativo - SST'),
    ((SELECT id FROM sedes WHERE nombre = 'Clínica Girón'), 'Administrativo - Control Interno'),
    ((SELECT id FROM sedes WHERE nombre = 'Clínica Girón'), 'Administrativo - Tesorería'),
    ((SELECT id FROM sedes WHERE nombre = 'Clínica Girón'), 'Soporte TI');

-- SEDE: PAS Malpaso (3 áreas)
INSERT IGNORE INTO areas (sede_id, nombre) VALUES
    ((SELECT id FROM sedes WHERE nombre = 'PAS Malpaso'), 'PAS Malpaso - Vacunación'),
    ((SELECT id FROM sedes WHERE nombre = 'PAS Malpaso'), 'PAS Malpaso - Consultorio'),
    ((SELECT id FROM sedes WHERE nombre = 'PAS Malpaso'), 'PAS Malpaso - Facturación');

-- SEDE: PAS Nuevo Girón (7 áreas)
INSERT IGNORE INTO areas (sede_id, nombre) VALUES
    ((SELECT id FROM sedes WHERE nombre = 'PAS Nuevo Girón'), 'PAS Nuevo Girón - Vacunación'),
    ((SELECT id FROM sedes WHERE nombre = 'PAS Nuevo Girón'), 'PAS Nuevo Girón - Laboratorio'),
    ((SELECT id FROM sedes WHERE nombre = 'PAS Nuevo Girón'), 'PAS Nuevo Girón - Odontología'),
    ((SELECT id FROM sedes WHERE nombre = 'PAS Nuevo Girón'), 'PAS Nuevo Girón - Consultorio 1'),
    ((SELECT id FROM sedes WHERE nombre = 'PAS Nuevo Girón'), 'PAS Nuevo Girón - Consultorio 2'),
    ((SELECT id FROM sedes WHERE nombre = 'PAS Nuevo Girón'), 'PAS Nuevo Girón - Consultorio 3'),
    ((SELECT id FROM sedes WHERE nombre = 'PAS Nuevo Girón'), 'PAS Nuevo Girón - Facturación');

-- Verificación rápida de instalación
SELECT
    (SELECT COUNT(*) FROM sedes) AS total_sedes,
    (SELECT COUNT(*) FROM areas) AS total_areas,
    (SELECT COUNT(*) FROM parametros_sla) AS total_parametros_sla;
