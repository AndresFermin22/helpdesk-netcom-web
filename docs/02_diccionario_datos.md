# 02. Diccionario de Datos — Base de Datos `helpdesk_netcom`

**Producto:** Plataforma Valforyen — Mesa de Ayuda e Inventario TI (NETCOM Ingeniería S.A.S. / Clínica Girón)  
**Motor:** MySQL 8 · **Engine:** `InnoDB` · **Charset / Collation:** `utf8mb4` / `utf8mb4_0900_ai_ci`  
**Scripts fuente:** [00_instalacion_completa_valforyen.sql](sql/00_instalacion_completa_valforyen.sql) *(instalación consolidada en 1 clic)* y respaldos históricos [01_esquema_helpdesk_netcom.sql](sql/01_esquema_helpdesk_netcom.sql), [02_datos_areas.sql](sql/02_datos_areas.sql), [03_migracion_fecha_primera_respuesta.sql](sql/03_migracion_fecha_primera_respuesta.sql), [05_migracion_foto_perfil.sql](sql/05_migracion_foto_perfil.sql).  
**Validación ORM:** `spring.jpa.hibernate.ddl-auto=validate` (coincidencia estricta 1:1 con las 12 entidades JPA).

---

## Política General de Integridad y Baja Lógica (`RNF-18`, `RNF-20`)

- **Cero borrados físicos (`DELETE`):** ninguna entidad transaccional ni de auditoría se elimina físicamente de la base de datos.
  - Los colaboradores inhabilitados pasan a `usuarios.estado = 'INACTIVO'` conservando sus tickets históricos y registros de bitácora (`RF-17`).
  - Los tickets improcedentes o duplicados pasan a `tickets.estado = 'ANULADO'` con `motivo_anulacion` obligatorio, saliendo de las colas activas y estadísticas sin perder trazabilidad (`RF-37`).
  - La tabla `bitacora_auditoria` opera estrictamente bajo modalidad *append-only* (`INSERT` únicamente) durante un periodo mínimo de retención de 5 años (`RNF-20`, `RNF-38`).
- **Snapshot histórico en `tickets`:** cada ticket almacena su propia `sede_id` y `area_id` al momento de creación para que traslados futuros del colaborador no alteren estadísticas históricas (`RF-15`).

---

## 1. Tabla `sedes`
Catálogo maestro de sedes institucionales (carga base: *Clínica Girón*, *PAS Nuevo Girón*, *PAS Malpaso*).

| Columna | Tipo | Nulo | Default | Restricciones | Descripción |
|---|---|---|---|---|---|
| `id` | `BIGINT` | NO | `AUTO_INCREMENT` | `PK` | Identificador único de la sede. |
| `nombre` | `VARCHAR(100)` | NO | — | `UNIQUE` | Nombre oficial de la sede institucional. |
| `activa` | `BOOLEAN` | NO | `TRUE` | — | Indicador lógico de vigencia de la sede. |
| `creado_en` | `DATETIME` | NO | `CURRENT_TIMESTAMP` | — | Fecha y hora de registro. |

---

## 2. Tabla `areas`
Catálogo de áreas clínicas, consultorios y dependencias administrativas asociadas a cada sede (44 registros oficiales).

| Columna | Tipo | Nulo | Default | Restricciones | Descripción |
|---|---|---|---|---|---|
| `id` | `BIGINT` | NO | `AUTO_INCREMENT` | `PK` | Identificador único del área. |
| `sede_id` | `BIGINT` | NO | — | `FK → sedes(id)` (`fk_areas_sede`), `UNIQUE(sede_id, nombre)` (`uq_area_sede`) | Sede a la que pertenece el área. |
| `nombre` | `VARCHAR(140)` | NO | — | `UNIQUE(sede_id, nombre)` (`uq_area_sede`) | Nombre del área o consultorio. |
| `activa` | `BOOLEAN` | NO | `TRUE` | — | Indicador lógico de vigencia del área. |
| `creado_en` | `DATETIME` | NO | `CURRENT_TIMESTAMP` | — | Fecha y hora de registro. |

---

## 3. Tabla `parametros_sla`
Tiempos meta de respuesta, resolución y porcentaje de alerta temprana parametrizados por nivel de prioridad (`CRITICA`: 15/120 min, `ALTA`: 30/240 min, `MEDIA`: 60/480 min, `BAJA`: 120/1440 min; umbral 75%).

