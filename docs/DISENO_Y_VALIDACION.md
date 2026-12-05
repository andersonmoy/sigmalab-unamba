# Diseño y validación — 4 de diciembre de 2026

Referencia: SIGMALAB UNAMBA – Maqueta funcional(1).html, código HTML/CSS/JavaScript leído completo.

## Cambios
- Navegación horizontal y contenido centrado como en la referencia.
- Paneles compactos de aspecto metálico, detalles angulares, brillo cian, fondo geométrico animado y barrido tenue.
- Acceso en dos paneles, jerarquía tipográfica y espaciado unificados en usuarios, auditoría, cuenta y diálogos.
- Eliminadas las tarjetas de próximos módulos, el rótulo Bloque 1 y los párrafos promocionales/de desarrollo.
- Acciones conectadas a rutas existentes; métricas obtenidas de la API. No se agregaron cifras ni funcionalidades simuladas.
- El nombre predeterminado del laboratorio piloto se presenta sin el sufijo editorial «por confirmar». No se modifica el registro en PostgreSQL ni se afirma que exista un laboratorio institucional confirmado.
- Navegación por teclado, diálogo nativo, foco visible, diseño móvil y respeto a movimiento reducido.

## Comprobaciones
Compilación Angular de producción aprobada. Prueba automatizada en Chromium con frontend compilado y API Spring Boot/PostgreSQL real a través de proxy local de prueba: login, cambio obligatorio de contraseña, nuevo acceso, panel con datos, diálogo de usuario y cierre con Escape, auditoría, cuenta, navegación móvil de 390 px sin desbordamiento horizontal, movimiento reducido y logout. Sin excepciones JavaScript durante el recorrido. Inspección visual de capturas de escritorio y móvil.

El usuario confirmó previamente arranque Docker y verificación rápida en Windows. Esta actualización todavía debe reconstruirse y revisarse en su PC. No se ejecutó Docker Windows aquí. No se repitieron las 20 pruebas backend porque no se modificó código backend. La prueba visual usa la API existente y una base de prueba independiente, no los datos del usuario.

## Instalación
Aplicar-Y-Verificar-Diseno.ps1 -Proyecto "$env:USERPROFILE\Desktop\SIGMALAB_Bloque1"

El instalador verifica hashes, respalda los archivos reemplazados, aplica fuentes y documentación, ejecuta Iniciar-SIGMALAB.ps1 y Verificar-SIGMALAB.ps1. No modifica .env, usuarios ni volúmenes. Después recargar el navegador con Ctrl+F5.

## Alcance pendiente
Este paquete mejora las pantallas existentes. Inventario, QR, incidencias, mantenimiento, reservas e indicadores de operación siguen pendientes. No representa un 80 % funcional terminado. El objetivo solicitado de presentar 80 % exige completar y validar esos flujos con persistencia y permisos. Próxima prioridad: laboratorio e inventario; después incidencias, mantenimiento y reservas.
