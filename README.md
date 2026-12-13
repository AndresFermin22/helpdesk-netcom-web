# Plataforma Valforyen — Mesa de Ayuda e Inventario TI

**Implementación institucional:** NETCOM Ingeniería S.A.S. — Clínica Girón  
**Cobertura operativa:** 3 sedes institucionales (**Clínica Girón**, **PAS Nuevo Girón** y **PAS Malpaso**) y **44 áreas clínicas y administrativas**.

> **¿Vas a instalar o evaluar el proyecto por primera vez?**  
> Sigue el **[Instructivo Completo de Instalación y Uso (en 5 minutos)](INSTRUCTIVO_INSTALACION_Y_USO.md)** con script SQL en 1 clic, lanzadores de doble clic (`.bat`), credenciales iniciales y recorrido guiado por rol.

---

## 1. Descripción del Producto

**Valforyen** es una plataforma corporativa integral diseñada para centralizar la gestión de incidentes de soporte tecnológico (Help Desk), el control de acuerdos de nivel de servicio (SLA), el directorio de usuarios con control estricto por roles (RBAC), la trazabilidad de auditoría inmodificable y el inventario automatizado de hardware del parque de cómputo.

En su implementación para **NETCOM Ingeniería S.A.S. / Clínica Girón**, Valforyen unifica la atención operativa de consultorios, urgencias, áreas administrativas y puestos de atención en salud (PAS) bajo la identidad corporativa institucional (`#F4F9FB`, `#2B3990`, `#0095D9`, `#8BC53F`).

---

## 2. Arquitectura Híbrida (Justificación Técnica)

Valforyen adopta una **arquitectura híbrida de dos componentes** sincronizados sobre una única base de datos relacional centralizada:

1. **Portal Web Responsivo (`helpdesk-web` — Spring Boot + Thymeleaf SSR):**
   - Accesible desde cualquier navegador estándar (Chrome, Edge, Firefox) en estaciones Windows 10/11 Pro de consultorios y oficinas sin instalar software adicional.
   - **Soporte móvil en campo (`server.address=0.0.0.0`, diseño responsivo `360px–430px`):** permite a los ingenieros de soporte gestionar tickets desde su celular en la red local/intranet y **tomar fotos directas con la cámara** para adjuntar evidencias de hardware o fallas físicas (`accept=".jpg,.jpeg,.png,.pdf,image/jpeg,image/png,application/pdf"`), manteniendo validación estricta de firma binaria (**Magic Bytes**) y límite de 5,00 MB en servidor.
   - Soporta zoom de accesibilidad al **125% y 150%** sin desbordamiento horizontal (`RNF-26`).

2. **Agente Local de Inventario (`agente-inventario` — Java 21 + Swing):**
   - Los navegadores web, por aislamiento de seguridad (*sandbox*), no pueden consultar el hardware real del equipo (UUID del sistema, serial de placa base/BIOS, módulos de memoria RAM, discos SSD/HDD ni direcciones MAC físicas).
   - El agente liviano se ejecuta localmente en Windows 10/11 Pro (64 bits), consulta el sistema mediante PowerShell CIM/WMI (`Get-CimInstance`, `Get-PhysicalDisk` con respaldo `Win32_DiskDrive`) y sincroniza la ficha técnica contra la API REST segura del portal (`/api/agente/**`) usando **HTTP Basic Auth**.

---

## 3. Stack Tecnológico

