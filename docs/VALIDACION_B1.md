# Validación del bloque 1

Fecha: 4 de diciembre de 2026. Entorno de ejecución de estas comprobaciones: Linux x86_64, JDK 21.0.13.1, Spring Boot 3.5.16, PostgreSQL nativo temporal 17.12, Node 24.22.3 y Angular 22.3.2.

## Resultado

- Compilación de producción Angular: correcta; TypeScript y plantillas estrictas verificados.
- Maven package: BUILD SUCCESS; JAR ejecutable generado con la interfaz Angular incluida.
- Integración backend: **20 pruebas, 0 fallos, 0 errores, 0 omitidas**.
- HTTP real contra el JAR y PostgreSQL: **16 comprobaciones aprobadas**.
- Inspección en Chrome: pantalla de acceso Angular renderizada y ruta /#/usuarios sin sesión redirigida a /#/acceso.

Se corrigió la autorización de los archivos main-*.js y styles-*.css que Angular produce en la raíz del build. Se desactivó la inserción de CSS crítico inline en la compilación para respetar la política CSP del servidor sin permitir scripts inline.

## Casos de integración ejecutados

- initialPasswordMustChangeBeforeWorking — aprobado.
- studentCannotManageUsers — aprobado.
- recoveryWorksOnceAndRevokesSessions — aprobado.
- passwordRejectsShortOrSameAndRecordsRemain — aprobado.
- csrfRequiredForLogin — aprobado.
- anonymousCannotReadAccounts — aprobado.
- loginRateIsBounded — aprobado.
- deactivationRevokesExistingSession — aprobado.
- loginAndLogoutInvalidateSession — aprobado.
- duplicateUserAndBadGrantRejected — aprobado.
- lastAdminCannotLoseAccess — aprobado.
- credentialsAreRequired — aprobado.
- freshCsrfEndpointWorks — aprobado.
- labScopeDoesNotExposeOtherLabs — aprobado.
- staleEditRejected — aprobado.
- auditCannotBeChangedAndContainsNoSecrets — aprobado.
- csrfRequiredForAdminMutation — aprobado.
- roleChangeRevokesExistingSession — aprobado.
- expiredRecoveryAndOldRecoveryRejected — aprobado.
- administratorCreatesAccountWithoutLeakingHash — aprobado.

## Comprobaciones HTTP ejecutadas

- HTML Angular servido por Spring Boot — aprobado.
- Recurso styles-7ESISDIQ.css — aprobado.
- Recurso main-IVKTKGTA.js — aprobado.
- CSP sin scripts inline — aprobado.
- API privada rechaza sesión anónima — aprobado.
- Login sin CSRF rechazado — aprobado.
- Login con CSRF y cookie — aprobado.
- Cambio inicial obligatorio — aprobado.
- Cambio de clave real — aprobado.
- Sesión terminada tras cambio de clave — aprobado.
- Nuevo acceso válido — aprobado.
- Cuenta guardada mediante API — aprobado.
- Cuenta recuperada desde PostgreSQL — aprobado.
- Auditoría consultable — aprobado.
- Logout real — aprobado.
- Cookie anterior sin acceso — aprobado.

## Límites de la verificación

Docker Desktop y PowerShell 5.1 no están disponibles en este entorno; el Dockerfile, Compose y scripts se revisaron, pero **la construcción con Docker y su ejecución en el Windows del usuario siguen pendientes**. La compilación nativa del mismo código y la ejecución del JAR sí fueron comprobadas.

La inspección de navegador de esta entrega cubre acceso y redirección de una ruta protegida; no es una prueba visual completa de todos los formularios autenticados ni una certificación de accesibilidad. Firefox, móvil real, pruebas de carga, vencimiento por 30 minutos de inactividad, respaldo/restauración de Docker y continuidad de operación están pendientes.

Las pruebas de permisos y persistencia de cuentas sí se ejecutaron por API con PostgreSQL real; no usaron mocks de repositorio ni H2. El motor temporal de pruebas escucha solo en loopback y no necesita sockets Unix, para poder ejecutarse en entornos restringidos. Mockito usa su motor de subclases; estos casos no necesitan instrumentación dinámica.

Las credenciales de pruebas son datos artificiales del test. No se incluyen cuentas demo en la inicialización de la aplicación ni en el ZIP. En Windows se crea una clave inicial aleatoria local para admin.

Este resultado valida el bloque de identidad, no el producto final. Inventario, QR, incidencias, mantenimiento, reservas y reportes permanecen pendientes.

## Corrección de inicio PowerShell 5.1
El primer intento del usuario se interrumpió al capturar progreso de Docker en stderr con ErrorActionPreference Stop. Inicio corregido con Start-Process, redirecciones separadas y ExitCode. Incluye respaldo del script anterior; conserva .env y volúmenes. Revisión estática y verificación de paquetes realizadas; reintento Windows pendiente. No se volvieron a ejecutar pruebas backend por este cambio exclusivo del lanzador.

- 2026-12-04: segundo inicio superó el error PowerShell pero falló npm ci. Reproducido EUSAGE por paquetes opcionales ausentes del lockfile. Se completó package-lock.json conservando todas las resoluciones existentes. Instalación limpia npm ci y compilación Angular aprobadas; resolución dry-run para linux/x64/musl aprobada. Docker Windows pendiente de reintento con SIGMALAB_Correccion_Npm.zip.
