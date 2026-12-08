# Plataforma Valforyen — Mesa de Ayuda e Inventario TI

**Implementación institucional:** NETCOM Ingeniería S.A.S. — Clínica Girón  
**Cobertura operativa:** 3 sedes institucionales (**Clínica Girón**, **PAS Nuevo Girón** y **PAS Malpaso**) y **44 áreas clínicas y administrativas**.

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

## 5. Guía de Instalación y Puesta en Marcha

### Requisitos previos
- **Java JDK 21** (64 bits) configurado en `JAVA_HOME` y `PATH`.
- **MySQL Server 8.x** y **MySQL Workbench** (o cliente CLI `mysql`).
- Windows 10 Pro / Windows 11 Pro (64 bits) para ejecutar el Agente Local de Inventario.

### Paso 1: Crear base de datos y usuario MySQL `netcom_app`
Ejecuta en MySQL Workbench con un usuario administrativo (`root`):

```sql
CREATE DATABASE IF NOT EXISTS helpdesk_netcom
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_0900_ai_ci;

CREATE USER IF NOT EXISTS 'netcom_app'@'localhost'
  IDENTIFIED BY 'TU_CLAVE_SEGURA_AQUI';

GRANT SELECT, INSERT, UPDATE, DELETE ON helpdesk_netcom.* TO 'netcom_app'@'localhost';
FLUSH PRIVILEGES;
```

> **Recomendación para producción (`RNF-38`):** revocar `UPDATE` y `DELETE` específicamente sobre `helpdesk_netcom.bitacora_auditoria` al desplegar en servidor productivo.

### Paso 2: Ejecutar los scripts SQL en orden
Ejecuta los scripts en **MySQL Workbench** sobre `helpdesk_netcom`:

1. **[docs/sql/01_esquema_helpdesk_netcom.sql](docs/sql/01_esquema_helpdesk_netcom.sql)** — Crea las 12 tablas InnoDB, llaves foráneas, índices, `CHECK`, las 3 sedes oficiales y los 4 parámetros SLA base.
2. **[docs/sql/02_datos_areas.sql](docs/sql/02_datos_areas.sql)** — Inserta las 44 áreas clínicas y administrativas (34 en Clínica Girón, 3 en PAS Malpaso, 7 en PAS Nuevo Girón).
3. **[docs/sql/03_migracion_fecha_primera_respuesta.sql](docs/sql/03_migracion_fecha_primera_respuesta.sql)** — *(Solo si la base de datos fue creada antes de esta versión)* agrega `fecha_primera_respuesta` en `tickets`. Si acabas de ejecutar el script `01` actualizado, la columna ya está incluida.

### Paso 3: Configurar credenciales locales (`application-local.properties`)
Crea el archivo `src/main/resources/application-local.properties` (ignorado por Git en `.gitignore`) con tus credenciales locales:

```properties
spring.datasource.username=netcom_app
spring.datasource.password=TU_CLAVE_SEGURA_AQUI
```

### Paso 4: Compilar y arrancar el Portal Web (`helpdesk-web`)
Desde la raíz `c:\Proyecto_Final` en PowerShell:

```powershell
.\mvnw.cmd clean test-compile
.\mvnw.cmd spring-boot:run
```

- **Acceso local:** `http://localhost:8080/login`
- **Acceso móvil en red local/intranet:** `http://<IP_DEL_SERVIDOR>:8080/login` (habilitado por `server.address=0.0.0.0` en `application.properties`; asegúrate de permitir el puerto TCP `8080` en el Firewall de Windows en red privada).

#### Cuentas semilla iniciales (`DataInitializer.java`)
Si la tabla `usuarios` está vacía al arrancar por primera vez, el sistema crea 3 cuentas de demostración:

| Usuario Red | Rol | Contraseña inicial |
|---|---|---|
| `admin` | Administrador de TI | `Admin123*` |
| `ingeniero` | Ingeniero de Soporte | `Soporte123*` |
| `f.lopez` | Usuario Estándar (Solicitante) | `Clinica123*` |

> Cambia estas contraseñas inmediatamente antes de operar en ambiente productivo.

### Paso 5: Compilar y ejecutar el Agente Local de Inventario (`agente-inventario`)
Desde la raíz `c:\Proyecto_Final` en PowerShell:

```powershell
.\mvnw.cmd -f agente-inventario\pom.xml clean package
java -jar agente-inventario\target\agente-inventario-1.0.0.jar
```

En la ventana Swing del agente:
1. Ingresa la URL del portal (ej. `http://localhost:8080` o `http://<IP_SERVIDOR>:8080`), un usuario con rol **Administrador TI** o **Ingeniero de Soporte** y su contraseña.
2. Pulsa **Conectar y Cargar Sedes**, selecciona la sede y el área donde se encuentra físicamente el computador.
3. Pulsa **Iniciar Auditoría y Sincronizar** para recolectar el hardware real y actualizar el directorio web en `/ti/inventario`.

---

## 6. Documentación Complementaria

- [Manual Técnico y de Arquitectura](docs/01_manual_tecnico.md)
- [Diccionario de Datos (12 tablas MySQL 8)](docs/02_diccionario_datos.md)
- [Manual de Usuario por Rol](docs/03_manual_usuario.md)
- [Plan y Matriz de Casos de Prueba](docs/04_plan_pruebas.md)
- [Matriz de Trazabilidad (57 RF y 48 RNF)](docs/matriz_trazabilidad.md)
- [Especificación Oficial de Requisitos](docs/requisitos.md)
