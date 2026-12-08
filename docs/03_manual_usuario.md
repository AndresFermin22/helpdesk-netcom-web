# 03. Manual de Usuario por Rol — Plataforma Valforyen

**Producto:** Plataforma Valforyen — Mesa de Ayuda e Inventario TI  
**Implementación:** NETCOM Ingeniería S.A.S. — Clínica Girón (Clínica Girón · PAS Nuevo Girón · PAS Malpaso)

---

## 1. Acceso Común para Todos los Perfiles

### 1.1 Inicio de Sesión y Seguridad
1. Abre en Google Chrome, Microsoft Edge o Mozilla Firefox la dirección institucional del portal (`http://<IP_SERVIDOR>:8080/login`).
2. Ingresa tu **Usuario de Red Institucional** y tu **Contraseña**.
   - Puedes activar la casilla **Mostrar contraseña** (o el botón **Mostrar**) para verificar los caracteres mientras escribes.
3. Si las credenciales no coinciden o la cuenta está inactiva, el sistema mostrará un único aviso de seguridad: *"Usuario o contraseña incorrectos."*
4. **Bloqueo temporal:** tras **5 intentos fallidos consecutivos**, la cuenta se bloquea automáticamente durante **15 minutos**.
5. **Cierre por inactividad:** por seguridad clínica, si la sesión permanece inactiva durante **15 minutos**, se cerrará automáticamente solicitando iniciar sesión de nuevo. También puedes salir manualmente en cualquier momento con el botón **Cerrar Sesión** de la esquina superior derecha.

### 1.2 Cambio Obligatorio de Contraseña
Cuando una cuenta es nueva o acaba de ser restablecida, el portal redirige automáticamente a **Definir Nueva Contraseña Personal** (`/cambiar-clave`) y no permite abrir otros módulos hasta guardar una clave que cumpla:
- Mínimo **8 caracteres**.
- Al menos una **mayúscula**, una **minúscula**, un **número** y un **símbolo** (ej. `* # @ ! $ %`).
- Debe ser distinta a la contraseña anterior.

### 1.3 Recuperación de Acceso (Olvido de Contraseña)
1. En la pantalla de login haz clic en **¿Olvidó su contraseña?** (`/recuperar-acceso`).
2. Diligencia tu **Usuario de Red**, **Número de Cédula** y selecciona tu **Área Clínica / Servicio**, luego pulsa **Enviar Solicitud a TI**.
3. El sistema registra una única solicitud pendiente para tu cuenta y muestra la confirmación estándar.
4. Un técnico o administrador de Soporte TI validará tu identidad y te entregará un **código temporal de un solo uso válido por 30 minutos**.
5. Ingresa a **Restablecer contraseña** (`/restablecer-clave`), escribe tu usuario, el código temporal y define tu nueva contraseña personal.

### 1.4 Perfil Institucional y Notificaciones
- **Mi Perfil (`/perfil`):** consulta tus datos laborales (nombre, cédula, correo, sede, área, cargo, jefe inmediato y rol) junto con los tres totalizadores reales de tus tickets (**Abiertos**, **En Proceso** y **Resueltos**) y el acceso para cambiar tu contraseña.
- **Notificaciones (`/notificaciones`):** el botón superior muestra un indicador rojo con la cantidad de alertas sin leer. Desde la bandeja interna puedes abrir directamente cada ticket o marcar avisos como leídos individualmente o en bloque.

---

## 2. Guía para Usuario Estándar (Solicitante)

Al iniciar sesión verás en la barra superior las opciones **Mis Tickets** y **Nuevo Ticket**.

### 2.1 Registrar una Nueva Incidencia (`/mis-tickets/nuevo`)
1. Haz clic en **Nuevo Ticket** (o **+ Nuevo Ticket** desde tu bandeja).
2. Verifica el bloque **1. Datos del Solicitante**: tu nombre completo, cédula, sede, área y cargo se cargan automáticamente.
3. En **2. Detalles del Incidente** diligencia:
   - **Categoría Técnica** (*Hardware*, *Software*, *Redes* o *Periféricos / Telefonía*).
   - **Prioridad Sugerida** (*Baja*, *Media*, *Alta* o *Crítica*).
   - **Asunto Breve** y **Descripción Detallada del Fallo**.
   - **Evidencia Adjunta (opcional):** selecciona un archivo `.jpg`, `.jpeg`, `.png` o `.pdf` de máximo **5,00 MB**.
4. Pulsa **Generar Ticket de Soporte**.
   - **Alerta preventiva de duplicados:** si ya existe un ticket activo similar en tu área durante los últimos **30 minutos**, el portal mostrará un aviso con el código del caso previo para que elijas revisarlo o pulsar **Confirmar y crear de todas formas**.
5. En la pantalla de confirmación verás tu **código consecutivo único** (ej. `TK-0001`), el límite estimado SLA y los botones para abrir el expediente, ver tus tickets o registrar otro caso.