| Capa / Componente | Tecnología exacta |
|---|---|
| Lenguaje | Java 21 LTS |
| Framework Backend | Spring Boot `4.2.0` (`spring-boot-starter-webmvc`, `validation`) |
| Seguridad | Spring Security (doble cadena `@Order(1)` API REST Stateless + `@Order(2)` Web Sesiones/CSRF), `BCryptPasswordEncoder` |
| Persistencia | Spring Data JPA / Hibernate (`ddl-auto=validate`, `open-in-view=false`) |
| Base de Datos | MySQL 8 (`helpdesk_netcom`, motor InnoDB, UTF-8 `utf8mb4`) |
| Motor de Vistas | Thymeleaf + HTML5 + CSS3 corporativo nativo (`netcom.css`) |
| Exportación Excel | Apache POI `5.4.1` (`poi-ooxml`, libros `.xlsx` multi-hoja) |
| Exportación PDF | OpenPDF `2.0.3` (informes corporativos con logo y paginación) |
| Agente de Escritorio | Java 21 + Swing (`agente-inventario`, cero dependencias externas en ejecución) |
| Construcción | Maven Wrapper (`.\mvnw.cmd` / `./mvnw`) |

---

## 4. Estructura del Repositorio

```text
c:\Proyecto_Final\
├── pom.xml                                    # Proyecto principal Spring Boot (helpdesk-web)
├── mvnw / mvnw.cmd                            # Maven Wrapper
├── README.md                                  # Este documento
├── GEMINI.md                                  # Contexto y reglas de alcance del proyecto
├── src/
│   ├── main/
│   │   ├── java/com/netcom/helpdesk/
│   │   │   ├── HelpdeskWebApplication.java    # Arranque Spring Boot (@EnableScheduling)
│   │   │   ├── config/                        # SecurityConfig, WebMvcConfig, DataInitializer, PasswordConfig
│   │   │   ├── controller/                    # 14 controladores MVC Web y REST (/api/agente/**)
│   │   │   ├── dto/                           # DTOs de formularios, API agente y PaginaResultado<T>
│   │   │   ├── entity/                        # 12 entidades JPA + 5 enums (1:1 con MySQL)
│   │   │   ├── repository/                    # 12 repositorios Spring Data JPA (JOIN FETCH / @EntityGraph)
│   │   │   ├── scheduler/                     # SlaMonitorScheduler y InventarioMonitorScheduler
│   │   │   ├── security/                      # UsuarioPrincipal, CustomUserDetailsService, Handlers, Interceptor
│   │   │   └── service/                       # Lógica transaccional, KPIs, Reportes PDF/Excel, Magic Bytes, Bitácora
│   │   └── resources/
│   │       ├── application.properties         # Configuración base compartida
│   │       ├── application-local.properties   # Credenciales locales privadas (excluido en .gitignore)
│   │       ├── static/css/netcom.css          # Hoja de estilos corporativa y responsiva
│   │       ├── static/img/logo-netcom.png     # Logotipo oficial NETCOM
│   │       └── templates/                     # 27 plantillas Thymeleaf (auth, admin, solicitante, ti, tickets, fragments, error)
│   └── test/                                  # Pruebas unitarias / contexto Spring Boot
├── agente-inventario/
│   ├── pom.xml                                # Proyecto Maven independiente del Agente Swing
│   ├── README.md                              # Guía rápida del agente
│   └── src/main/java/com/netcom/agente/       # AgenteInventarioApp, RecolectorHardwareWindows, PortalApiClient, UI Swing
├── docs/
│   ├── requisitos.md                          # Especificación oficial de 57 RF y 48 RNF
│   ├── matriz_trazabilidad.md                 # Trazabilidad completa RF-01..RF-57 y RNF-01..RNF-48
│   ├── 01_manual_tecnico.md                   # Arquitectura, seguridad, SLA, API REST y flujo Git
│   ├── 02_diccionario_datos.md                # Diccionario de las 12 tablas reales de MySQL 8
│   ├── 03_manual_usuario.md                   # Manual paso a paso por rol y agente local
│   ├── 04_plan_pruebas.md                     # Casos de prueba funcionales y de seguridad
│   └── sql/
│       ├── 01_esquema_helpdesk_netcom.sql     # DDL de 12 tablas + 3 sedes + 4 parámetros SLA
│       ├── 02_datos_areas.sql                 # Carga oficial de 44 áreas clínicas/administrativas
│       └── 03_migracion_fecha_primera_respuesta.sql  # Migración incremental RF-31 / RF-54
└── uploads/
    └── evidencias/                            # Almacenamiento seguro de adjuntos (excluido de static/)
```

