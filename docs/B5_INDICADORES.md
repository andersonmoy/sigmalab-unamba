# SIGMALAB · Bloque 5: indicadores y reportes

Actualizacion incremental sobre V4. No necesita migracion nueva: consulta eventos y datos reales existentes.

## Reporte disponible

Filtro obligatorio por laboratorio y periodo de hasta 366 dias, con fecha de corte y zona America/Lima. Solo administrador o encargado del laboratorio puede consultarlo/exportarlo.

- Incidencias creadas y atendidas en el periodo. Primera atencion: media en horas corridas desde creacion hasta primer evento EN_ATENCION; muestra atendida y total creado.
- Tiempo hasta resolucion: media desde creacion hasta ultimo evento RESUELTA de casos creados en el periodo que aun estan resueltos/cerrados. El seguimiento completo usa los casos actualmente cerrados con cierre en el periodo, diagnostico, solucion, asignacion e inicio de atencion. Porcentajes sin denominador y promedios sin muestra muestran Sin datos.
- Costo: suma de filas de costos para ordenes actualmente VERIFICADAS con evento FINALIZADA en el periodo. Corresponde a costos tecnicos registrados en PEN, no a gasto financiero institucional.
- Reservas: numero y horas de reservas actualmente APROBADAS con inicio en el periodo. Es planificacion, no prueba de uso real.
- Cinco equipos con mas reportes no cancelados en el periodo, y tendencia mensual de incidencias.
- CSV por equipo del laboratorio con conteos de incidencias y ordenes preventivas verificadas del periodo. Maximo 5000 filas; nombres se escapan para evitar formulas en hojas de calculo.

## Verificacion

Compilacion Angular de produccion y 40 pruebas de integracion PostgreSQL/Spring aprobadas. Incluyen acceso denegado a docente, filtros de reporte, valores nulos sin muestra y escape de formulas CSV. El instalador PowerShell 5.1 verifica hashes, exige Flyway V4 y crea respaldo pg_dump + archivos antes de actualizar. Ejecucion Windows del usuario pendiente.

## Limites de interpretacion

No se calcula disponibilidad tecnica ni porcentaje de ocupacion porque faltan intervalos historicos fiables de indisponibilidad y versiones historicas del horario operativo. No se afirma mejora antes/despues del piloto sin linea base medida. El recuento por equipo usa ubicacion actual en el CSV, no ubicacion historica; las incidencias del informe usan laboratorio guardado al registrarlas. Reaperturas y cancelaciones posteriores afectan los indicadores que consultan estado actual. La muestra y reglas aparecen en cada tarjeta. Falta validacion manual de la vista en Windows y ensayo de restauracion completo.
