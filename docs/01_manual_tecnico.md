# 01. Manual Técnico y de Arquitectura — Plataforma Valforyen

**Producto:** Plataforma Valforyen — Mesa de Ayuda e Inventario TI  
**Implementación:** NETCOM Ingeniería S.A.S. — Clínica Girón  
**Versión tecnológica:** Java 21 LTS · Spring Boot 4.2.0 · Spring Security · Hibernate/JPA · MySQL 8 · Thymeleaf · Java Swing

---

## 1. Arquitectura General del Sistema

La plataforma implementa una **arquitectura en capas** en el servidor central (`helpdesk-web`) acoplada mediante API REST JSON/HTTP Basic con un **agente cliente nativo Windows** (`agente-inventario`):

```text
┌─────────────────────────────┐         ┌──────────────────────────────────────┐
│  Navegadores Web (3 Sedes)  │         │  Agente Local Windows (Java Swing)   │
│  Escritorio + Móvil Campo   │         │  agente-inventario-1.0.0.jar         │
│  Chrome / Edge / Firefox    │         │  PowerShell CIM / WMI (Hardware/Red) │
└──────────────┬──────────────┘         └──────────────────┬───────────────────┘
               │ HTTP(S) + Sesión + CSRF                   │ HTTP(S) REST JSON
               │ (HTML Thymeleaf SSR)                      │ Basic Auth Stateless
               ▼                                           ▼
┌──────────────────────────────────────────────────────────────────────────────┐
│                     PORTAL WEB VALFORYEN (helpdesk-web)                      │
│  ┌────────────────────────────────────────────────────────────────────────┐  │
│  │ Capa de Seguridad Dual (SecurityConfig)                                │  │
│  │  • @Order(1): /api/agente/**  (Stateless, HTTP Basic, TI/Admin)        │  │
│  │  • @Order(2): Portal Web      (Sesión 15m, CSRF, RBAC, Interceptor)    │  │
│  └────────────────────────────────────────────────────────────────────────┘  │
│  ┌──────────────────────┐  ┌──────────────────────────┐  ┌────────────────┐  │
│  │ Controladores (14)   │→ │ Servicios @Transactional │→ │ Repositorios   │  │
│  │ MVC + REST + Advice  │  │ Negocio / KPIs / Export  │  │ JPA (12)       │  │
│  └──────────────────────┘  └──────────────────────────┘  └───────┬────────┘  │
│  ┌────────────────────────────────────────────────────────────┐  │           │
│  │ Tareas Programadas (@Scheduled)                            │  │           │
│  │  • SlaMonitorScheduler (cada 60 s: alertas 75% / 100%)     │  │           │
│  │  • InventarioMonitorScheduler (cada 6 h: sin comunicación) │  │           │
│  └────────────────────────────────────────────────────────────┘  │           │
└──────────────────────────────────────────────────────────────────┼───────────┘
                                                                   ▼
                   ┌─────────────────────────┐    ┌────────────────────────────┐
                   │   MySQL 8 (InnoDB)      │    │ Sistema de Archivos Local  │
                   │   BD: helpdesk_netcom   │    │ uploads/evidencias/ (UUID) │
                   │   12 tablas normalizadas│    │ (fuera de static/)         │
                   └─────────────────────────┘    └────────────────────────────┘
```

---

## 2. Organización de Paquetes (`com.netcom.helpdesk`)

