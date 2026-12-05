# SIGMALAB · Bloque 4: reservas y agenda

Desarrollo incremental sobre la instalacion V3. Angular + Spring Boot + PostgreSQL, migracion V4.

## Funciones implementadas

- Horario semanal configurable por laboratorio y dia; sin horarios inventados. El administrador/encargado debe fijarlo antes de aceptar solicitudes.
- Solicitudes por docente y encargado (administrador global); el encargado/administrador aprueba o rechaza con motivo. Nadie aprueba su propia solicitud.
- Reserva operativa directa del encargado/administrador con motivo, claramente distinta de aprobar una solicitud propia.
- Capacidad por laboratorio, intervalo futuro en el mismo dia de hasta 12 horas, horario semanal, permisos y conflictos revisados en el servidor.
- Solo una reserva APROBADA ocupa la agenda; las solicitudes pueden coincidir. La tabla calendar_occupancy tiene restriccion de exclusion PostgreSQL GiST para impedir cruces concurrentes. Horarios contiguos se permiten.
- Cancelacion futura con motivo e historial. Bloqueos para cierres/mantenimiento; modo urgente cancela reservas futuras afectadas con motivo, todo en una transaccion.
- Un cambio de horario o aforo no puede dejar reservas futuras aprobadas fuera de reglas. Estudiantes ven reservas aprobadas de su laboratorio, sin fichas privadas del solicitante.
- Vista de agenda, formularios, configuracion de horarios, bloqueos, estados y panel con datos reales.

## Pruebas

- Compilacion Angular de produccion.
- 39 pruebas de integracion aprobadas, 0 fallos, con PostgreSQL 17; incluyen roles y migraciones de V1/V2 a la version actual; solicitudes superpuestas, una aprobacion en conflicto, franjas contiguas, bloqueo urgente, privacidad estudiantil, cambio de aforo y horario rechazado si afectaria reservas futuras.
- Instalador PowerShell 5.1 con hashes SHA256, respaldo pg_dump y respaldo de fuentes antes de aplicar archivos o migracion. Windows/Docker del usuario pendiente de verificar.

## Demostracion

1. En Laboratorios, definir ubicacion y capacidad real del laboratorio activo.
2. En Reservas, seleccionar el laboratorio y configurar los dias y horas operativos confirmados.
3. Con cuenta DOCENTE del laboratorio solicitar una actividad futura dentro del horario.
4. Con una cuenta ENCARGADO diferente o ADMIN aprobar la solicitud. Si es la misma persona, usar reserva operativa directa con motivo, no autoaprobacion.
5. Crear solicitud solapada e intentar aprobarla: se rechaza; una franja contigua se acepta.
6. Crear un bloqueo y, si corresponde, elegir explicitamente el modo urgente para cancelar las reservas futuras afectadas. Revisar el historial y la auditoria.

## Limites

No se implementan reservas recurrentes, horarios distintos por fechas especiales o feriados, reprogramacion atomica, registro de uso real ni avisos internos/correo. Cambiar horario requiere que no existan reservas futuras aprobadas; se cancela/replanifica antes. La restriccion de calendario cubre reservas y bloqueos de sala; una orden de mantenimiento B3 no genera bloqueo automatico. No declarar el sistema completo o 80 % verificado; falta ensayo de restauracion y pruebas Windows de este bloque.
