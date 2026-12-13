# Instructivo Completo de Instalación y Uso — Plataforma Valforyen

**Producto:** Plataforma Valforyen — Mesa de Ayuda e Inventario TI  
**Implementación institucional:** NETCOM Ingeniería S.A.S. / Clínica Girón (Clínica Girón · PAS Nuevo Girón · PAS Malpaso)  
**Tiempo estimado de puesta en marcha:** 5 minutos

---

## 1. ¿Qué es Valforyen y cómo funciona?

**Valforyen** es una plataforma tecnológica de Mesa de Ayuda (Help Desk) e Inventario Automatizado de Hardware diseñada para gestionar los incidentes de TI, controlar los acuerdos de nivel de servicio (SLA), auditar la seguridad de accesos y mantener actualizada la hoja de vida de los computadores de las **3 sedes** y **44 áreas** de Clínica Girón.

Opera bajo una **arquitectura híbrida de dos componentes**:
- **Portal Web Responsivo (`helpdesk-web`):** funciona en navegador (computadores de escritorio y celulares en red local/Wi-Fi). Permite radicar tickets, adjuntar fotos desde el celular, gestionar incidentes con semáforo SLA, administrar usuarios, ver indicadores KPI y exportar reportes en Excel (`.xlsx`) y PDF (`.pdf`).
- **Agente Local de Inventario (`agente-inventario`):** pequeña aplicación de escritorio para Windows 10/11 que lee directamente las piezas reales del computador (CPU, RAM, SSD/HDD, placa base, serial, UUID, IP y MAC) y las sincroniza con el portal web, tanto en **modo manual** como en **modo automático mensual silencioso (`--auto`)**.

---

## 2. Requisitos Previos (en el equipo donde se ejecutará)

1. **Sistema Operativo:** Windows 10 Pro o Windows 11 Pro (64 bits).
2. **Java JDK 21 (Eclipse Temurin / Adoptium, 64 bits):**
   - Descarga recomendada: <https://adoptium.net/temurin/releases/?version=21> (installer `.msi` Windows x64, marcando las opciones *Add to PATH* y *Set JAVA_HOME*).
   - Verificación rápida: abre **PowerShell** o **Símbolo del sistema (CMD)** y escribe:
     ```powershell
     java -version
     ```
     Debe mostrar una versión que comience por `21.x.x`.
3. **MySQL Server 8.x + MySQL Workbench:**
   - Asegúrate de que el servicio de Windows **`MySQL80`** esté iniciado.
4. **Navegador web moderno:** Google Chrome, Microsoft Edge o Mozilla Firefox.

---

## 3. Cómo Descargar el Proyecto desde GitHub

Elige la opción que prefieras:

- **Opción A — Sin instalar Git (descarga directa ZIP):**
  1. Abre el repositorio del proyecto en GitHub.
  2. Haz clic en el botón verde **`<> Code`** y luego en **`Download ZIP`**.
  3. Descomprime el archivo en una ruta corta sin tildes ni espacios, por ejemplo: `C:\Proyecto_Final\`.

- **Opción B — Con Git instalado:**
  ```powershell
  git clone <URL_DEL_REPOSITORIO_GITHUB> C:\Proyecto_Final
  cd C:\Proyecto_Final
  ```

---

## 4. Paso 1 — Crear la Base de Datos en 1 Clic

1. Abre **MySQL Workbench** e inicia sesión en tu instancia local de MySQL 8 (normalmente usuario `root`).
2. Ve a **`File → Open SQL Script...`** y selecciona el script único consolidado:
   ```text
   docs\sql\00_instalacion_completa_valforyen.sql
   ```
3. Haz clic en el ícono del **rayo amarillo** (*Execute the selected portion or everything*) en la barra superior.
4. Al finalizar (toma menos de 3 segundos), verás en el panel de resultados:
   - `total_sedes = 3`
   - `total_areas = 44`
   - `total_parametros_sla = 4`

> Este script crea automáticamente la base de datos `helpdesk_netcom`, el usuario de aplicación `netcom_app` (clave local de evaluación `NetcomEval2026*`), las 12 tablas completas (con `fecha_primera_respuesta`, `foto_perfil` y `fk_tickets_parametros_sla`) y todos los catálogos oficiales.

---

## 5. Paso 2 — Configurar la Conexión Local

1. Abre la carpeta:
   ```text
   src\main\resources\
   ```
2. Busca el archivo **`application-local.properties.example`**, cópialo en esa misma carpeta y renombra la copia exactamente como:
   ```text
   application-local.properties
   ```
3. Si ejecutaste el script `00_instalacion_completa_valforyen.sql` sin modificar claves, **no necesitas editar nada dentro del archivo**: ya trae `netcom_app` / `NetcomEval2026*` listos para funcionar.

---

## 6. Paso 3 — Iniciar el Portal Web

1. En la carpeta raíz del proyecto, haz **doble clic** en:
   ```text
   01_iniciar_portal_web.bat
   ```
2. Se abrirá una consola que verificará Java 21, comprobará `application-local.properties` y arrancará Spring Boot. *(La primera vez puede tardar ~20–40 segundos mientras compila y carga las 3 cuentas iniciales).*
3. Cuando veas en la consola el mensaje **`Started HelpdeskWebApplication`**, abre tu navegador en:
   - **Desde este computador:** `http://localhost:8080/login`

