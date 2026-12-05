# Contexto y Reglas del Proyecto: NETCOM Help Desk & Inventario (Clínica Girón)

## 1. Regla de Oro (Alcance Estricto)
- Cumplir estrictamente los 57 Requisitos Funcionales (RF) y 48 Requisitos No Funcionales (RNF) definidos en @[Requisitos Oficiales](docs/requisitos.md).
- PROHIBIDO inventar funcionalidades, módulos, roles o campos que no estén respaldados por los RF/RNF.
- Antes de ejecutar comandos destructivos en terminal o modificar la base de datos, presentar el plan y esperar confirmación explícita.
- **Jerarquía de verdad ante diferencias:**
  1. Los requisitos en `docs/requisitos.md` mandan por encima de cualquier pantalla.
  2. Los campos, flujos y validaciones actualizadas se toman de `docs/referencia-eclipse/`.
  3. La estética visual, espaciado y colores se toman de `docs/referencia-figma/`.

## 2. Arquitectura Híbrida Oficial (Innegociable)
- **Portal Web (`helpdesk-web`):** 100% Java 21 + Spring Boot + Thymeleaf (HTML/CSS puro) + Spring Data JPA + Spring Security + MySQL 8.
- **Restricción de Frontend:** NO usar React, Angular, Vue ni backends en JavaScript/Node.js. Las vistas se renderizan con Thymeleaf desde Java (compatibles con Chrome, Edge, Firefox y zoom 125%-150%, RNF-26 y RNF-46).
- **Agente Local de Inventario (proyecto separado posterior):** Aplicación de escritorio ligera en Java 21 + Swing para Windows 10/11 que lee hardware real (PowerShell CIM/WMI) y envía datos por REST al portal web (RF-45, RF-46, RF-50, RNF-45).

## 3. Identidad Visual Corporativa (RNF-23)
- Fondo general: `#F4F9FB`
- Barra superior y títulos: `#2B3990`
- Botones principales y acentos: `#0095D9`
- Estados positivos / resueltos: `#8BC53F`
- Logo oficial ubicado en `src/main/resources/static/img/logo-netcom.png`

## 4. Reglas Técnicas y de Seguridad
- Capa estricta: `Controller -> Service -> Repository -> Entity (JPA)`.
- Contraseñas cifradas obligatoriamente con BCrypt (RNF-33). Nunca guardar ni mostrar contraseñas en texto plano.
- Validación de evidencias (.jpg, .jpeg, .png, .pdf, máx 5 MB) verificando firma binaria / Magic Bytes en servidor (RF-21, RNF-37).
- Consultas parametrizadas (protección SQL Injection, RNF-30) y bitácora de auditoría inmodificable (RNF-38).
- Los 3 roles únicos del sistema son: `ADMINISTRADOR_TI`, `INGENIERO_SOPORTE` y `USUARIO_ESTANDAR` (RF-06 a RF-08).
- Sedes oficiales precargadas: Clínica Girón, PAS Nuevo Girón y PAS Malpaso con sus 44 áreas/consultorios (RNF-14, RNF-48).