# Bloque 6 · Planes preventivos

## Función

El administrador y el encargado del laboratorio registran un plan por equipo con técnico activo, intervalo de 7 a 365 días, próxima fecha y actividades previstas. La pantalla «Planes preventivos» se abre desde «Mantenimiento». Los planes se pueden pausar, reanudar y ajustar; las órdenes ya emitidas permanecen en el historial.

La generación automática se ejecuta diariamente a las 00:10 hora de Lima mientras la aplicación está encendida. Genera una orden preventiva por cada plan activo con fecha vencida. El encargado también puede pulsar «Generar orden» cuando la fecha se cumple. Ambas rutas usan el mismo bloqueo transaccional y un índice único por plan y fecha para evitar duplicados. La nueva orden se programa para el día de ejecución. Si el plan estuvo vencido varios intervalos, se crea una única orden y la siguiente fecha avanza al primer intervalo posterior a hoy; la fecha original vencida queda en `plan_due`. No se inventan órdenes retroactivas.

Un equipo de baja, un laboratorio inactivo o un técnico deshabilitado/sin permiso no generan órdenes. Se conserva el plan para que el encargado lo corrija. La generación manual devuelve conflicto y la automática vuelve a intentarlo mañana. La orden sigue el flujo existente: programada, ejecución técnica, finalización y verificación por encargado; costos y auditoría permanecen asociados.

## Migración y seguridad

`V5__preventive_plans.sql` agrega `preventive_plan` y referencia opcional `plan_id/plan_due` a `maintenance_order`. Los datos de órdenes anteriores no se modifican. El instalador verifica que V4 exista, hace copia de PostgreSQL y de los archivos reemplazados antes de reconstruir y verifica V5 después. Nunca extraer el ZIP de código completo sobre la instalación existente.

Permisos: ADMIN y ENCARGADO del laboratorio pueden consultar, crear, editar y generar. El técnico ve la orden asignada en Mantenimiento, sin administración del plan. Los demás roles no ven planes. Los endpoints de escritura exigen sesión y CSRF, y la edición usa versión optimista.

## Validación

El flujo automatizado comprueba migración desde versiones previas, separación por rol, generación única, vínculo con orden, avance de fecha y conflicto de versión. Compilación Angular aprobada y suite PostgreSQL: 41 pruebas, cero fallos y cero errores. En Windows aún faltan instalación y recorrido manual (crear plan con fecha de hoy, generar orden, comprobar que el segundo intento no duplica, ejecutar y verificar la orden).