### 2.2 Seguimiento, Entrega de Información y Reapertura
1. En **Mis Tickets (`/mis-tickets`)** puedes filtrar tus reportes por código/asunto, estado, prioridad, **rango de fechas (Desde / Hasta)** y elegir cuántos registros ver por página (**25, 50 o 100**).
2. Haz clic en **Ver detalle** para abrir el expediente (`/tickets/{id}`):
   - Verás la descripción, técnico asignado, equipo vinculado, fechas de atención, evidencias descargables y el hilo cronológico de comentarios públicos (las notas técnicas internas de TI permanecen privadas).
   - Puedes agregar comentarios o adjuntar nuevas evidencias mientras el ticket esté activo.
3. **Si Soporte TI solicita información adicional (`PENDIENTE DE INFORMACIÓN`):**
   - Aparecerá un recuadro destacado con la casilla **Confirmar entrega de información solicitada**. Al enviar tu respuesta con esa opción marcada, el ticket volverá automáticamente a **En Proceso** y notificará al técnico asignado.
4. **Si el ticket está `RESUELTO` pero la falla persiste:**
   - Dentro de los **5 días calendario** posteriores al cierre verás el formulario **Reabrir Ticket**. Escribe el motivo obligatorio y confirma para pasarlo a estado **Reabierto**.
   - Superados los 5 días, el sistema deshabilita la reapertura y deberás registrar un nuevo ticket.

---

## 3. Guía para Ingeniero de Soporte (Técnico TI)

La sub-barra de navegación habilita: **Bandeja TI**, **Inventario TI**, **Reportes** y **Recuperaciones**.

### 3.1 Operación en Bandeja Global TI (`/ti/bandeja`)
- En la parte superior se muestran los 4 totalizadores institucionales (**Registrados**, **Tickets Activos**, **Sin Iniciar**, **Urgentes / Críticos**) más el contador de **Riesgo / Vencidos SLA**.
- Filtra combinando texto libre (ID, asunto, solicitante o cargo), estado, prioridad, sede, área clínica (dependiente de la sede), técnico asignado, categoría, código de equipo, rango de fechas, **Solo sin asignar**, **Mostrar anulados** y tamaño de página (**25 / 50 / 100**).
- Los casos se muestran ordenados por **prioridad vigente y fecha**, con su **semáforo SLA** (*En tiempo*, *En riesgo ≥75%*, *Vencido*).
- Desde la tabla puedes pulsar **Tomar** para autoasignarte un caso sin técnico, o **Gestionar** para abrir el expediente completo.

### 3.2 Uso desde Celular en Campo (Soporte Móvil)
1. Conéctate a la red Wi-Fi institucional/intranet y abre `http://<IP_SERVIDOR>:8080/login` en el navegador del celular.
2. La cabecera, tarjetas KPI, filtros y tablas se adaptan automáticamente a pantallas de `360px–430px`.
3. Al abrir un ticket (`/tickets/{id}`) y tocar **Seleccionar archivo** en la sección **Evidencias Adjuntas**, el navegador móvil te ofrecerá **tomar una foto directamente con la cámara** o elegir un archivo/PDF de la galería (máximo 5,00 MB).

### 3.3 Gestión del Expediente de Ticket (`/tickets/{id}`)
Desde el panel lateral **Gestión Técnica TI**:
1. **Asignación de Técnico:** autoasígnate el caso o reasígnalo a otro ingeniero activo. Al asignar un caso `ABIERTO` pasa a `EN_PROCESO` y registra la **Primera Asignación**.
2. **Equipo del Inventario:** vincula el computador afectado desde el catálogo de activos; el ticket quedará visible en la hoja de vida del equipo.
3. **Ajustar Prioridad y SLA / Corregir Categoría Técnica:** modifica la prioridad aprobada o la categoría escribiendo el **motivo obligatorio**. El cambio de prioridad recalcula el límite SLA y alerta al Administrador TI si sube a Alta o Crítica.
4. **Cambiar Estado Operativo:** cambia entre `EN_PROCESO` y `PENDIENTE_INFORMACION` respetando la matriz autorizada (no permite saltar directamente de `ABIERTO` a `RESUELTO`).
5. **Comentarios Públicos vs. Notas Internas:**
   - El primer comentario público enviado por TI registra automáticamente la **Primera Respuesta Efectiva**.
   - Marca **Nota Interna** para dejar diagnósticos técnicos visibles solo para TI (no notifica al solicitante).
6. **Resolver Ticket:** exige redactar el diagnóstico y la **solución técnica aplicada** antes de cerrar el caso y notificar al solicitante.
7. **Hoja de Vida Individual:** desde la ficha lateral puedes descargar el expediente completo del ticket en **PDF** o **Excel** (omitiendo automáticamente la cédula del solicitante).