### Acceso desde un celular en el mismo Wi-Fi (soporte en campo)
1. En el computador donde corre el portal, abre PowerShell y ejecuta `ipconfig` para consultar tu dirección **IPv4** (por ejemplo `192.168.1.25`).
2. En el celular conectado a la misma red Wi-Fi, abre Chrome o Safari e ingresa:
   ```text
   http://192.168.1.25:8080/login
   ```
3. Si el celular no logra cargar, permite el puerto TCP `8080` en el Firewall de Windows (ver sección 9).

---

## 7. Credenciales Iniciales Listas para Evaluar

Al iniciar por primera vez con la base de datos nueva, el componente `DataInitializer` crea automáticamente **3 cuentas base** (cifradas con BCrypt) para evaluar todos los roles de inmediato:

| Rol en la Plataforma | Usuario de Red | Contraseña Inicial | Ruta Inicial |
|---|---|---|---|
| **Administrador de TI** | `admin` | `Admin123*` | `/ti/bandeja` |
| **Ingeniero de Soporte** | `ingeniero` | `Soporte123*` | `/ti/bandeja` |
| **Usuario Estándar (Solicitante)** | `f.lopez` | `Clinica123*` | `/mis-tickets` |

> Desde la cuenta `admin` puedes crear colaboradores reales en **Usuarios → + Nuevo Usuario**, editar datos laborales, cambiar roles y cambiar contraseñas en cualquier momento.

---

## 8. Guía Rápida de Recorrido y Prueba por Rol (10 Minutos)

### A) Recorrido como Usuario Solicitante (`f.lopez` / `Clinica123*`) — ~2 min
1. Inicia sesión y prueba el botón **Mostrar / Ocultar** contraseña.
2. Haz clic en **Nuevo Ticket**: comprueba que tus datos personales, sede y área vienen autocompletados; elige una de las **5 categorías descriptivas**, escribe asunto/descripción y adjunta una imagen `.jpg`/`.png` o `.pdf` (≤ 5 MB).
   - *Prueba de seguridad Magic Bytes:* si renombras un archivo `.txt` a `prueba.pdf` e intentas subirlo, el sistema lo rechazará por firma binaria inválida.
3. Intenta registrar de nuevo el mismo asunto y categoría en menos de 30 minutos para ver la **alerta preventiva de posibles duplicados**.
4. Abre **Mis Tickets**, prueba los filtros (incluyendo rango de fechas y paginación) y entra a **Mi Perfil** para subir una **foto de perfil** (`.jpg`/`.png` ≤ 2 MB) y ver cómo aparece el mini avatar circular en la barra superior.
5. Cierra sesión.

### B) Recorrido como Ingeniero de Soporte (`ingeniero` / `Soporte123*`) — ~3 min
1. Inicia sesión y observa en la sub-barra que solo aparecen **Bandeja TI**, **Inventario TI**, **Reportes** y **Recuperaciones** (si intentas escribir `/ti/dashboard` o `/admin/usuarios` en la URL, verás **Acceso Denegado 403**).
2. En **Bandeja TI**, revisa los **4 totalizadores superiores**, el **semáforo SLA** y pulsa **Tomar** o **Gestionar** en el ticket creado por `f.lopez`.
3. Dentro del expediente (`/tickets/{id}`):
   - Envía un **comentario público** (registra automáticamente la *Primera Respuesta Efectiva*) y luego marca **Nota Interna** para enviar una nota privada (comprueba después con `f.lopez` que las notas internas jamás se le muestran).
   - Desde un celular en el mismo Wi-Fi, toca **Adjuntar Evidencia** para comprobar que permite tomar una foto directa con la cámara.
   - Resuelve el ticket documentando la solución aplicada y descarga la **Hoja de Vida PDF/Excel** (notarás que omite la cédula del solicitante por confidencialidad).
