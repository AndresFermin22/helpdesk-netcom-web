# NETCOM Agente Local de Inventario (Windows 10/11)

Aplicación de escritorio ligera en **Java 21 + Swing** (sin dependencias externas) para auditar el hardware real del equipo mediante PowerShell CIM/WMI y sincronizarlo con el portal web `helpdesk-web` vía `/api/agente/**` (HTTP Basic Auth con rol `ADMINISTRADOR_TI` o `INGENIERO_SOPORTE`).

## Compilación y empaquetado

Desde la raíz del proyecto (`c:\Proyecto_Final`):

```powershell
.\mvnw.cmd -f agente-inventario\pom.xml clean package
```

## Ejecución

Asegúrese de tener el portal web corriendo (por defecto en `http://localhost:8080`) y ejecute:

```powershell
java -jar agente-inventario\target\agente-inventario-1.0.0.jar
```

## Flujo de uso
1. Ingrese la URL del portal (`http://localhost:8080`), usuario TI (`admin` o `ingeniero`) y contraseña, y pulse **Conectar y Cargar Sedes/Áreas**.
2. Seleccione la **Sede** y el **Área** donde se encuentra ubicado el computador.
3. Pulse **Escanear Hardware de este Equipo** para leer los componentes reales (Hostname, UUID, Serial, Placa Base, CPU, RAM, Almacenamiento, SO, IPv4 y MAC).
4. Pulse **Sincronizar con Portal NETCOM** para registrar o actualizar el activo (`EQ-XXXX`) y detectar automáticamente cambios de hardware (**RF-48, RF-49**).
