-- ============================================================================
-- Migración 05: Columna foto_perfil en tabla usuarios
-- Plataforma Valforyen — NETCOM Ingeniería S.A.S. (Clínica Girón)
-- Ejecutar en MySQL Workbench ANTES de iniciar Spring Boot (ddl-auto=validate).
-- ============================================================================

USE helpdesk_netcom;

ALTER TABLE usuarios
    ADD COLUMN foto_perfil VARCHAR(255) NULL AFTER estado;

-- Verificación rápida de estructura (opcional)
SHOW COLUMNS FROM usuarios LIKE 'foto_perfil';