| Columna | Tipo | Nulo | Default | Restricciones | Descripción |
|---|---|---|---|---|---|
| `id` | `BIGINT` | NO | `AUTO_INCREMENT` | `PK` | Identificador único del parámetro SLA. |
| `prioridad` | `ENUM('BAJA','MEDIA','ALTA','CRITICA')` | NO | — | `UNIQUE` | Nivel de prioridad asociado. |
| `minutos_respuesta` | `INT` | NO | — | — | Tiempo objetivo de primera respuesta (minutos). |
| `minutos_resolucion` | `INT` | NO | — | — | Tiempo máximo objetivo de resolución (minutos). |
| `porcentaje_alerta_temprana` | `INT` | NO | `75` | — | Porcentaje de consumo SLA que dispara la alerta preventiva. |
| `actualizado_en` | `DATETIME` | NO | `CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP` | — | Última actualización del parámetro. |

---

## 4. Tabla `usuarios`
Directorio institucional de colaboradores con credenciales cifradas (BCrypt), rol RBAC, control de bloqueos y estado lógico.

| Columna | Tipo | Nulo | Default | Restricciones | Descripción |
|---|---|---|---|---|---|
| `id` | `BIGINT` | NO | `AUTO_INCREMENT` | `PK` | Identificador único del colaborador. |
| `cedula` | `VARCHAR(20)` | NO | — | `UNIQUE` | Número de documento de identidad (solo dígitos). |
| `nombres_apellidos` | `VARCHAR(150)` | NO | — | — | Nombre completo del colaborador. |
| `usuario_red` | `VARCHAR(60)` | NO | — | `UNIQUE` | Identificador de acceso institucional (login). |
| `correo_institucional` | `VARCHAR(150)` | NO | — | `UNIQUE` | Correo electrónico corporativo. |
| `sede_id` | `BIGINT` | NO | — | `FK → sedes(id)` (`fk_usuarios_sede`) | Sede actual de ubicación laboral. |
| `area_id` | `BIGINT` | NO | — | `FK → areas(id)` (`fk_usuarios_area`) | Área clínica o administrativa actual. |
| `cargo` | `VARCHAR(100)` | NO | — | — | Cargo desempeñado en la clínica. |
| `jefe_inmediato` | `VARCHAR(150)` | SÍ | `NULL` | — | Nombre o cargo del jefe inmediato (opcional). |
| `rol` | `ENUM('ADMINISTRADOR_TI','INGENIERO_SOPORTE','USUARIO_ESTANDAR')` | NO | — | — | Perfil de permisos RBAC en el portal. |
| `clave_hash` | `VARCHAR(255)` | NO | — | — | Hash irreversible BCrypt de la contraseña personal. |
| `requiere_cambio_clave` | `BOOLEAN` | NO | `TRUE` | — | Fuerza pantalla `/cambiar-clave` en el siguiente inicio de sesión (`RF-05`). |
| `intentos_fallidos` | `INT` | NO | `0` | — | Contador consecutivo de accesos fallidos (`RF-04`). |
| `bloqueado_hasta` | `DATETIME` | SÍ | `NULL` | — | Fecha/hora fin del bloqueo temporal de 15 min. |
| `estado` | `ENUM('ACTIVO','INACTIVO')` | NO | `'ACTIVO'` | — | Estado de acceso (baja lógica `INACTIVO`). |
| `foto_perfil` | `VARCHAR(255)` | SÍ | `NULL` | — | Nombre UUID del archivo de foto de perfil almacenado en `uploads/perfiles/` (migración `05`). |
| `creado_en` | `DATETIME` | NO | `CURRENT_TIMESTAMP` | — | Fecha y hora de creación de cuenta. |
| `actualizado_en` | `DATETIME` | NO | `CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP` | — | Última actualización de la cuenta. |

---

## 5. Tabla `solicitudes_recuperacion`
Controla el flujo auditado de recuperación de acceso con códigos temporales de un solo uso vigentes por 30 minutos (`RF-09` a `RF-11`).

