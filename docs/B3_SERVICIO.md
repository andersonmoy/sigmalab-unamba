# SIGMALAB · Incidencias y mantenimiento operativo

4 de diciembre de 2026. Actualizacion incremental de una instalacion V2 existente (Angular, Spring Boot, PostgreSQL).

## Funciones

- Reporte de incidencias desde la ficha de un equipo; codigo INC automatico, descripcion, laboratorio y reportante reales.
- Acceso del reportante a sus casos. Encargado y administrador clasifican/asignan; solo el tecnico asignado atiende. Historial inmutable y auditoria global.
- Transiciones NUEVA, ASIGNADA, EN_ATENCION, EN_ESPERA, RESUELTA, CERRADA y CANCELADA; motivos obligatorios y diagnostico/solucion al resolver.
- Ordenes OT preventivas o correctivas, opcionalmente vinculadas a una incidencia del mismo equipo; tecnico designado y fecha programada.
- Ejecucion, resultado, verificacion y costos PEN por concepto, cantidad y precio; importes calculados por PostgreSQL. Eventos y costos append-only.
- Filtros, paginacion, fichas, indicadores de casos abiertos/ordenes activas y rutas de navegacion. Rechazo de versiones obsoletas y operaciones fuera de rol.
- La incidencia no se resuelve/cancela si conserva ordenes sin verificar/cancelar. El estado del equipo sigue siendo un dato administrativo independiente de la orden.

## Validacion

- Compilacion Angular de produccion.
- 38 pruebas de integracion aprobadas (0 fallos) con Spring Security + PostgreSQL 17: recorrido docente/encargado/tecnico, asignacion, orden correctiva, costos, cierre, visibilidad, errores de permisos; migracion V2 a V3 sin perder equipo.
- Instalador PowerShell 5.1 con hashes de paquete y respaldo PostgreSQL antes de copiar codigo. El usuario debe verificar en su Windows el arranque Docker, migracion V3 y recorrido visual.

## Recorrido de demostracion

1. Tener un equipo en un laboratorio activo y un usuario TECNICO de ese laboratorio con clave ya cambiada.
2. Desde Equipos > Ficha > Reportar incidencia, registrar una falla.
3. En Incidencias, asignar el tecnico y la prioridad. Iniciar atencion con la cuenta tecnica.
4. En Mantenimiento, crear orden correctiva desde la incidencia, elegir el tecnico, iniciar, registrar costo y finalizar.
5. Con la cuenta administradora, verificar la orden. Con la tecnica, resolver incidencia con diagnostico y solucion; cerrar con administrador.
6. Revisar eventos, indicadores del panel y Auditoria. Los datos de demostracion deben identificarse como tales.

## Limites reales

No existen aun recurrencia automatica de planes preventivos, archivos adjuntos, avisos, reservas, reportes historicos ni restauracion integral ensayada en Windows. Los costos se agregan como filas inmutables y no tienen edicion/correccion contable. El codigo QR con localhost funciona solo en el PC. Un cierre de orden no cambia automaticamente el estado del equipo. No presentar este bloque como el producto completo ni como 80 % verificado.