| Paquete | Responsabilidad | Clases principales |
|---|---|---|
| `config` | Seguridad HTTP, MVC, BCrypt y semilla inicial | `SecurityConfig`, `WebMvcConfig`, `PasswordConfig`, `DataInitializer` |
| `security` | Identidad autenticada, bloqueo por intentos y cambio obligatorio de clave | `UsuarioPrincipal`, `CustomUserDetailsService`, `CustomAuthSuccessHandler`, `CustomAuthFailureHandler`, `CambioClaveObligatorioInterceptor` |
| `controller` | Controladores MVC Thymeleaf, REST del agente y manejo global de navbar/errores | `AuthController`, `HomeController`, `PerfilController`, `AdminUsuarioController`, `RecuperacionAccesoController`, `TicketSolicitanteController`, `TicketTiController`, `TicketDetalleController`, `EvidenciaController`, `NotificacionController`, `InventarioTiController`, `AgenteInventarioApiController`, `DashboardController`, `ReporteController`, `GlobalNavbarAdvice` |
| `service` | Lógica de negocio transaccional (`@Transactional`), validaciones, exportaciones y auditoría | `UsuarioService`, `CambioClaveService`, `RecuperacionAccesoService`, `TicketService`, `EvidenciaService`, `ValidadorArchivosService`, `NotificacionService`, `InventarioService`, `DashboardService`, `ReporteExportService`, `BitacoraService` |
| `repository` | Acceso a datos JPA parametrizado con `JOIN FETCH` y `@EntityGraph` (`open-in-view=false`) | `SedeRepository`, `AreaRepository`, `ParametroSlaRepository`, `UsuarioRepository`, `SolicitudRecuperacionRepository`, `EquipoRepository`, `HistorialCambioEquipoRepository`, `TicketRepository`, `ComentarioTicketRepository`, `EvidenciaTicketRepository`, `NotificacionRepository`, `BitacoraAuditoriaRepository` |
| `entity` | Mapeo ORM 1:1 contra las 12 tablas SQL (`ddl-auto=validate`) y 5 enums | `Sede`, `Area`, `ParametroSla`, `Usuario`, `SolicitudRecuperacion`, `Equipo`, `HistorialCambioEquipo`, `Ticket`, `ComentarioTicket`, `EvidenciaTicket`, `Notificacion`, `BitacoraAuditoria`, `RolUsuario`, `EstadoUsuario`, `EstadoRecuperacion`, `EstadoSincronizacion`, `PrioridadTicket`, `EstadoTicket` |
| `dto` | Objetos de transferencia, formularios validados y paginación | `UsuarioFormDto`, `TicketRegistroFormDto`, `PerfilUsuarioDto`, `PaginaResultado<T>`, `AgenteCatalogosResponseDto`, `AgenteSincronizacionRequestDto`, `AgenteSincronizacionResponseDto`, `AgenteEstadoRequestDto` |
| `scheduler` | Motores automáticos en segundo plano (`@EnableScheduling`) | `SlaMonitorScheduler`, `InventarioMonitorScheduler` |

---

## 3. Controles de Seguridad Implementados

### 3.1 Seguridad Dual en `SecurityConfig`
- **Cadena 1 (`@Order(1)` — `apiAgenteSecurityFilterChain`):**
  - Aplica exclusivamente a `/api/agente/**`.
  - `SessionCreationPolicy.STATELESS`, `csrf.disable()` (API REST no basada en cookies), autenticación `httpBasic`.
  - Exige rol `ADMINISTRADOR_TI` o `INGENIERO_SOPORTE` (devuelve HTTP `401` sin credenciales y HTTP `403` si intenta autenticar un `USUARIO_ESTANDAR`).
- **Cadena 2 (`@Order(2)` — `webSecurityFilterChain`):**
  - Sesiones HTTP gestionadas explícitamente con `HttpSessionSecurityContextRepository`, cookie `HttpOnly=true` y protección **CSRF activa** en todos los formularios `POST`.
  - Rutas públicas: `/login`, `/recuperar-acceso`, `/restablecer-clave`, `/css/**`, `/img/**`, `/error`.
  - Matriz RBAC estricta en servidor:
    * `/admin/recuperaciones/**` → `ADMINISTRADOR_TI`, `INGENIERO_SOPORTE` (`RF-07`, `RF-10`).
    * `/admin/**` → **Exclusivo `ADMINISTRADOR_TI`** (`RF-08`, `RF-12`..`RF-17`).
    * `/ti/dashboard/**` → **Exclusivo `ADMINISTRADOR_TI`** (`RF-08`, `RF-54`..`RF-57`), declarado **antes** de `/ti/**`.
    * `/ti/**` → `ADMINISTRADOR_TI`, `INGENIERO_SOPORTE` (`RF-07`, bandeja global, inventario, reportes).
    * `/mis-tickets/**`, `/tickets/**`, `/notificaciones/**`, `/evidencias/**`, `/perfil/**`, `/cambiar-clave` → usuarios autenticados con validación de propiedad por registro en capa de servicio (`RNF-32`).

