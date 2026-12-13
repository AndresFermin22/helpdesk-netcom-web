# Agente Local de Inventario — Plataforma Valforyen (Windows 10/11)

Aplicación liviana en **Java 21 + Swing** (cero dependencias externas) que audita el hardware real del equipo Windows mediante PowerShell CIM/WMI y sincroniza la ficha técnica contra el portal web `helpdesk-web` (`/api/agente/**` con HTTP Basic Auth para `ADMINISTRADOR_TI` o `INGENIERO_SOPORTE`).

El mismo archivo ejecutable (`agente-inventario-1.0.0.jar`) opera en **dos modos**:

1. **Modo Manual Interactivo (Swing):** sin argumentos; abre la interfaz gráfica para instalación inicial o auditorías presenciales en consultorios.
2. **Modo Automático Mensual (`--auto`):** completamente silencioso (*headless*, sin ventana); lee `agente.properties`, realiza hasta 3 intentos ante fallos temporales de red, sincroniza contra `/api/agente/sincronizar` y registra el resultado en `agente-inventario.log`.

---

## 1. Compilación y empaquetado

Desde la raíz del repositorio (`c:\Proyecto_Final`):

```powershell
.\mvnw.cmd -f agente-inventario\pom.xml clean package
```

Esto genera `agente-inventario\target\agente-inventario-1.0.0.jar`.

---

## 2. Uso en Modo Manual (Interfaz Gráfica Swing)

Con el portal web ejecutándose (por defecto en `http://localhost:8080`), haz doble clic en `02_iniciar_agente_inventario.bat` en la raíz del proyecto, o ejecuta:

```powershell
java -jar agente-inventario\target\agente-inventario-1.0.0.jar
```

1. Ingresa la URL del portal, un usuario TI (`admin` o `ingeniero`) y su contraseña, y pulsa **Conectar y Cargar Sedes/Áreas**.
2. Selecciona la **Sede** y el **Área** donde opera el computador.
3. Pulsa **Escanear Hardware de este Equipo** para recolectar Hostname, UUID, Serial, Placa Base, CPU, RAM, Almacenamiento (SSD/HDD), SO, IPv4 y MAC.
4. Pulsa **Sincronizar con Portal NETCOM** para crear o actualizar el activo (`EQ-XXXX`) y detectar cambios de hardware.

---

## 3. Uso e Instalación en Modo Automático Mensual (`--auto`)

### 3.1 Preparar `agente.properties`
1. Copia `agente-inventario\agente.properties.example` como `agente-inventario\agente.properties` (este archivo está excluido en `.gitignore`).
2. Completa `urlServidor`, `usuarioTi`, `claveTi`, `sedeId` y `areaId`.

### 3.2 Probar el modo automático manualmente
```powershell
java -jar agente-inventario\target\agente-inventario-1.0.0.jar --auto --config=agente-inventario\agente.properties
```

Verifica el resultado en `agente-inventario\agente-inventario.log` y en la vista web `/ti/inventario`.

### 3.3 Instalar la tarea programada mensual en Windows Task Scheduler
1. Ejecuta con doble clic `agente-inventario\instalador\instalar_agente_mensual.bat` (solicitará permisos de Administrador).
2. El instalador verificará Java 21, copiará el JAR y `agente.properties` a `C:\Program Files\ValforyenAgente\` y registrará la tarea mensual **`Valforyen_Auditoria_Hardware_Mensual`** programada para ejecutarse el **día 1 de cada mes a las 09:00 AM** usando `javaw.exe --auto` (sin mostrar ventanas al personal médico).
3. Para disparar la tarea programada inmediatamente como prueba:
   ```powershell
   schtasks /Run /TN Valforyen_Auditoria_Hardware_Mensual
   ```
4. Para desinstalar la tarea programada, ejecuta `agente-inventario\instalador\desinstalar_agente_mensual.bat`.