| Columna | Tipo | Nulo | Default | Restricciones | Descripción |
|---|---|---|---|---|---|
| `id` | `BIGINT` | NO | `AUTO_INCREMENT` | `PK` | Identificador único de la solicitud. |
| `codigo_solicitud` | `VARCHAR(20)` | NO | — | `UNIQUE` | Código consecutivo visible (`REC-001`, `REC-002`...). |
| `usuario_id` | `BIGINT` | NO | — | `FK → usuarios(id)` (`fk_rec_usuario`) | Cuenta solicitante del restablecimiento. |
| `usuario_red_reportado` | `VARCHAR(60)` | NO | — | — | Usuario de red ingresado en el formulario público. |
| `cedula_reportada` | `VARCHAR(20)` | NO | — | — | Cédula ingresada para verificación de identidad. |
| `area_reportada` | `VARCHAR(140)` | NO | — | — | Área clínica reportada por el solicitante. |
| `estado` | `ENUM('PENDIENTE','ATENDIDA','RECHAZADA','EXPIRADA','USADA')` | NO | `'PENDIENTE'` | — | Ciclo de vida de la solicitud de recuperación. |
| `codigo_temporal_hash` | `VARCHAR(255)` | SÍ | `NULL` | — | Hash BCrypt del código temporal de 8 caracteres. |
| `expira_en` | `DATETIME` | SÍ | `NULL` | — | Fecha/hora límite de vigencia (30 min desde aprobación). |
| `autorizado_por_id` | `BIGINT` | SÍ | `NULL` | `FK → usuarios(id)` (`fk_rec_autorizador`) | Técnico o Administrador TI que aprobó/rechazó. |
| `creado_en` | `DATETIME` | NO | `CURRENT_TIMESTAMP` | — | Fecha y hora de radicación. |
| `procesado_en` | `DATETIME` | SÍ | `NULL` | — | Fecha y hora de aprobación, rechazo o uso. |

---

## 6. Tabla `equipos`
Inventario centralizado de computadores de las tres sedes sincronizados por el Agente Local Windows (`RF-44` a `RF-51`).

| Columna | Tipo | Nulo | Default | Restricciones | Descripción |
|---|---|---|---|---|---|
| `id` | `BIGINT` | NO | `AUTO_INCREMENT` | `PK` | Identificador único interno del activo. |
| `codigo_activo` | `VARCHAR(30)` | NO | — | `UNIQUE` | Código institucional consecutivo (`EQ-0001`...); editable solo por Admin TI. |
| `hostname` | `VARCHAR(100)` | NO | — | — | Nombre del computador en la red Windows. |
| `serial_placa` | `VARCHAR(120)` | SÍ | `NULL` | — | Serial de placa base/BIOS o `"NO DISPONIBLE"`. |
| `uuid_sistema` | `VARCHAR(120)` | NO | — | `UNIQUE` | UUID SMBIOS único usado para deduplicación sin duplicar activos (`RF-48`). |
| `placa_base` | `VARCHAR(150)` | SÍ | `NULL` | — | Fabricante y modelo de placa base. |
| `procesador` | `VARCHAR(180)` | SÍ | `NULL` | — | Modelo de procesador (CPU). |
| `memoria_ram` | `VARCHAR(120)` | SÍ | `NULL` | — | Capacidad total y tipo de memoria RAM. |
| `almacenamiento` | `TEXT` | SÍ | `NULL` | — | Detalle de discos (capacidad y tipo SSD/HDD). |
| `sistema_operativo` | `VARCHAR(150)` | SÍ | `NULL` | — | Edición y versión de Windows. |
| `direccion_ip` | `VARCHAR(45)` | SÍ | `NULL` | — | Dirección IPv4 reportada en la última auditoría. |
| `direccion_mac` | `VARCHAR(40)` | SÍ | `NULL` | — | Dirección física MAC del adaptador principal. |
| `sede_id` | `BIGINT` | NO | — | `FK → sedes(id)` (`fk_equipos_sede`) | Sede física donde opera el computador. |
| `area_id` | `BIGINT` | SÍ | `NULL` | `FK → areas(id)` (`fk_equipos_area`) | Área o consultorio asignado (opcional). |
| `estado_sincronizacion` | `ENUM('SINCRONIZADO_AL_DIA','AUDITORIA_PENDIENTE','SIN_COMUNICACION','AUDITORIA_CON_ERROR','INTERRUPCION_REPORTADA')` | NO | `'AUDITORIA_PENDIENTE'` | — | Clasificación oficial de 5 estados de sincronización (`RF-47`). |
| `ultima_auditoria` | `DATETIME` | SÍ | `NULL` | — | Fecha/hora de la última sincronización exitosa. |
| `creado_en` | `DATETIME` | NO | `CURRENT_TIMESTAMP` | — | Fecha y hora de alta inicial. |
| `actualizado_en` | `DATETIME` | NO | `CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP` | — | Última actualización de la ficha. |