### 3.2 Autenticación, Bloqueo y Política de Contraseñas
- **Cifrado irreversible (`RNF-33`):** `BCryptPasswordEncoder` aplicado tanto a `usuarios.clave_hash` como a `solicitudes_recuperacion.codigo_temporal_hash`.
- **Mensaje único de rechazo (`RF-01`):** ante usuario inexistente, inactivo o clave incorrecta se muestra únicamente *"Usuario o contraseña incorrectos."*
- **Bloqueo al 5.º intento fallido (`RF-04`):** `CustomAuthFailureHandler` incrementa `intentos_fallidos` en `usuarios`. Al alcanzar 5 fallos consecutivos fija `bloqueado_hasta = ahora + 15 minutos`, registra `CUENTA_BLOQUEADA` en bitácora y `UsuarioPrincipal.isAccountNonLocked()` impide el ingreso hasta vencer el plazo, restableciéndose automáticamente al expirar.
- **Cambio obligatorio de clave (`RF-05`):** `CambioClaveObligatorioInterceptor` (registrado en `WebMvcConfig`) intercepta cualquier ruta cuando `requiereCambioClave == true` y fuerza redirección a `/cambiar-clave` hasta guardar una clave válida (mínimo 8 caracteres, mayúscula, minúscula, número, símbolo y distinta a la actual).
- **Expiración por inactividad (`RF-02`, `RNF-12`):** `server.servlet.session.timeout=15m` y `invalidSessionUrl("/login?expired")`.

### 3.3 Integridad de Datos, Archivos y Privacidad
- **Cero `LazyInitializationException` (`open-in-view=false`):** todas las asociaciones `@ManyToOne` son `FetchType.LAZY`; cada consulta carga explícitamente las asociaciones requeridas con `JOIN FETCH`, `@EntityGraph` o proyecta a `record` DTOs planos.
- **Aislamiento de notas internas (`RF-25`, `RF-35`):** `TicketService.obtenerExpedienteCompleto()` consulta `findByTicketIdAndEsInternoFalseOrderByCreadoEnAsc()` para solicitantes, forzando en servidor que las notas internas nunca se envíen a la vista ni disparen notificaciones al solicitante.
- **Validación de evidencias con Magic Bytes (`RF-21`, `RNF-36`, `RNF-37`):** `ValidadorArchivosService` verifica simultáneamente:
  1. Archivo no vacío y peso `<= 5.242.880 bytes` (5,00 MB; también limitado por `spring.servlet.multipart.max-file-size=5MB` y `CONSTRAINT chk_peso_max_5mb` en MySQL).
  2. Extensión permitida: `.jpg`, `.jpeg`, `.png`, `.pdf`.
  3. Cabecera binaria real (*Magic Bytes*): `FF D8 FF` (JPG/JPEG), `89 50 4E 47 0D 0A 1A 0A` (PNG) y `25 50 44 46` (`%PDF`).
  4. Almacenamiento fuera de `static/` en `uploads/evidencias/` con nombre `UUID + extensión`, protección contra *Path Traversal* (`destino.startsWith(directorioBase)`) y descarga autorizada con `Content-Disposition: attachment` y `X-Content-Type-Options: nosniff`.
- **Privacidad Ley 1581 de 2012 (`RNF-39`, `RF-53`):** los reportes de tickets y hojas de vida exportados por `INGENIERO_SOPORTE` omiten la columna de cédula; en `/admin/recuperaciones` la cédula se enmascara (`****1234`) para `INGENIERO_SOPORTE` y se muestra completa solo a `ADMINISTRADOR_TI`.
- **Bitácora inmodificable (`RNF-38`):** `BitacoraService` solo realiza inserciones (`INSERT`) en `bitacora_auditoria` con actor, acción, entidad, ID, detalle, IP origen y fecha/hora; no existen operaciones de edición ni borrado en `BitacoraAuditoriaRepository`.

---

## 4. Motores Automáticos, Paginación y API REST