### 3.4 Inventario TI, Reportes y Recuperaciones
- **Inventario TI (`/ti/inventario`):** busca equipos por código, hostname, serial, IP, CPU, RAM o disco (`SSD`/`HDD`), consulta cambios de hardware en la ficha técnica (`/ti/inventario/{id}`) y actualiza sede, área o estado de sincronización (por ejemplo, marcar `Auditoría pendiente`).
- **Reportes (`/ti/reportes`):** alterna entre **Reporte de Tickets** y **Reporte de Inventario TI**, aplica filtros combinados, verifica el conteo en vivo y exporta en **Excel (.xlsx)** o **PDF (.pdf)**. En modo Ingeniero de Soporte, los reportes omiten la cédula del solicitante por confidencialidad.
- **Recuperaciones (`/admin/recuperaciones`):** revisa solicitudes pendientes (con cédula enmascarada) y aprueba para generar el código temporal de 30 minutos de un solo uso o rechaza si no coincide la identidad.

---

## 4. Guía para Administrador de TI

Además de todas las funciones del Ingeniero de Soporte, la sub-barra habilita **Dashboard** y **Usuarios** (acceso exclusivo).

### 4.1 Administración de Usuarios (`/admin/usuarios`)
- **Directorio paginado:** busca por nombre, cédula, usuario o correo y filtra por sede, rol y estado.
- **Crear Colaborador (`/admin/usuarios/nuevo`):** diligencia todos los campos laborales (el selector de **Área** se filtra según la **Sede** elegida), asigna rol y contraseña temporal inicial. El sistema valida unicidad de cédula, usuario y correo, y obligará al usuario a cambiar la clave al primer ingreso.
- **Editar Colaborador (`/admin/usuarios/{id}/editar`):** actualiza datos laborales sin alterar la sede/área de sus tickets pasados. Si modificas el **Rol de Sistema**, el portal solicitará **confirmación explícita** antes de guardar y registrará el cambio en `bitacora_auditoria`.
- **Dar de Baja / Reactivar (`/admin/usuarios/{id}/baja`):**
  - Aplica **baja lógica** (`INACTIVO`) preservando el historial de tickets.
  - Impide inhabilitar tu propia cuenta o al último Administrador TI activo.
  - Si el técnico tiene tickets activos asignados, **exige seleccionar un técnico destino** para transferirlos automáticamente antes de completar la baja.

### 4.2 Anulación Justificada de Tickets y Código de Activo
- **Anular Ticket (en `/tickets/{id}`):** bloque exclusivo del Administrador TI para anular tickets duplicados, de prueba o improcedentes exigiendo justificación escrita. El ticket sale de las estadísticas KPI pero sigue consultable con el filtro *Mostrar anulados*.
- **Editar Código de Activo Institucional (en `/ti/inventario/{id}`):** permite modificar el código `EQ-XXXX` con justificación obligatoria, dejando registro en el historial del equipo y en `bitacora_auditoria`.

### 4.3 Dashboard Gerencial de KPIs (`/ti/dashboard`)
- Filtra por **Fecha Inicio**, **Fecha Fin** y **Sede Institucional**.
- Consulta en tiempo real:
  - Total de tickets válidos (anulados excluidos), activos, en riesgo/vencidos SLA, resueltos y tasa de reapertura.
  - **Cumplimiento SLA (%)**, **Tiempo Promedio de Resolución**, **Asignación** y **Primera Respuesta Efectiva**.
  - Uso real de almacenamiento de evidencias en **MB** frente a la capacidad configurada.
  - Gráficas de distribución por **Estado**, **Prioridad**, **Categoría**, **Sede**, **Top 5 Áreas**, **Top 5 Equipos** y **Comparativo Mensual** (abiertos, en proceso, resueltos).
  - Tabla de **Carga y Rendimiento por Ingeniero de Soporte** y consolidado de estado del parque de inventario TI.

---

## 5. Guía de Uso del Agente Local de Inventario (Windows Swing)

1. Ejecuta en el computador de consultorio u oficina:
   ```powershell
   java -jar agente-inventario-1.0.0.jar
   ```
2. En la ventana **NETCOM — Agente Local de Inventario**:
   - Ingresa la **URL del Servidor** (ej. `http://<IP_SERVIDOR>:8080`).
   - Ingresa el **Usuario TI** (`admin` o `ingeniero`) y su **Contraseña**.
   - Haz clic en **Conectar y Cargar Sedes**.
3. Selecciona la **Sede Institucional** y el **Área / Consultorio** donde se encuentra el computador.
4. Pulsa **Iniciar Auditoría y Sincronizar**:
   - Durante el escaneo la ventana impide el cierre accidental para evitar lecturas incompletas.
   - El agente extrae automáticamente UUID, serial de placa, placa base, CPU, RAM, almacenamiento (SSD/HDD), sistema operativo, hostname, IP y MAC (reportando `NO DISPONIBLE` si el fabricante omitió algún dato).
   - Al finalizar muestra si el equipo fue **CREADO** (nuevo código `EQ-XXXX`) o **ACTUALIZADO** y lista cualquier cambio de hardware detectado y notificado al portal.