---

## 7. Tabla `historial_cambios_equipo`
Hoja de vida automática de cambios en componentes de hardware, red, ubicación o código de activo (`RF-49`, `RF-51`).

| Columna | Tipo | Nulo | Default | Restricciones | Descripción |
|---|---|---|---|---|---|
| `id` | `BIGINT` | NO | `AUTO_INCREMENT` | `PK` | Identificador único del evento de cambio. |
| `equipo_id` | `BIGINT` | NO | — | `FK → equipos(id)` (`fk_hist_equipo`) | Equipo afectado por la alteración. |
| `componente` | `VARCHAR(60)` | NO | — | — | Componente modificado (ej. `Memoria RAM`, `Procesador`, `Almacenamiento`, `Ubicación (Sede/Área)`, `Código de Activo Institucional`). |
| `valor_anterior` | `VARCHAR(255)` | SÍ | `NULL` | — | Valor registrado antes de la auditoría o edición. |
| `valor_nuevo` | `VARCHAR(255)` | SÍ | `NULL` | — | Nuevo valor detectado o asignado. |
| `detectado_en` | `DATETIME` | NO | `CURRENT_TIMESTAMP` | — | Fecha y hora de detección. |

---

## 8. Tabla `tickets`
Núcleo transaccional de incidencias de mesa de ayuda, prioridades, SLA, solución, anulación y tiempos de atención (`RF-19` a `RF-37`, `RF-54`).

| Columna | Tipo | Nulo | Default | Restricciones | Descripción |
|---|---|---|---|---|---|
| `id` | `BIGINT` | NO | `AUTO_INCREMENT` | `PK` | Identificador interno del ticket. |
| `codigo_ticket` | `VARCHAR(20)` | NO | — | `UNIQUE` | Código consecutivo irrepetible (`TK-0001`...). |
| `solicitante_id` | `BIGINT` | NO | — | `FK → usuarios(id)` (`fk_tickets_solicitante`), `INDEX idx_tickets_solicitante` | Colaborador titular del reporte. |
| `tecnico_asignado_id` | `BIGINT` | SÍ | `NULL` | `FK → usuarios(id)` (`fk_tickets_tecnico`) | Ingeniero o Admin TI responsable de la atención. |
| `sede_id` | `BIGINT` | NO | — | `FK → sedes(id)` (`fk_tickets_sede`) | Snapshot de la sede del solicitante al crear el ticket (`RF-15`). |
| `area_id` | `BIGINT` | NO | — | `FK → areas(id)` (`fk_tickets_area`) | Snapshot del área clínica al crear el ticket (`RF-15`). |
| `equipo_id` | `BIGINT` | SÍ | `NULL` | `FK → equipos(id)` (`fk_tickets_equipo`) | Computador del inventario vinculado al incidente (`RF-33`). |
| `categoria` | `VARCHAR(80)` | NO | — | — | Categoría técnica del fallo (ajustable con motivo por TI). |
| `prioridad_sugerida` | `ENUM('BAJA','MEDIA','ALTA','CRITICA')` | NO | — | — | Prioridad inicial seleccionada por el solicitante (`RF-20`). |
| `prioridad_aprobada` | `ENUM('BAJA','MEDIA','ALTA','CRITICA')` | NO | — | `FK → parametros_sla(prioridad)` (`fk_tickets_parametros_sla`) | Prioridad vigente validada por TI que rige el SLA (`RF-32`). |
| `motivo_cambio_prioridad` | `VARCHAR(300)` | SÍ | `NULL` | — | Justificación del último ajuste de prioridad. |
| `asunto` | `VARCHAR(180)` | NO | — | — | Título breve del incidente. |
| `descripcion` | `TEXT` | NO | — | — | Detalle completo del fallo reportado. |
| `estado` | `ENUM('ABIERTO','EN_PROCESO','PENDIENTE_INFORMACION','RESUELTO','REABIERTO','ANULADO')` | NO | `'ABIERTO'` | `INDEX idx_tickets_estado_fecha(estado, fecha_creacion)` | Estado operativo del ciclo de vida (`RF-34`). |
| `solucion_aplicada` | `TEXT` | SÍ | `NULL` | — | Diagnóstico y solución técnica obligatoria al resolver (`RF-36`). |
| `motivo_anulacion` | `VARCHAR(300)` | SÍ | `NULL` | — | Justificación administrativa obligatoria si `estado = 'ANULADO'` (`RF-37`). |
| `alerta_sla_75_enviada` | `BOOLEAN` | NO | `FALSE` | — | Control antiduplicación para alerta preventiva SLA (`RF-42`). |
| `alerta_sla_100_enviada` | `BOOLEAN` | NO | `FALSE` | — | Control antiduplicación para alerta de vencimiento SLA (`RF-42`). |
| `fecha_creacion` | `DATETIME` | NO | `CURRENT_TIMESTAMP` | `INDEX idx_tickets_estado_fecha` | Fecha/hora exacta de radicación. |
| `fecha_asignacion` | `DATETIME` | SÍ | `NULL` | — | Fecha/hora de primera asignación a un técnico (`RF-31`). |
| `fecha_primera_respuesta` | `DATETIME` | SÍ | `NULL` | — | Fecha/hora del primer comentario público de TI al solicitante (`RF-31`, `RF-54`, migración `03`). |
| `fecha_resolucion` | `DATETIME` | SÍ | `NULL` | — | Fecha/hora de cierre técnico (`RESUELTO`), base del plazo de 5 días de reapertura (`RF-27`). |
| `fecha_limite_sla` | `DATETIME` | SÍ | `NULL` | — | Fecha/hora máxima objetivo según `parametros_sla`. |
| `actualizado_en` | `DATETIME` | NO | `CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP` | — | Última modificación del expediente. |