---

## 5. Guía Rápida de Instalación y Puesta en Marcha

> Para la guía detallada paso a paso orientada a evaluadores, consulta **[INSTRUCTIVO_INSTALACION_Y_USO.md](INSTRUCTIVO_INSTALACION_Y_USO.md)**.

### Opción rápida "Cero Fricción" (recomendada — 5 minutos)
1. **Base de datos en 1 clic:** abre **[docs/sql/00_instalacion_completa_valforyen.sql](docs/sql/00_instalacion_completa_valforyen.sql)** en MySQL Workbench (como `root`) y ejecuta el script completo. Crea `helpdesk_netcom`, el usuario `netcom_app` (`NetcomEval2026*`), las 12 tablas completas (con `fecha_primera_respuesta`, `foto_perfil` y `fk_tickets_parametros_sla`), las 3 sedes, 4 parámetros SLA y las 44 áreas.
2. **Conexión local:** copia `src/main/resources/application-local.properties.example` como `src/main/resources/application-local.properties` (ignorado en `.gitignore`).
3. **Arrancar Portal Web:** haz doble clic en **`01_iniciar_portal_web.bat`** (o ejecuta `.\mvnw.cmd spring-boot:run`) y abre `http://localhost:8080/login`.
4. **Arrancar Agente Local (Swing):** haz doble clic en **`02_iniciar_agente_inventario.bat`** (o ejecuta `java -jar agente-inventario\target\agente-inventario-1.0.0.jar`).
5. **Automatización Mensual Windows (`--auto`):** copia `agente-inventario/agente.properties.example` como `agente-inventario/agente.properties` y ejecuta `agente-inventario/instalador/instalar_agente_mensual.bat` para registrar la tarea mensual `Valforyen_Auditoria_Hardware_Mensual` en Windows Task Scheduler.

#### Cuentas semilla iniciales (`DataInitializer.java`)
Si la tabla `usuarios` está vacía al arrancar por primera vez, el sistema crea 3 cuentas listas para evaluación:

| Usuario Red | Rol | Contraseña inicial |
|---|---|---|
| `admin` | Administrador de TI | `Admin123*` |
| `ingeniero` | Ingeniero de Soporte | `Soporte123*` |
| `f.lopez` | Usuario Estándar (Solicitante) | `Clinica123*` |

> Cambia estas contraseñas inmediatamente antes de operar en ambiente productivo.

### Comandos manuales de compilación y empaquetado (PowerShell)

```powershell
# Empaquetar el Portal Web (.jar ejecutable en target/)
.\mvnw.cmd clean package -DskipTests

# Empaquetar el Agente Local de Inventario (.jar ejecutable en agente-inventario/target/)
.\mvnw.cmd -f agente-inventario\pom.xml clean package

# Probar el Agente en modo automático silencioso (--auto)
java -jar agente-inventario\target\agente-inventario-1.0.0.jar --auto --config=agente-inventario\agente.properties
```

---

## 6. Documentación Complementaria

- **[Instructivo Completo de Instalación y Uso](INSTRUCTIVO_INSTALACION_Y_USO.md)**
- [Manual Técnico y de Arquitectura](docs/01_manual_tecnico.md)
- [Diccionario de Datos (12 tablas MySQL 8)](docs/02_diccionario_datos.md)
- [Manual de Usuario por Rol](docs/03_manual_usuario.md)
- [Plan y Matriz de Casos de Prueba](docs/04_plan_pruebas.md)
- [Matriz de Trazabilidad y Certificación Final (57 RF y 48 RNF)](docs/matriz_trazabilidad.md)
- [Especificación Oficial de Requisitos](docs/requisitos.md)
- [Guía del Agente Local de Inventario (Manual y Automático)](agente-inventario/README.md)
