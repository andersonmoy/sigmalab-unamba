# SIGMALAB UNAMBA

Aplicación web para gestión de laboratorios. Frontend Angular, API Java/Spring Boot y PostgreSQL. Esta copia contiene código, pruebas y migraciones Flyway V1–V5, más la corrección del selector de equipos en planes preventivos.

## Funciones disponibles

Acceso y roles por laboratorio, auditoría, laboratorios, inventario y QR, incidencias, órdenes de mantenimiento con costos, planes preventivos, reservas, indicadores y CSV. La verificación rápida y 41 pruebas de integración PostgreSQL aprobaron el Bloque 6; queda pendiente la aceptación manual de todos los flujos y el cierre de calidad. No se presenta como producto terminado al 100 %.

## Instalación independiente en Windows PowerShell 5.1

Requisitos: Docker Desktop con motor Linux y conexión a internet para la primera compilación. En una PC distinta, clona el repositorio y ejecuta:

```powershell
git clone https://github.com/PROPIETARIO/REPOSITORIO.git
Set-Location -LiteralPath .\REPOSITORIO
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\Iniciar-SIGMALAB.ps1
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\Verificar-SIGMALAB.ps1
```

Abre `http://localhost:8095`. En el primer arranque el script genera un `.env` privado con contraseñas aleatorias y muestra la clave inicial de `admin` en la terminal local. Cambia esa clave al iniciar sesión. Si el puerto está ocupado, antes del primer inicio usa `Iniciar-SIGMALAB.ps1 -Puerto 8096`.

La instalación del compañero crea **su propia base de datos vacía** en el volumen Docker de su PC. GitHub solo comparte el código: no incluye cuentas, datos de laboratorio, contraseñas ni los respaldos de otra instalación. Nunca copies `.env` ni un volumen PostgreSQL desde otra computadora.

Para trabajar por separado, el compañero puede clonar, crear una rama local y publicar su evolución en un repositorio privado propio. No hace falta compartir una cuenta de administrador de SIGMALAB ni la contraseña de GitHub. Si ambos usan una misma PC, hay que configurar otro nombre de proyecto Compose además de otro puerto antes del primer arranque; la ruta sencilla es trabajar en PCs distintas.

## Organización

- `frontend/`: Angular 22 y `package-lock.json` para `npm ci`.
- `backend/`: Spring Boot, seguridad, API, pruebas y migraciones de PostgreSQL.
- `docs/`: alcance, diseño, contratos y detalles funcionales de cada módulo.
- `compose.yaml`, `Dockerfile` y scripts `*.ps1`: construcción, inicio, verificación, detención y respaldo local.

`docs/SIGMALAB_Plan_Maestro_Desarrollo.md` describe el alcance previsto; los documentos `B3_SERVICIO.md`, `B4_RESERVAS.md`, `B5_INDICADORES.md` y `B6_PLANES_PREVENTIVOS.md` describen lo implementado y sus límites. El diseño de referencia se conserva en `docs/referencias/`.

## Desarrollo y pruebas

Con JDK 21, Maven 3.9, Node 24 y PostgreSQL 17: `mvn test` desde `backend/`; `npm ci` y `npm run build` desde `frontend/`. Docker realiza la compilación de la aplicación sin instalar esas herramientas en Windows. `Verificar-SIGMALAB.ps1` es una comprobación rápida, no sustituye las pruebas integradas ni los recorridos manuales.

El Compose escucha solo en `127.0.0.1`; no publiques ese contenedor directamente en internet. Para detener sin borrar datos, usa `Detener-SIGMALAB.ps1`. Para un respaldo de base, usa `Respaldar-SIGMALAB.ps1` y guarda la copia fuera del repositorio.

## Trabajo pendiente

Completar pruebas manuales de roles y flujos, ensayar una restauración, verificar compatibilidad y rendimiento, y priorizar avisos, evidencias adjuntas e intervalos de disponibilidad. Mantén las migraciones aplicadas como inmutables: cualquier cambio de esquema nuevo va en una siguiente migración.