**Índices explícitos:** `idx_tickets_estado_fecha (estado, fecha_creacion)` y `idx_tickets_solicitante (solicitante_id)`.

---

## 9. Tabla `comentarios_ticket`
Hilo cronológico inmutable de notas públicas e internas del expediente (`RF-25`, `RF-26`, `RF-35`).

| Columna | Tipo | Nulo | Default | Restricciones | Descripción |
|---|---|---|---|---|---|
| `id` | `BIGINT` | NO | `AUTO_INCREMENT` | `PK` | Identificador único del comentario. |
| `ticket_id` | `BIGINT` | NO | — | `FK → tickets(id)` (`fk_com_ticket`) | Ticket al que pertenece la nota. |
| `autor_id` | `BIGINT` | NO | — | `FK → usuarios(id)` (`fk_com_autor`) | Colaborador o técnico autor del comentario. |
| `mensaje` | `TEXT` | NO | — | — | Contenido textual del comentario. |
| `es_interno` | `BOOLEAN` | NO | `FALSE` | — | `TRUE` = Nota interna visible solo para TI; `FALSE` = Nota pública. |
| `creado_en` | `DATETIME` | NO | `CURRENT_TIMESTAMP` | — | Fecha y hora de publicación (inmutable). |

---

## 10. Tabla `evidencias_ticket`
Metadatos de archivos adjuntos validados por Magic Bytes y resguardados en disco (`RF-21`, `RF-56`, `RNF-37`).

