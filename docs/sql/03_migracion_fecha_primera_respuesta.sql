-- ============================================================================
-- Migración 03: Columna fecha_primera_respuesta en tabla tickets (RF-31, RF-54)
-- Plataforma Valforyen — NETCOM Ingeniería S.A.S. (Clínica Girón)
-- Ejecutar en MySQL Workbench ANTES de iniciar Spring Boot (ddl-auto=validate).
-- ============================================================================

USE helpdesk_netcom;

ALTER TABLE tickets
    ADD COLUMN fecha_primera_respuesta DATETIME NULL AFTER fecha_asignacion;

-- Verificación rápida de estructura (opcional)
SHOW COLUMNS FROM tickets LIKE 'fecha_primera_respuesta';

USE helpdesk_netcom;
ALTER TABLE tickets
  ADD COLUMN fecha_primera_respuesta DATETIME NULL AFTER fecha_asignacion;
DESCRIBE tickets;