4. En **Reportes**, exporta el listado de tickets en **Excel (.xlsx)** y **PDF (.pdf)**.

### C) Recorrido como Administrador de TI (`admin` / `Admin123*`) — ~3 min
1. Inicia sesión y observa la sub-barra completa (incluyendo **Dashboard** y **Usuarios**).
2. Abre **Usuarios**: crea un nuevo colaborador (al iniciar sesión con él verás el **cambio obligatorio de contraseña**), edita un rol para verificar el diálogo de confirmación auditada, y revisa la pantalla de baja lógica con reasignación de tickets.
3. Abre **Dashboard**: filtra por fechas o sede y revisa los KPIs de cumplimiento SLA, tiempos promedio (*Resolución*, *Asignación* y *Primera Respuesta*), almacenamiento real de evidencias en MB, **Top 5 Áreas / Equipos**, **Comparativo Mensual** y carga por técnico.
4. En **Reportes**, descarga el Excel o PDF como `admin` y verifica que aquí sí se incluye la columna **Cédula**.

### D) Recorrido del Agente Local de Inventario — ~2 min
1. **Modo Manual (Swing):**
   - Con el portal web encendido, haz doble clic en **`02_iniciar_agente_inventario.bat`** en la raíz del proyecto.
   - Ingresa `http://localhost:8080`, usuario `ingeniero` y contraseña `Soporte123*`, pulsa **Conectar y Cargar Sedes/Áreas**, selecciona Sede/Área, pulsa **Escanear Hardware de este Equipo** y luego **Sincronizar con Portal NETCOM**.
   - Vuelve al navegador en **Inventario TI** (`/ti/inventario`) y abre la ficha `EQ-0001` para ver CPU, RAM, almacenamiento, IP, MAC e historial de cambios.
2. **Modo Automático Mensual (`--auto`) e Instalador Windows:**
   - Copia `agente-inventario\agente.properties.example` como `agente-inventario\agente.properties` y escribe `claveTi=Soporte123*`.
   - Prueba la ejecución silenciosa sin ventana:
     ```powershell
     java -jar agente-inventario\target\agente-inventario-1.0.0.jar --auto --config=agente-inventario\agente.properties
     ```
     y abre `agente-inventario\agente-inventario.log` para verificar el registro `[OK] Sincronización exitosa`.
   - Para instalar la tarea programada mensual en Windows (día 1 de cada mes a las 09:00 AM), ejecuta `agente-inventario\instalador\instalar_agente_mensual.bat` (y para retirarla tras la prueba, `desinstalar_agente_mensual.bat`).

---

## 9. Solución Rápida de Problemas Comunes

| Problema | Causa frecuente | Solución rápida |
|---|---|---|
| **`Web server failed to start. Port 8080 was already in use`** | Otra aplicación o una instancia previa del portal ocupa el puerto `8080`. | Cierra la otra ventana de consola del portal o ejecuta `netstat -ano \| findstr :8080` y cierra ese PID en el Administrador de Tareas. |
| **`java -version` muestra Java 8/11/17 en vez de 21** | `JAVA_HOME` o `PATH` apunta a un JDK anterior. | En Variables de Entorno de Windows apunta `JAVA_HOME` a la carpeta de Temurin JDK 21 y coloca `%JAVA_HOME%\bin` primero en `Path`. Abre una consola nueva. |
| **`Communications link failure` al arrancar Spring Boot** | El servicio de MySQL Server 8 está detenido. | Presiona `Win + R`, escribe `services.msc`, busca **`MySQL80`** y pulsa **Iniciar**. |
| **`Access denied for user 'netcom_app'@'localhost'`** | No se ejecutó el script `00` o falta copiar `application-local.properties`. | Ejecuta `docs\sql\00_instalacion_completa_valforyen.sql` en Workbench y confirma que `src\main\resources\application-local.properties` tenga `NetcomEval2026*`. |
| **El celular no abre `http://<IP>:8080/login`** | El Firewall de Windows bloquea conexiones entrantes al puerto 8080 o el celular está en otra red Wi-Fi. | Verifica que ambos estén en el mismo Wi-Fi y abre PowerShell como Administrador: `New-NetFirewallRule -DisplayName "Valforyen 8080" -Direction Inbound -Protocol TCP -LocalPort 8080 -Action Allow -Profile Private`. |
