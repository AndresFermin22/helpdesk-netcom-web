USE helpdesk_netcom;

-- CARGA OFICIAL DE AREAS Y CONSULTORIOS (44 registros - RNF-14, RNF-48)
-- Fuente: docs/referencia-eclipse/src/com/netcom/utilidades/CatalogoClinica.java

-- =========================================================
-- SEDE: Clínica Girón (34 áreas)
-- =========================================================

-- URGENCIAS
INSERT INTO areas (sede_id, nombre) VALUES
    ((SELECT id FROM sedes WHERE nombre = 'Clínica Girón'), 'Urgencias - Hospitalización'),
    ((SELECT id FROM sedes WHERE nombre = 'Clínica Girón'), 'Urgencias - Observación Adultos'),
    ((SELECT id FROM sedes WHERE nombre = 'Clínica Girón'), 'Urgencias - Sala ERA'),
    ((SELECT id FROM sedes WHERE nombre = 'Clínica Girón'), 'Urgencias - Trauma'),
    ((SELECT id FROM sedes WHERE nombre = 'Clínica Girón'), 'Urgencias - Triage'),
    ((SELECT id FROM sedes WHERE nombre = 'Clínica Girón'), 'Urgencias - Parto'),
    ((SELECT id FROM sedes WHERE nombre = 'Clínica Girón'), 'Urgencias - Pediatría');

-- CONSULTA EXTERNA
INSERT INTO areas (sede_id, nombre) VALUES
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
    ((SELECT id FROM sedes WHERE nombre = 'Clínica Girón'), 'Consulta Externa - Cartera');

-- ALMACÉN
INSERT INTO areas (sede_id, nombre) VALUES
    ((SELECT id FROM sedes WHERE nombre = 'Clínica Girón'), 'Almacén');

-- ADMINISTRATIVO
INSERT INTO areas (sede_id, nombre) VALUES
    ((SELECT id FROM sedes WHERE nombre = 'Clínica Girón'), 'Administrativo - Gerencia'),
    ((SELECT id FROM sedes WHERE nombre = 'Clínica Girón'), 'Administrativo - Financiera'),
    ((SELECT id FROM sedes WHERE nombre = 'Clínica Girón'), 'Administrativo - Contratación'),
    ((SELECT id FROM sedes WHERE nombre = 'Clínica Girón'), 'Administrativo - Calidad'),
    ((SELECT id FROM sedes WHERE nombre = 'Clínica Girón'), 'Administrativo - SST'),
    ((SELECT id FROM sedes WHERE nombre = 'Clínica Girón'), 'Administrativo - Control Interno'),
    ((SELECT id FROM sedes WHERE nombre = 'Clínica Girón'), 'Administrativo - Tesorería');

-- TI
INSERT INTO areas (sede_id, nombre) VALUES
    ((SELECT id FROM sedes WHERE nombre = 'Clínica Girón'), 'Soporte TI');

-- =========================================================
-- SEDE: PAS Malpaso (3 áreas)
-- =========================================================
INSERT INTO areas (sede_id, nombre) VALUES
    ((SELECT id FROM sedes WHERE nombre = 'PAS Malpaso'), 'PAS Malpaso - Vacunación'),
    ((SELECT id FROM sedes WHERE nombre = 'PAS Malpaso'), 'PAS Malpaso - Consultorio'),
    ((SELECT id FROM sedes WHERE nombre = 'PAS Malpaso'), 'PAS Malpaso - Facturación');

-- =========================================================
-- SEDE: PAS Nuevo Girón (7 áreas)
-- =========================================================
INSERT INTO areas (sede_id, nombre) VALUES
    ((SELECT id FROM sedes WHERE nombre = 'PAS Nuevo Girón'), 'PAS Nuevo Girón - Vacunación'),
    ((SELECT id FROM sedes WHERE nombre = 'PAS Nuevo Girón'), 'PAS Nuevo Girón - Laboratorio'),
    ((SELECT id FROM sedes WHERE nombre = 'PAS Nuevo Girón'), 'PAS Nuevo Girón - Odontología'),
    ((SELECT id FROM sedes WHERE nombre = 'PAS Nuevo Girón'), 'PAS Nuevo Girón - Consultorio 1'),
    ((SELECT id FROM sedes WHERE nombre = 'PAS Nuevo Girón'), 'PAS Nuevo Girón - Consultorio 2'),
    ((SELECT id FROM sedes WHERE nombre = 'PAS Nuevo Girón'), 'PAS Nuevo Girón - Consultorio 3'),
    ((SELECT id FROM sedes WHERE nombre = 'PAS Nuevo Girón'), 'PAS Nuevo Girón - Facturación');