### 4.1 Motor Automático de Alertas SLA (`SlaMonitorScheduler`)
- Ejecuta `@Scheduled(fixedDelay = 60000)` cada 60 segundos sobre tickets activos (`ABIERTO`, `EN_PROCESO`, `PENDIENTE_INFORMACION`, `REABIERTO`) con `fecha_limite_sla IS NOT NULL`.
- Lee los umbrales configurados en `parametros_sla` (por defecto `75%`).
- **Alerta Preventiva (`SLA_75`):** al alcanzar `>= umbral%` del tiempo límite, marca `alerta_sla_75_enviada = true`, notifica al técnico asignado y a todos los `ADMINISTRADOR_TI` activos y registra `ALERTA_SLA_75` en bitácora.
- **Alerta de Vencimiento (`SLA_100`):** al cumplirse o superarse `fecha_limite_sla`, marca `alerta_sla_100_enviada = true` y `alerta_sla_75_enviada = true`, notifica al técnico y a todos los `ADMINISTRADOR_TI`, y registra `ALERTA_SLA_100` en bitácora.

### 4.2 Monitor de Equipos Sin Comunicación (`InventarioMonitorScheduler`)
- Ejecuta `@Scheduled(fixedDelay = 21600000)` cada 6 horas.
- Detecta equipos en estado `SINCRONIZADO_AL_DIA` cuya `ultima_auditoria` supera 30 días de antigüedad, los transiciona a `SIN_COMUNICACION`, notifica a TI y audita en bitácora.

### 4.3 Detección Preventiva de Duplicados (`RF-23`)
- Antes de crear un ticket, `TicketService.buscarPosiblesDuplicados()` consulta tickets activos de los últimos **30 minutos** en la misma categoría creados por el mismo solicitante o en la misma área, evaluando similitud normalizada de asunto (sin tildes, minúsculas y palabras clave significativas). Si detecta coincidencias muestra aviso preventivo con enlaces a los tickets existentes y permite cancelar o confirmar la creación (`confirmarDuplicado=true`).

### 4.4 Paginación (`RNF-05`)
- `PaginaResultado<T>` centraliza la paginación inmutable en los 4 listados principales (`/admin/usuarios`, `/mis-tickets`, `/ti/bandeja`, `/ti/inventario`), soportando **25, 50 o 100 registros por página** (`TAMANO_MAXIMO = 100`) y preservando todos los filtros activos al navegar entre páginas.

### 4.5 Endpoints REST del Agente Local (`/api/agente/**`)

| Método | Ruta | Descripción | Respuesta |
|---|---|---|---|
| `GET` | `/api/agente/catalogos` | Devuelve sedes y áreas activas para poblar selectores del agente Swing | `200 OK` (`AgenteCatalogosResponseDto`) |
| `POST` | `/api/agente/sincronizar` | Recibe ficha de hardware, deduplica por `uuidSistema` (`EQ-0001`...), detecta cambios en `historial_cambios_equipo` y alerta a TI | `201 Created` (nuevo) / `200 OK` (actualizado) |
| `POST` | `/api/agente/estado` | Registra incidentes de auditoría (`AUDITORIA_CON_ERROR`, `INTERRUPCION_REPORTADA`, etc.) en el equipo y en bitácora | `200 OK` |

---

## 5. Flujo de Trabajo Git y Comandos Maven

### Estrategia de ramas recomendada
- `main`: rama estable lista para entrega / producción.
- `develop`: rama de integración de módulos verificados.
- `feature/<modulo>`: desarrollo aislado por bloque funcional (ej. `feature/dashboard-kpis`, `feature/agente-inventario`), integrado mediante Pull Request tras verificar `BUILD SUCCESS`.

### Comandos principales (PowerShell)

```powershell
# Compilar y validar pruebas del portal web
.\mvnw.cmd clean test-compile

# Ejecutar pruebas automatizadas
.\mvnw.cmd test

# Arrancar el portal web en puerto 8080 (accesible en red local vía 0.0.0.0)
.\mvnw.cmd spring-boot:run

# Empaquetar el portal web en JAR ejecutable
.\mvnw.cmd clean package -DskipTests

# Compilar y empaquetar el Agente Local de Inventario (Swing)
.\mvnw.cmd -f agente-inventario\pom.xml clean package

# Ejecutar el Agente Local de Inventario
java -jar agente-inventario\target\agente-inventario-1.0.0.jar
```
