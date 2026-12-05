# Bloque 2 · Laboratorios e inventario

Fecha: 4 de diciembre de 2026. Angular + Spring Boot + PostgreSQL; conserva el diseño aprobado.

## Funcionalidad entregada
- Administrador: alta y edición de laboratorios con código, nombre, ubicación, capacidad y estado. Puede renombrar el laboratorio piloto existente.
- Equipos: alta, edición, búsqueda, filtros por laboratorio/estado y paginación de 25 resultados.
- Código EQ automático único; código patrimonial opcional, único sin distinguir mayúsculas. Categorías predefinidas: computadora, monitor, proyector, impresora, red, periférico y otro.
- Marca, modelo, serie, patrimonio, ubicación/puesto y observaciones. El puesto se registra como texto, no como un catálogo independiente en este bloque.
- Estados: operativo, averiado, en mantenimiento y baja. La baja es definitiva y conserva el equipo.
- Historial con actor, hora de Perú, motivo obligatorio y cambios antes/después. Auditoría global de equipos y laboratorios.
- QR descargable con enlace a la ficha. Si requiere login, vuelve a la ficha después de autenticar y, si corresponde, cambiar la clave inicial.
- Panel con cantidades reales por estado, obtenidas desde PostgreSQL y filtradas por permisos.

## Permisos y reglas
ADMIN puede administrar todos los laboratorios y transferir equipos. ENCARGADO y TECNICO pueden registrar/editar equipos de sus laboratorios. DOCENTE y ESTUDIANTE tienen consulta en sus laboratorios. La API verifica estos permisos independientemente de la interfaz.

Los laboratorios inactivos conservan sus registros pero no aceptan altas/ediciones de equipos. No pueden desactivarse con equipos que no estén dados de baja. Solo ADMIN puede trasladar entre laboratorios. Las ediciones obsoletas se rechazan con 409; cerrar y volver a abrir la ficha antes de reintentar. El historial es inmutable mediante trigger PostgreSQL. Los responsables con acceso directo administrativo a la base mantienen sus capacidades de administración: el trigger no sustituye controles operativos.

## Validación realizada
- 36 pruebas de integración aprobadas, 0 fallos y 0 errores: 20 de identidad y 16 de inventario/migración.
- Migración V1 a V2 verificada conservando usuarios, hash de contraseña, versiones, permisos y laboratorio preexistentes.
- Instalación limpia npm ci y compilación Angular de producción aprobadas.
- JAR Spring Boot con Angular integrado ejecutado con PostgreSQL real. 8 recorridos/checks de navegador aprobados: acceso, laboratorio, equipo/QR bajo CSP, estado/historial, duplicado, búsqueda/persistencia, indicadores y enlace QR con login/móvil.
- QR GIF decodificado con un lector independiente ZXing.
- Capturas revisadas para ficha, panel y móvil 390 px. Sin excepciones JavaScript en el recorrido; diálogo sin desbordamiento horizontal.
- No se ejecutó el instalador en Windows/Docker de este entorno. Ese paso corresponde al PC del usuario. Se revisaron los comandos y se conservó la captura de procesos compatible con PowerShell 5.1 ya utilizada por el usuario.
- Para compilar localmente en el entorno de validación (JDK sin ct.sym), se usó source/target 21 en Maven. El proyecto/Docker mantiene Java 21 y la configuración release estándar.

## Actualización segura
Usar SIGMALAB_Bloque2_Inventario.zip sobre Desktop/SIGMALAB_Bloque1. El script verifica hashes, respalda PostgreSQL en formato custom, comprueba el catálogo del dump, respalda fuentes, aplica la actualización, reconstruye y confirma Flyway V2. No elimina datos, volúmenes ni .env. Mantener los respaldos fuera del equipo cuando sea posible. Un respaldo en formato custom no equivale a una restauración probada; la restauración operativa sigue pendiente.

El ZIP Completo es una copia del código para recuperación o instalación nueva. No volver a extraerlo sobre la instalación existente para actualizar.

## Recorrido para demostrar el avance
1. Abrir Laboratorios y editar el piloto con el nombre/ubicación reales, o crear un laboratorio de demostración identificado como tal.
2. Abrir Equipos y registrar un equipo con nombre, categoría, ubicación y código patrimonial si existe.
3. Abrir Ficha / QR, descargar la etiqueta y revisar el primer movimiento.
4. Editar el equipo a Averiado e indicar un motivo; observar el historial y el panel actualizado.
5. Buscar por código o patrimonio y recargar la página para comprobar persistencia.
6. Mostrar Auditoría. Para demostrar permisos, crear una cuenta docente o estudiante desde Usuarios, asignarla al laboratorio y comprobar la consulta sin edición.

No se cargan equipos ficticios automáticamente. Los datos QA usados durante las pruebas están aislados y no forman parte de la entrega.

## Límite del QR local
Con la dirección localhost:8095, el enlace funciona en el mismo PC. Un teléfono no puede abrir el localhost del PC: para usar QR desde otros dispositivos habrá que configurar un despliegue accesible por red/HTTPS y generar allí las etiquetas. No se habilitó exposición de red en esta entrega.

## Pendiente
Incidencias y asignación técnica, órdenes de mantenimiento, reservas con control de cruces, reportes e integración operativa. El estado En mantenimiento del inventario no representa por sí solo una orden de mantenimiento. El bloque no acredita un 80 % de la aplicación completa.