| Columna | Tipo | Nulo | Default | Restricciones | Descripción |
|---|---|---|---|---|---|
| `id` | `BIGINT` | NO | `AUTO_INCREMENT` | `PK` | Identificador único de la evidencia. |
| `ticket_id` | `BIGINT` | NO | — | `FK → tickets(id)` (`fk_evid_ticket`) | Ticket propietario del archivo. |
| `nombre_original` | `VARCHAR(255)` | NO | — | — | Nombre original saneado del archivo subido. |
| `nombre_almacenado` | `VARCHAR(255)` | NO | — | `UNIQUE` | Nombre UUID seguro generado en disco. |
| `ruta_relativa` | `VARCHAR(300)` | NO | — | — | Ruta relativa bajo `uploads/evidencias/`. |
| `tipo_mime` | `VARCHAR(80)` | NO | — | — | Tipo MIME canónico validado (`image/jpeg`, `image/png`, `application/pdf`). |
| `peso_bytes` | `BIGINT` | NO | — | `CHECK (peso_bytes > 0 AND peso_bytes <= 5242880)` (`chk_peso_max_5mb`) | Tamaño exacto en bytes (máximo 5,00 MB). |
| `subido_por_id` | `BIGINT` | NO | — | `FK → usuarios(id)` (`fk_evid_usuario`) | Usuario que cargó el archivo. |
| `subido_en` | `DATETIME` | NO | `CURRENT_TIMESTAMP` | — | Fecha y hora de carga. |

---

## 11. Tabla `notificaciones`
Bandeja interna de alertas en tiempo real del portal (`RF-38` a `RF-42`, `RF-49`).

| Columna | Tipo | Nulo | Default | Restricciones | Descripción |
|---|---|---|---|---|---|
| `id` | `BIGINT` | NO | `AUTO_INCREMENT` | `PK` | Identificador único de la notificación. |
| `usuario_destino_id` | `BIGINT` | NO | — | `FK → usuarios(id)` (`fk_notif_usuario`) | Usuario destinatario de la alerta. |
| `ticket_id` | `BIGINT` | SÍ | `NULL` | `FK → tickets(id)` (`fk_notif_ticket`) | Ticket vinculado para navegación directa (nulo en alertas de inventario). |
| `tipo` | `VARCHAR(50)` | NO | — | — | Categoría de alerta (`NUEVO_TICKET`, `TICKET_CREADO`, `TICKET_ASIGNADO`, `COMENTARIO_PUBLICO`, `INFO_ENTREGADA`, `TICKET_RESUELTO`, `TICKET_REABIERTO`, `SLA_75`, `SLA_100`, `CAMBIO_HARDWARE`, etc.). |
| `mensaje` | `VARCHAR(300)` | NO | — | — | Texto informativo de la notificación. |
| `leida` | `BOOLEAN` | NO | `FALSE` | — | Estado de lectura (`Leída` / `No leída`). |
| `creado_en` | `DATETIME` | NO | `CURRENT_TIMESTAMP` | — | Fecha y hora de emisión. |

---

## 12. Tabla `bitacora_auditoria`
Registro histórico inmodificable de eventos críticos de seguridad, gestión de cuentas, tickets, inventario y exportaciones (`RF-16`, `RNF-38`).

| Columna | Tipo | Nulo | Default | Restricciones | Descripción |
|---|---|---|---|---|---|
| `id` | `BIGINT` | NO | `AUTO_INCREMENT` | `PK` | Identificador secuencial del evento de auditoría. |
| `usuario_id` | `BIGINT` | SÍ | `NULL` | `FK → usuarios(id)` (`fk_bitacora_usuario`) | Usuario responsable del evento (`NULL` si fue generado por un scheduler automático `SYSTEM`). |
| `accion` | `VARCHAR(80)` | NO | — | — | Código de evento (ej. `LOGIN_EXITOSO`, `CUENTA_BLOQUEADA`, `USUARIO_CREADO`, `CAMBIO_ROL_USUARIO`, `TICKET_CREADO`, `TICKET_ANULADO`, `ALERTA_SLA_100`, `REPORTE_EXPORTADO`, `EQUIPO_CODIGO_ACTIVO_MODIFICADO`). |
| `entidad` | `VARCHAR(60)` | NO | — | — | Entidad afectada (`USUARIO`, `TICKET`, `EQUIPO`, `REPORTE`, `SOLICITUD_RECUPERACION`, `SESION`). |
| `entidad_id` | `VARCHAR(60)` | SÍ | `NULL` | — | Código o ID del registro afectado. |
| `detalle` | `TEXT` | NO | — | — | Descripción detallada del cambio o evento. |
| `ip_origen` | `VARCHAR(45)` | SÍ | `NULL` | — | Dirección IP del cliente o `"SYSTEM"`. |
| `creado_en` | `DATETIME` | NO | `CURRENT_TIMESTAMP` | — | Marca temporal inmutable del evento. |
