# SIGMALAB UNAMBA — Plan maestro de desarrollo

Versión 1.1 • 4 de diciembre de 2026

Documento de análisis y especificación propuesto a partir de **Monografia_SIGMALAB_UNAMBA_Corregida.docx**. Su finalidad es preparar el desarrollo de la aplicación web antes de recibir el diseño visual. La monografía original no se modifica. Este plan describe el alcance final. B1 se implementó posteriormente y sus comprobaciones están en el paquete de código; el resto del software y la validación institucional siguen pendientes.

## 1. Resultado de la revisión

SIGMALAB tiene un propósito coherente y un alcance viable: gestionar equipos, incidencias, mantenimiento y reservas en un laboratorio de cómputo de la Escuela de Ingeniería Informática y Sistemas de la UNAMBA durante un periodo académico. No corresponde al proyecto de redes de Ingeniería Civil. El sistema debe conectar esos procesos mediante un historial técnico, permisos y mediciones verificables.

La monografía es una propuesta académica inicial, no una especificación lista para programar. Contiene portada, resumen, introducción, problemática, objetivos e hipótesis, justificación y referencias. Sus tres imágenes son dos emblemas y un mapa del problema; no contiene un modelo de datos, diagramas de procesos implementables ni diseños de pantallas. La revisión del contenido también comprobó que no existen tablas o cuadros de texto con requisitos adicionales.

Se realizaron tres pasadas: (1) lectura completa del contenido y de las imágenes para fijar el alcance; (2) traducción de objetivos a módulos, datos, permisos y estados; (3) contraste entre flujos, restricciones, indicadores y pruebas, especialmente en operaciones simultáneas y cierres de registros.

**Criterio de finalización:** “funcional al 100 %” significará que todos los requisitos obligatorios del alcance acordado tienen implementación y pruebas aprobadas, con instalación, respaldo y recuperación comprobados. No significa prometer ausencia absoluta de errores ni dar por demostradas las hipótesis académicas antes del piloto.

### 1.1 Hallazgos y correcciones necesarias

| ID | Hallazgo en la fuente | Consecuencia | Resolución de diseño propuesta |
|---|---|---|---|
| H01 | El diagnóstico se declara preliminar en resumen y problemática. | No es correcto presentar deficiencias institucionales como hechos comprobados. | Validar inventario, responsables y prácticas reales antes del piloto; mantener los datos demostrativos separados. |
| H02 | La delimitación indica un laboratorio; otras secciones hablan en plural. | Puede crecer el alcance sin control. | Piloto de un laboratorio; modelo con identificador de laboratorio para admitir expansión futura. |
| H03 | Se mencionan estudiantes, docentes, técnicos y administradores, sin matriz de permisos. | Una pantalla accesible podría permitir acciones indebidas. | Añadir encargado como función operativa propuesta y comprobar permisos en servidor y por registro. |
| H04 | “Estado del equipo” no está definido. | Se puede confundir baja patrimonial, falla y mantenimiento. | Separar ciclo de vida administrativo, condición técnica e indisponibilidad temporal. |
| H05 | El seguimiento de incidencias no define transiciones ni responsables. | Casos cerrados sin diagnóstico o sin atención verificable. | Máquina de estados con asignación, resolución técnica y cierre validado. |
| H06 | Reservas sin reglas de aprobación, cancelación ni concurrencia. | Dos reservas pueden ocupar el mismo laboratorio. | Agenda unificada con bloqueos de mantenimiento y validación transaccional. |
| H07 | La justificación económica requiere comparar reparaciones. | Un inventario e incidencias por sí solos no registran costos. | Registrar costos y moneda en intervenciones técnicas; no convertirlo en contabilidad institucional. |
| H08 | No se precisan fórmulas, periodos ni denominadores de indicadores. | El panel puede mostrar cifras no reproducibles. | Definiciones en la sección 10 y datos históricos desde el primer día. |
| H09 | El método dice “aceptar o rechazar” la hipótesis. | Un antes/después simple no demuestra causalidad. | Definir protocolo y muestra; informar evidencia favorable, insuficiente o contraria. En pruebas estadísticas, no rechazar H0 no equivale a demostrarla. |
| H10 | Se cita ISO/IEC 25010:2023 sin criterios de verificación propios. | Nombrar una norma no acredita cumplimiento ni certificación. | Vincular requisitos de calidad a pruebas medibles; verificar la terminología de la edición antes de afirmar conformidad. |
| H11 | No hay autenticación, recuperación de acceso, archivos ni continuidad operativa. | Una maqueta podría parecer completa pero no ser operable. | Incluir estos componentes en la definición de entrega. |
| H12 | No hay cronograma técnico, EDT, riesgos ni responsables operativos. | Resulta difícil controlar avance y aceptar entregables. | Desarrollo por bloques con evidencia y responsable, sin inventar presupuesto o fechas institucionales. |

La página oficial de la escuela enumera laboratorios, pero no prueba su estado operativo actual. La resolución citada sí trata sobre presentación de investigaciones y criterios de contenido y diagramación; no autoriza el despliegue del sistema ni prescribe su arquitectura. La ficha oficial de ISO presenta un modelo de calidad de producto de nueve características; este plan no reproduce ni certifica el estándar completo. Fuentes al final.

## 2. Alcance y decisiones de trabajo

**Actualización del usuario:** la monografía es contexto y no limita los requisitos necesarios. El frontend se implementa con Angular, por la indicación del usuario; ejecución local en Windows con Docker Desktop. Las exclusiones de la monografía son referencias iniciales, no prohibiciones del usuario.

**Confirmado por la monografía:** inventario, fichas QR, incidencias, asignación técnica, mantenimiento preventivo y correctivo, reservas, indicadores, roles, permisos y auditoría. Web utilizable desde computadora y teléfono. Piloto en un laboratorio durante un periodo académico.

**Fuera del alcance explícito:** compras automáticas, integración financiera institucional y aplicación móvil nativa.

**Propuestas adicionales necesarias para operar:** cuentas administradas, recuperación de acceso, archivos de evidencia, avisos dentro del sistema, exportaciones, historial de ubicaciones, costos técnicos, bloqueos de agenda, respaldos y procedimiento de restauración. No son requisitos textuales de la monografía.

**Pospuestos salvo cambio de alcance:** WhatsApp/SMS, correo automático, inicio de sesión institucional, conexión con patrimonio universitario, descubrimiento automático de equipos, sensores, IA predictiva, almacén de repuestos, préstamos de equipos, reservas recurrentes y aprobación por varios niveles. Los repuestos usados se registran como conceptos de costo, sin controlar existencias.

### 2.1 Valores iniciales propuestos, configurables

| Decisión | Base de desarrollo | Pendiente institucional |
|---|---|---|
| Alta de usuarios | Administrador crea cuentas; no hay registro público. | Listado de usuarios y autoridad que habilita cuentas. |
| QR | Abre identificación mínima del equipo; exige sesión para reportar y ver información privada. | Política institucional sobre datos visibles. |
| Reserva | Docente solicita; encargado aprueba; estudiante consulta agenda y reporta fallas. | Si se habilitarán reservas estudiantiles. |
| Horario | Zona America/Lima; calendario operativo configurable. | Horarios, feriados, periodo académico y anticipación máxima. |
| Cierre técnico | Técnico resuelve; encargado verifica y cierra. | Personas que asumirán ambas funciones. |
| Recordatorio | Aviso interno al asignar, resolver, decidir reservas y vencer mantenimiento. | Necesidad de correo externo. |
| Cuenta olvidada | Recuperación asistida por administrador con código de un uso y caducidad de 30 minutos. | Canal para verificar identidad fuera del sistema. |
| Evidencias | JPG, PNG y PDF; máximo propuesto de 5 archivos de 5 MB por registro. | Retención, almacenamiento y autorización de fotografías. |
| Estados y prioridad | Catálogos controlados y reglas de este plan. | Tiempos objetivo por prioridad; no se inventan SLA institucionales. |

Se puede preparar la lógica con estos valores. La elección del laboratorio real, responsables, horarios, tratamiento de datos y destino de despliegue debe cerrarse antes de operar con usuarios reales. El diseño visual que enviará el usuario resolverá colores, tipografías, distribución y estilo, no estas políticas.

## 3. Roles y permisos

Roles propuestos: administrador (ADM), encargado de laboratorio (ENC), técnico (TEC), docente (DOC) y estudiante (EST). Una persona puede acumular roles; todo permiso operativo exige pertenencia al laboratorio. El administrador puede asumir funciones operativas mediante asignación explícita del rol de encargado, dejando auditoría.

| Acción | ADM | ENC | TEC | DOC | EST |
|---|---|---|---|---|---|
| Crear, desactivar usuarios y asignar roles | Sí | No | No | No | No |
| Configurar laboratorios y catálogos generales | Sí | No | No | No | No |
| Configurar horario operativo y excepciones | Sí | Su laboratorio | No | No | No |
| Consultar inventario detallado | Sí | Su laboratorio | Su laboratorio | Ficha básica | Ficha básica |
| Registrar/editar equipo y mover ubicación | No por defecto | Su laboratorio | No | No | No |
| Registrar baja técnica administrativa | No por defecto | Su laboratorio, con motivo | No | No | No |
| Crear incidencia | Si tiene acceso al laboratorio | Sí | Sí | Sí | Sí |
| Consultar incidencias | Auditoría global | Todas del laboratorio | Asignadas y propias | Propias | Propias |
| Clasificar, asignar, cancelar o unir duplicados | No por defecto | Sí | No | No | No |
| Diagnosticar y resolver | Solo si tiene rol técnico | Solo si tiene rol técnico | Casos asignados | No | No |
| Cerrar/reabrir caso | No por defecto | Sí | No | Solicita revisión | Solicita revisión |
| Programar mantenimiento | No por defecto | Sí | No | No | No |
| Ejecutar mantenimiento | Solo con rol técnico | Solo con rol técnico | Asignado | No | No |
| Consultar agenda sin datos privados | Sí | Sí | Sí | Sí | Sí |
| Solicitar reserva | Con rol docente/encargado | Sí | No por defecto | Sí | No por defecto |
| Aprobar/rechazar reservas y crear bloqueos | No por defecto | Sí | No | No | No |
| Cancelar reserva futura | No por defecto | Sí | No | Propia | No |
| Ver costos y reportes de gestión | Sí | Su laboratorio | Costos de su trabajo | No | No |
| Consultar auditoría | Global | Eventos operativos de su laboratorio | No | No | No |

El técnico no ve automáticamente todos los reportes de compañeros; ve lo necesario para las tareas asignadas. Un encargado no otorga roles ni altera la auditoría. Las exportaciones y descargas aplican los mismos permisos que las pantallas. Los cambios de rol o desactivación revocan sesiones; no se permite desactivar al último administrador activo.

## 4. Requisitos funcionales y trazabilidad

Cada requisito obligatorio deberá tener estado “pendiente / en desarrollo / verificado”, evidencia y responsable. El estado inicial era pendiente; el avance de B1 y las pruebas ejecutadas se registran en docs/VALIDACION_B1.md, sin declarar completo el alcance final.

| ID | Requisito y resultado observable | Origen | Pruebas |
|---|---|---|---|
| RF01 | Inicio/cierre de sesión, expiración, desactivación y recuperación asistida. | Derivado de seguridad | T01–T03 |
| RF02 | Administración de usuarios, roles y ámbitos de laboratorio. | Objetivo de permisos | T02–T03 |
| RF03 | Laboratorio, puestos, categorías, calendario y periodo académico configurables. | Derivado del piloto | T04, T14 |
| RF04 | Alta, búsqueda, filtros, edición, traslado e historial de equipos. | Objetivo de inventario | T04–T05 |
| RF05 | QR estable, impresión de etiquetas y ficha con acceso diferenciado. | Objetivo QR | T06 |
| RF06 | Reportar incidencia con equipo, descripción y evidencia opcional. | Objetivo de incidencias | T07, T19 |
| RF07 | Clasificar, priorizar, asignar y conservar seguimiento. | Objetivo de incidencias | T08–T09 |
| RF08 | Resolver, verificar, cerrar, reabrir o cancelar con motivos. | Objetivo de incidencias | T09–T10 |
| RF09 | Programar mantenimiento preventivo por equipo y generar órdenes. | Objetivo de mantenimiento | T11 |
| RF10 | Ejecutar órdenes preventivas/correctivas con checklist, tiempos y costos. | Mantenimiento y justificación económica | T10–T12 |
| RF11 | Agenda, solicitud, aprobación, rechazo y cancelación de reservas. | Objetivo de reservas | T13–T15 |
| RF12 | Bloquear agenda por mantenimiento/cierre del laboratorio. | Derivado de coherencia operativa | T14–T15 |
| RF13 | Panel y reportes filtrables, exportables, con métricas reproducibles. | Objetivo de indicadores | T16–T17 |
| RF14 | Auditoría inalterable desde la aplicación. | Objetivo de auditoría | T18 |
| RF15 | Avisos internos y preferencias de lectura, sin depender de correo. | Propuesto | T20 |
| RF16 | Adjuntos privados, validación y descarga autorizada. | Propuesto | T19 |
| RF17 | Registrar línea base externa y comparar piloto sin mezclar datos demo. | Justificación metodológica | T17 |
| RF18 | Instalación reproducible, respaldo y restauración comprobada. | Derivado de operación | T21–T22 |

## 5. Módulos y navegación funcional

La siguiente estructura define pantallas y acciones. El estilo adoptado proviene del HTML del usuario: oscuro y cian. Las pantallas ya implementadas en B1 y sus rutas se documentan en docs/DECISIONES_Y_PANTALLAS_B1.md; el resto sigue pendiente.

| Módulo | Pantallas y contenido | Acciones principales |
|---|---|---|
| Acceso | Inicio de sesión, cambio de contraseña, código de recuperación | Entrar, salir, cambiar credencial |
| Inicio | Resumen según rol, tareas pendientes y avisos | Ir al registro que origina cada cifra |
| Laboratorios | Ficha, puestos, calendario operativo, capacidades | Configurar y activar/desactivar |
| Inventario | Listado, formulario, ficha, historial, etiquetas | Buscar, registrar, editar, trasladar, retirar, imprimir QR |
| Incidencias | Mis reportes, bandeja del encargado, tareas técnicas, detalle | Reportar, asignar, comentar, resolver, cerrar, reabrir |
| Mantenimiento | Planes, calendario, órdenes, ejecución y costos | Programar, iniciar, registrar checklist, finalizar, verificar |
| Reservas | Agenda y solicitudes, detalle y bloqueos | Solicitar, aprobar, rechazar, cancelar, bloquear |
| Reportes | Indicadores, fallas repetidas, costos, exportaciones, línea base | Filtrar periodo/laboratorio/categoría y descargar |
| Administración | Usuarios, roles, parámetros y catálogos | Gestionar acceso y configuración |
| Auditoría | Eventos y detalle de cambios | Filtrar por fecha, usuario, entidad y acción |
| Cuenta y avisos | Perfil, credenciales y notificaciones | Cambiar contraseña y marcar leído |

Cada formulario necesita estados de carga, guardado, error de campo, conflicto de edición y sesión vencida. Cada listado necesita paginación, filtro vacío, ausencia de resultados y fallos de conexión. Las cifras del inicio deben enlazar al listado filtrado correspondiente. Ningún botón de la entrega final puede depender de datos simulados o limitarse a mostrar una alerta sin guardar.

## 6. Reglas de negocio y flujos

### 6.1 Inventario y QR

El alta debe registrar el evento inicial de condición y el comienzo de su ubicación; así el historial no queda vacío desde el primer día. Cada activo recibe un UUID interno y código de inventario único; el código patrimonial y número de serie se registran si existen. No inventar códigos patrimoniales para completar campos. Datos mínimos: nombre, categoría, laboratorio, ubicación o puesto, condición inicial y fecha de incorporación. Datos opcionales: marca, modelo, serie, especificaciones, fecha/valor de adquisición, garantía y foto.

El ciclo administrativo es ACTIVO o RETIRADO. La condición técnica es OPERATIVO, DEGRADADO o FUERA_DE_SERVICIO. DEGRADADO significa que aún presta la función académica definida, con limitación documentada; si no puede prestarla, debe ser FUERA_DE_SERVICIO. EN_MANTENIMIENTO se representa mediante un intervalo de intervención/indisponibilidad, no reemplazando la condición técnica.

Solo el encargado modifica ciclo administrativo y ubicación. El técnico puede proponer/registrar condición técnica en una intervención asignada; el encargado puede registrarla directamente con motivo. Conservar autor, fecha y valores anteriores. No eliminar físicamente activos con historial. Antes del retiro, detener el plan preventivo y cerrar o cancelar justificadamente las tareas pendientes; conservarlas en las métricas que correspondan. Un traslado conserva la ubicación anterior y su vigencia; los informes históricos no deben utilizar únicamente la ubicación actual.

El QR contiene una URL con token aleatorio no secuencial, sin nombres de usuarios, credenciales o datos de red. La página pública muestra solo código interno de uso, categoría/nombre y condición general autorizada. No muestra costos, serie, comentarios o personas. Tras iniciar sesión vuelve a la ficha/reportar incidencia, validando el destino interno. Reimprimir conserva token; revocarlo invalida el anterior. Un equipo retirado conserva su historial y no admite nuevos reportes o intervenciones ordinarias; las reservas corresponden al laboratorio, no al activo; corregir un retiro requiere evento de reversión autorizado.

### 6.2 Incidencias

Estados: ABIERTA → ASIGNADA → EN_ATENCION → RESUELTA → CERRADA. Desde EN_ATENCION se permite EN_ESPERA y retorno a EN_ATENCION. RESUELTA o CERRADA pueden volver a ASIGNADA por reapertura del encargado. ABIERTA, ASIGNADA, EN_ATENCION o EN_ESPERA pueden pasar a CANCELADA con motivo; si hay una orden en ejecución, primero se debe detener/documentar esa orden. CANCELADA es terminal; un reporte posterior será un caso nuevo vinculado.

| Transición | Actor | Requisito |
|---|---|---|
| Crear ABIERTA | Usuario autenticado habilitado | Equipo activo y descripción; equipo determina laboratorio. |
| ABIERTA → ASIGNADA | Encargado | Categoría, prioridad y técnico activo del laboratorio. |
| ASIGNADA → EN_ATENCION | Técnico asignado | Registrar inicio efectivo. |
| EN_ATENCION → EN_ESPERA | Técnico asignado | Motivo, por ejemplo repuesto o acceso; no oculta tiempo total. |
| EN_ESPERA → EN_ATENCION | Técnico asignado | Evento de reanudación. |
| EN_ATENCION → RESUELTA | Técnico asignado | Diagnóstico, solución/resultado y validación técnica; todas las órdenes vinculadas verificadas o canceladas justificadamente. |
| RESUELTA → CERRADA | Encargado | Verificación y observación de cierre. |
| RESUELTA/CERRADA → ASIGNADA | Encargado | Motivo, técnico y nuevo ciclo de atención. |
| Cambiar técnico | Encargado | Motivo, nuevo técnico y conservación de asignaciones anteriores. |

Una reasignación durante la atención conserva el estado; el nuevo técnico registra su participación. No se borra el primer tiempo de respuesta. La prioridad la decide el encargado: crítica (interrupción amplia), alta (equipo esencial sin alternativa), media (afectación parcial) o baja (consulta/limitación menor). Son criterios propuestos, no SLA.

Al crear, mostrar posibles casos abiertos del mismo equipo. El usuario puede confirmar que es otra falla. El encargado puede cancelar como duplicado y enlazar al caso principal; no borrar el original ni contar dos veces la misma falla en indicadores depurados.

Comentarios de atención visibles al reportante y notas internas son tipos separados. El estudiante solo ve sus reportes y comentarios públicos. Las anotaciones técnicas y costos no se vuelven públicos por compartir equipo.

Una incidencia puede resolverse sin reparación física (por ejemplo configuración); se exige diagnóstico y solución pero no una orden ficticia. Cuando haya trabajo de mantenimiento correctivo, se vincula una orden. Cerrar un caso no cambia por sí mismo el estado de un equipo: puede tener otra falla o seguir fuera de servicio. Una nueva falla después de una reparación válida es un nuevo caso; una solución que falló en el mismo caso es reapertura.

### 6.3 Mantenimiento y costos

Un plan preventivo define equipo, checklist, intervalo en días, fecha inicial, responsable y vigencia. Base propuesta: periodicidad desde el calendario planificado, no desde la fecha tardía de ejecución. La generación de órdenes usa clave única plan+fecha_programada para que ejecutar el proceso dos veces no duplique órdenes.

Cada orden corresponde a un equipo y es PREVENTIVA o CORRECTIVA. Varias órdenes pueden compartir una sesión de trabajo del laboratorio. La correctiva enlaza a una incidencia, salvo orden iniciada por el encargado con motivo explícito.

Estados: PROGRAMADA → EN_EJECUCION → FINALIZADA → VERIFICADA. El encargado puede devolver FINALIZADA a EN_EJECUCION con observaciones. Puede cancelar PROGRAMADA con motivo; para cancelar EN_EJECUCION debe registrar el trabajo parcial y condición final. FINALIZADA no se cancela para ocultar resultados: se devuelve o verifica. Una orden VERIFICADA es terminal; si aparece una nueva necesidad se crea otra orden vinculada, sin reescribir la ejecución anterior. “Vencida” es una condición calculada de una orden no finalizada cuya fecha límite pasó, no un estado que sustituya el flujo.

Iniciar registra hora real; finalizar exige checklist con completado/no aplica y justificación, actividades, resultado y condición técnica. Los costos se registran como filas: concepto, tipo (repuesto, mano de obra u otro), cantidad, precio unitario, moneda PEN y soporte opcional. El total se calcula con decimales exactos. Distinguir costo conocido de cero y costo aún no registrado; no interpretar NULL como gratuito. Los cambios posteriores a la verificación requieren corrección auditada por encargado, sin borrar el valor anterior.

No se asume que mantener un equipo obliga a cerrar todo el laboratorio. El encargado marca si el trabajo bloquea la sala; en ese caso se genera una ocupación de agenda vinculada y se comprueban conflictos. El trabajo de un equipo puede generar indisponibilidad de ese activo aunque la sala siga abierta.

### 6.4 Reservas y agenda

La reserva corresponde al laboratorio completo, con solicitante, actividad/curso, inicio, fin, asistentes y observaciones. No se reservan equipos individuales en el piloto. Inicio debe ser menor que fin, dentro del horario operativo, en fecha futura y con asistentes positivos que no superen aforo declarado. El aforo físico y el número de computadoras operativas son datos diferentes; mostrar ambos, sin inventar una regla de una computadora por estudiante.

Estados: SOLICITADA → APROBADA o RECHAZADA; SOLICITADA/APROBADA → CANCELADA. Una reserva aprobada cuya hora terminó se muestra como “periodo finalizado”; no significa que se haya usado. Un campo separado de uso REALIZADO, NO_REALIZADO o NO_REGISTRADO lo documenta el encargado si se desea medir utilización real.

Solo APROBADA ocupa la agenda. Las solicitudes pendientes pueden coincidir entre sí, y la interfaz lo advierte. Al aprobar se comprueban nuevamente horario, laboratorio activo, aforo y conflictos. No permitir autoaprobación de una solicitud propia, excepto cuando una política institucional explícita autorice al encargado; valor inicial: requiere otro encargado. Para el piloto con un único encargado, registrar reservas operativas directas con motivo y auditoría como acción distinta, sin fingir una aprobación independiente.

Intervalos semiabiertos [inicio, fin): 08:00–10:00 y 10:00–12:00 son compatibles. Existe cruce si inicio_nuevo < fin_existente y fin_nuevo > inicio_existente. Reservas aprobadas y bloqueos activos se comprueban en una tabla única de ocupaciones. Aprobar y crear la ocupación es una sola transacción. Se requiere restricción de exclusión en la base de datos por laboratorio/rango activo para impedir cruces simultáneos; una validación solo en pantalla es insuficiente.

Una reserva aprobada no se edita silenciosamente: solicitar reprogramación conserva versión anterior y reemplaza la ocupación de forma atómica, sin perder el espacio anterior si falla la operación. En el piloto, el docente cancela y presenta otra solicitud; el encargado puede reprogramar con motivo y nueva validación. No se alteran horas pasadas para borrar conflictos históricos. Rechazar o cancelar exige motivo; la reserva cancelada libera la ocupación en la misma transacción y conserva su historial. Las reservas ya terminadas no se cancelan retroactivamente: el encargado registra uso no realizado o una corrección documentada.

Un bloqueo de emergencia que coincide con reservas exige una operación del encargado que cancele las afectadas con motivo, cree el bloqueo y genere avisos en la misma transacción. No se cancelan reservas automáticamente por una falla aislada de un equipo.

### 6.5 Disponibilidad y consistencia

Registrar intervalos de condición técnica y de indisponibilidad, con motivo, origen y fecha efectiva. No intentar reconstruir meses de disponibilidad a partir del estado actual. Un equipo puede tener varias incidencias, pero intervalos superpuestos de indisponibilidad se unen antes de sumar horas. Cambiar la condición técnica a FUERA_DE_SERVICIO abre su intervalo de indisponibilidad; restituirla cierra únicamente ese motivo cuando existe evidencia técnica. Un mantenimiento que impide el uso abre y cierra su propio intervalo. No puede declararse disponible mientras persista otra causa activa. Registrar una incidencia por sí solo no confirma indisponibilidad: requiere clasificación técnica.

Cada operación crítica valida el rol, el ámbito, el estado vigente y la versión del registro dentro de la transacción. Si otra persona editó antes, devolver conflicto y pedir recargar. La actualización, el historial y los avisos pendientes se guardan juntos; si falla, se revierte todo. Las operaciones repetidas por doble clic o reintento usan identificador idempotente para no duplicar reportes, órdenes, aprobaciones ni costos.

## 7. Modelo de datos lógico

Es un esquema propuesto para construir migraciones; todavía no es un SQL ejecutado. Todas las entidades principales llevan id UUID, created_at, updated_at y version. Las fechas de eventos se guardan con zona/UTC y se presentan en America/Lima. El servidor genera las marcas de auditoría; las fechas efectivas corregidas requieren motivo.

| Tabla/entidad | Campos principales adicionales | Relaciones y restricciones |
|---|---|---|
| usuario | nombre, identificador_academico opcional, email, password_hash, activo | Email normalizado único; sin contraseñas en texto. |
| rol / usuario_rol | código; usuario_id, rol_id, laboratorio_id opcional | ADM global; roles operativos con laboratorio. Unicidad de asignación. |
| sesion / recuperacion_acceso | usuario_id, token_hash, expiracion, revocado/usado | Un solo uso para recuperación; no guardar token claro. |
| laboratorio | código, nombre, ubicación, aforo, activo | Código único; no eliminar si tiene registros. |
| periodo_academico / horario_operativo / excepcion_horario | fechas, días/horas, laboratorio_id, motivo | Guardar revisiones del calendario para informes históricos. |
| puesto | laboratorio_id, código, descripción, activo | Código único dentro del laboratorio. |
| categoria_equipo | nombre, activo | Referenciada por equipo. |
| equipo | codigo_inventario, codigo_patrimonial opcional, serie opcional, nombre, categoría, marca/modelo, especificaciones, ciclo, condición, alta/retiro, token_qr_hash | Inventario único global; código patrimonial único si informado. Serie indexada con alerta de duplicidad. |
| ubicacion_equipo | equipo_id, laboratorio_id, puesto_id opcional, desde, hasta, autor_id | Un solo intervalo vigente por equipo, sin superposición. |
| estado_equipo_evento | equipo_id, anterior, nuevo, fecha_efectiva, registrado_en, motivo, autor_id | Historial append-only; correcciones por nuevo evento. |
| indisponibilidad | equipo_id, inicio, fin opcional, motivo, incidencia_id/orden_id opcional | Fin posterior a inicio; admitir causas concurrentes y unirlas al calcular. |
| incidencia | número, equipo_id, laboratorio_id_al_reportar, reportante_id, título, descripción, categoría, prioridad, estado, tecnico_actual_id, caso_principal_id opcional | Número único; equipo/laboratorio coherentes al crear. |
| evento_incidencia | incidencia_id, tipo, estado_anterior/nuevo, autor_id, fecha, motivo, ciclo | Guarda asignaciones, pausas, resolución, cierre y reapertura. |
| comentario_incidencia | incidencia_id, autor_id, texto, visibilidad | Visibilidad PUBLICO_DEL_CASO o INTERNO. |
| plan_mantenimiento | equipo_id, intervalo_dias, inicio, vigente_hasta, checklist_version, activo | Intervalo positivo; cambios no alteran órdenes ya generadas. |
| orden_mantenimiento | equipo_id, plan_id opcional, incidencia_id opcional, laboratorio_id_al_programar, tipo, estado, tecnico_id, fecha_programada, limite, inicio_real, fin_real, verificacion | Única por plan+fecha; conserva checklist y programación originales. |
| item_checklist_orden | orden_id, instrucción, resultado, observación | Copia inmutable de plantilla al generar; resultado pendiente/completo/no aplica. |
| costo_intervencion | orden_id, concepto, tipo, cantidad, precio_unitario, moneda, confirmado | Cantidad > 0, precio >= 0, decimal; historial de correcciones. |
| reserva | laboratorio_id, solicitante_id, inicio, fin, asistentes, actividad, estado, decisor_id, motivo, uso_real | Intervalo válido; historial de decisiones y reprogramaciones. |
| bloqueo_laboratorio | laboratorio_id, motivo, creador_id, orden_id opcional, activo | Intervalo y vínculo a ocupación. |
| ocupacion_agenda | laboratorio_id, inicio, fin, activa, reserva_id o bloqueo_id | Exactamente un origen; un origen tiene una ocupación vigente; exclusión por laboratorio+rango si activa. |
| evento_reserva | reserva_id, tipo, autor, fecha, valores_anteriores/nuevos | Incluye conflictos rechazados con fecha solicitada y laboratorio. |
| adjunto | clave_storage, nombre_original, mime, tamaño, hash, autor_id, incidencia_id/orden_id/equipo_id | Exactamente un padre; nunca una ruta pública sin autorización. |
| notificacion / salida_evento | destinatario, tipo, referencia, leido_en; evento, intentos, procesado | Clave evento+destinatario única; reintentos sin duplicación. |
| auditoria | actor_id, acción, entidad, entidad_id, laboratorio_id, fecha, cambios_filtrados, request_id | Solo inserción para cuenta de aplicación; no guardar secretos. |
| linea_base | laboratorio_id, indicador, periodo, numerador, denominador, unidad, fuente, método, registrado_por | Separada de eventos operativos; conservar procedencia y limitaciones. |

Las relaciones principales son laboratorio → ubicaciones → equipos; equipo → incidencias y órdenes; usuario → reportes/asignaciones/reservas; reserva/bloqueo → ocupación. Los eventos permiten reconstruir el pasado aunque cambien los responsables o ubicaciones. Para un traslado con casos abiertos, exigir resolución o traspaso explícito al nuevo encargado; nunca cambiar silenciosamente la visibilidad del caso histórico.

Índices iniciales: equipos por código/categoría; ubicaciones por laboratorio y vigencia; incidencias por laboratorio+estado+fecha y técnico+estado; órdenes por técnico+estado+fecha; reservas por laboratorio+inicio; auditoría por entidad+fecha; notificaciones por destinatario+leído. Confirmar otros índices con consultas reales.

## 8. Arquitectura técnica propuesta

**Monolito modular:** una aplicación de servidor dividida por dominio, una interfaz web y una base relacional. Para el piloto no se justifica distribuir los módulos en microservicios. La interfaz consume una API; la base de datos no queda expuesta al navegador.

Base propuesta: Angular con TypeScript para interfaz; Java con Spring Boot/Spring Security para servidor; PostgreSQL para persistencia y protección de solapamientos. La propuesta aprovecha la experiencia previa del usuario con Java/Spring. No presupone reutilizar código ni credenciales de TEMPLE. Versiones de B1: Angular 22.3.2, CLI/build 22.3.0, TypeScript 6.0.3, Java 21 y Spring Boot 3.5.16. PostgreSQL 17 para ejecución; pruebas con PostgreSQL 17.12. El paquete incluye dependencias fijadas y lockfile. Los siguientes módulos conservan el carácter de especificación pendiente de implementación.

Las fuentes oficiales de estas herramientas se listan al final. PostgreSQL documenta rangos y restricciones de exclusión; la implementación deberá comprobar disponibilidad de los operadores/extensión requeridos en el alojamiento elegido. Si se impone otra base, se deberá sustituir esa protección por una estrategia transaccional equivalente y volver a probar concurrencia.

Estructura prevista: frontend/src/features/{auth,inventory,incidents,maintenance,bookings,reports,admin}; backend con módulos equivalentes y capas de API, casos de uso, dominio y persistencia; database/migrations; tests; docs; deploy. El estilo visual se incorpora en componentes compartidos y variables de diseño después de recibir la referencia del usuario.

Frontend y API se servirán bajo el mismo origen. Autenticación propuesta por sesión de servidor con cookie Secure, HttpOnly y SameSite, protección CSRF para operaciones de escritura y expiración configurable. No se requiere Keycloak para el piloto; un proveedor institucional sería una integración posterior. Contraseñas con hash adaptativo mediante biblioteca de seguridad, límites de intentos y mensajes de error sin revelar existencia de cuentas.

Archivos en almacenamiento privado separado de tablas; base de datos guarda metadatos y claves. Para instalación local de prueba se propone contenedor de base de datos y almacenamiento persistente, nunca datos solo en memoria del navegador. Un proceso programado genera preventivos, vencimientos y avisos con reintentos idempotentes. La salud del servidor, errores y espacio disponible serán observables sin exponer secretos.

## 9. Contrato de API preliminar

Prefijo /api/v1. Paginación, ordenamiento y filtros validados en servidor. Fechas ISO 8601 con zona, importes decimales y moneda explícita. Códigos: 400 entrada inválida, 401 sin sesión, 403 acción no autorizada, 404 recurso inexistente/no visible según política, 409 conflicto de estado/versión/agenda, 413 archivo grande y 429 límite de solicitudes. Error estructurado: code, message, fieldErrors, requestId. No enviar trazas internas.

| Familia | Operaciones previstas | Regla distintiva |
|---|---|---|
| /auth | POST login/logout/change-password; GET me; POST redeem-reset | Logout revoca sesión; código de recuperación no reutilizable. |
| /users | GET/POST; PATCH /{id}; POST /{id}/roles, deactivate, reset-access | Solo administrador; nunca devolver hashes. |
| /laboratories | GET/POST/PATCH; /{id}/positions, operating-hours, exceptions | Configuración global por ADM; encargado administra horario de su laboratorio. |
| /equipment | GET/POST; GET/PATCH /{id}; POST /{id}/move, retire, condition, qr/rotate | PATCH no cambia estados/ubicación fuera de sus comandos. |
| /q/{token} | GET identificación mínima | Ruta pública limitada; POST de reportes requiere sesión. |
| /incidents | GET/POST; GET /{id}; POST /{id}/assign, start, wait, resume, resolve, close, reopen, cancel, comments | Cada comando valida transición, actor y versión. |
| /maintenance-plans | GET/POST/PATCH; POST /{id}/disable | Generación interna con unicidad plan/fecha. |
| /work-orders | GET/POST; GET /{id}; POST /{id}/start, finish, return, verify, cancel, costs | Datos y checklist requeridos por etapa. |
| /bookings | GET/POST; POST /{id}/approve, reject, cancel, reschedule | Aprobación y ocupación atómicas; 409 si cruza. |
| /calendar /blocks | GET agenda; POST bloqueos; POST /{id}/cancel | Agenda sanitizada; emergencia con cancelaciones explícitas. |
| /attachments | POST upload; GET /{id}/download | Permiso heredado del registro padre. |
| /reports /baseline | GET indicadores/export; GET/POST línea base | Mismos filtros y fórmulas para panel y descarga. |
| /notifications /audit | GET; POST notificación/{id}/read | Auditoría solo consulta; lectura de avisos solo del destinatario. |

Las mutaciones reciben version o If-Match; las creaciones/acciones reintentables aceptan Idempotency-Key con alcance por usuario y operación. Las restricciones críticas se aplican también en persistencia. Este catálogo se convertirá en OpenAPI antes de conectar las pantallas, detallando campos, ejemplos, validaciones y permisos; no es todavía un contrato OpenAPI validado.

## 10. Indicadores y evaluación del piloto

Todos los reportes exigen periodo y laboratorio; muestran fecha de corte, fuente y cantidad de registros. Sin denominador se muestra “Sin datos”, no 0 %. Filtrar por ubicación histórica durante el periodo. Reservar los datos ficticios a una instalación DEMO separada.

| Indicador | Definición operativa propuesta | Datos y cautelas |
|---|---|---|
| Primera atención | Promedio de primera entrada a EN_ATENCION menos creación, en horas corridas, para casos creados en el periodo que ya recibieron atención. | Mostrar cantidad atendida y pendiente; asignación no equivale a atención. |
| Tiempo hasta resolución | Promedio desde creación hasta última resolución válida, para casos creados en el periodo que a fecha de corte estén resueltos/cerrados. | Incluye esperas y reaperturas; mostrar abiertos aparte, mediana y muestra. |
| Tiempo hasta cierre | Creación hasta último cierre válido, separado del tiempo técnico. | No mezclar retraso administrativo con reparación. |
| Seguimiento completo | Casos cerrados en el periodo con asignación, inicio, diagnóstico, solución y verificación / todos los casos cerrados en el periodo × 100. | Excluir cancelados; reabiertos pendientes no cuentan como cerrados. |
| Cumplimiento preventivo | Órdenes preventivas verificadas cuya finalización real fue hasta la fecha límite / órdenes preventivas con vencimiento en el periodo × 100. | Mantener vencimiento original; canceladas siguen en denominador y se desglosan, salvo duplicados administrativos justificados. Mostrar además cumplimiento tardío. |
| Disponibilidad técnica | (Horas-equipo exigibles − horas-equipo indisponibles dentro de ellas) / horas-equipo exigibles × 100. | Intersecar calendario operativo con vida activa y ubicación del equipo; unir intervalos concurrentes. Preventivo que impide uso cuenta como indisponibilidad. |
| Integridad del dato de disponibilidad | Horas-equipo con estado conocido / horas-equipo exigibles × 100. | Si faltan intervalos, indicar “estimación parcial”; no suponer que estuvo operativo. |
| Fallas por equipo | Casos de falla distintos creados por equipo en el periodo. | Excluir duplicados, cancelaciones improcedentes y consultas; definir ventana para señalar recurrencia, propuesta inicial 30 días. |
| Costo técnico | Suma de cantidad × precio de costos confirmados de órdenes finalizadas en el periodo. | Desglosar costos faltantes y correcciones; no equivale a gasto contable aprobado. |
| Conflictos de reserva | Solicitudes/intentos de aprobación rechazados por cruce / total de intentos válidos de la misma clase × 100. | Registrar evento al detectar conflicto; separar solicitudes y aprobaciones para no mezclar denominadores. |
| Superposición efectiva | Pares de ocupaciones aprobadas/activas del mismo laboratorio con intersección positiva. | Meta funcional: cero. No confundir con solicitudes pendientes que sí pueden coincidir. |
| Ocupación planificada | Horas de reservas aprobadas / horas de apertura académica programadas × 100. | Excluir bloqueos del numerador, mostrarlos aparte; no afirmar uso real si no se registra asistencia/uso. |
| Identificación del equipo | Mediana del tiempo observado para localizar la ficha de un activo, antes y después, con tarea equivalente. | Medición de campo; el software por sí solo no conoce cuánto tardaba el procedimiento manual. |

Para la comparación: fijar periodos comparables, fuentes, número de equipos, horarios, volumen de incidencias, participantes y condiciones de observación. Registrar cambios de inventario, exámenes, vacaciones y otras intervenciones. Una comparación descriptiva puede mostrar mejora observada; no demuestra que el software sea la única causa. El plan estadístico, tamaño de muestra y criterio de contraste requieren aprobación académica antes de afirmar aceptación/rechazo de hipótesis. No introducir porcentajes de mejora ficticios.

## 11. Calidad, seguridad y operación

Metas de ingeniería propuestas para el piloto, sujetas a capacidad del entorno: p95 de consultas comunes <= 2 s y de guardados <= 3 s con 20 sesiones concurrentes, 100 equipos y 5 000 incidencias de prueba; medir en entorno documentado, sin contar transferencias de archivos en esos umbrales. Exportación de hasta 5 000 filas <= 30 s. Si el laboratorio necesita otra carga, ajustar y repetir. Estos valores no provienen de la monografía.

Interfaz: usable a 360 px de ancho, teclado, etiquetas en formularios, foco visible y mensajes comprensibles. El color no será la única forma de expresar estados. Probar Chrome y Firefox de escritorio y un navegador móvil real o emulado, identificando exactamente el entorno probado.

Seguridad: permisos por endpoint y registro; no aceptar laboratorio/autor/rol confiando en valores del cliente; escape de contenido; consultas parametrizadas; protección CSRF, límite de intentos y revocación de sesiones. Archivos con tipo real verificado, nombres generados, límite de tamaño y descarga privada; rechazar ejecutables, HTML y SVG activos. Evitar fórmulas ejecutables en CSV exportados. No guardar contraseñas, tokens o contenidos privados innecesarios en logs.

Continuidad propuesta: respaldo diario de base y archivos, con verificación de integridad y copia fuera del servidor; retención inicial de 7 diarios y 4 semanales, revisable. Meta RPO de 24 horas y RTO de 4 horas solo se considerará conseguida tras un ensayo medido. Restaurar en entorno aislado y verificar vínculos de adjuntos, usuarios, reservas e históricos. Definir quién responde ante pérdida de datos y quién conserva las credenciales operativas.

Antes de uso real: acordar aviso de privacidad, acceso a fotografías, periodo de conservación y responsables institucionales. Este plan técnico no es una evaluación legal. No subir datos reales o publicar el sistema sin la autorización y configuración del entorno correspondiente.

## 12. Pruebas de aceptación

La automatización se centrará en reglas y flujos críticos; las pantallas también requieren revisión visual y de usabilidad. Estado de esta matriz global: **diseñada; ejecución completa pendiente**. Las 20 pruebas automatizadas específicas de B1 se reportan aparte; no equivalen a aprobar esta matriz completa.

| ID | Escenario | Resultado exigido |
|---|---|---|
| T01 | Login correcto/incorrecto, cierre y sesión caducada | Solo credenciales válidas permiten entrada; sesión cerrada no reutilizable. |
| T02 | Estudiante intenta ver caso ajeno o cambiar roles mediante API | Operación denegada y sin fuga de datos. |
| T03 | Desactivar usuario/cambiar rol; recuperar contraseña dos veces con mismo código | Sesiones revocadas; código válido una sola vez; último ADM protegido. |
| T04 | Repetir código de equipo y mezclar puesto de otro laboratorio | Rechazo sin registros parciales. |
| T05 | Trasladar/retirar activo con historial | Se conserva historia; controles sobre casos abiertos; reportes pasados correctos. |
| T06 | QR sin sesión, con sesión, revocado y de equipo retirado | Acceso diferenciado y sin exposición técnica/privada; regreso correcto tras login. |
| T07 | Crear reporte y repetir la misma petición por reintento | Un solo caso; evidencia vinculada y guardada. |
| T08 | Asignar técnico inactivo o de otro ámbito | Rechazo; asignación válida deja evento y aviso. |
| T09 | Saltar de ABIERTA a CERRADA; resolver sin diagnóstico | Rechazo; flujo válido completo guarda actores y tiempos. |
| T10 | Cerrar caso cuando otro mantiene equipo inoperativo; reabrir caso | Equipo sigue indisponible; nuevo ciclo conserva historia y recalcula métricas. |
| T11 | Ejecutar dos veces generador preventivo; cambiar plan | No duplica órdenes; conserva plantilla y vencimiento originales. |
| T12 | Finalizar orden con checklist incompleto, costo negativo o no confirmado | Bloquea datos inválidos; distingue cero de costo desconocido. |
| T13 | Dos aprobaciones simultáneas y solapadas | Una prospera; la otra devuelve conflicto; nunca quedan ambas ocupaciones. |
| T14 | Reservas contiguas, fuera de horario, aforo excesivo y cruce con bloqueo | Contiguas aceptadas; resto rechazado con causa. |
| T15 | Reprogramación que falla y bloqueo urgente sobre reservas | El fallo conserva reserva anterior; emergencia cancela con motivos y notifica. |
| T16 | Datos calculables a mano, intervalos superpuestos y división por cero | Indicadores coinciden con el cálculo esperado; no hay doble conteo ni 0 % ficticio. |
| T17 | Comparar línea base/piloto con datos incompletos y exportar | Mismos filtros que panel; procedencia y limitaciones visibles; no mezcla DEMO. |
| T18 | Cambiar estado, costo, rol o ubicación; intentar modificar auditoría | Eventos completos; escritura de auditoría no disponible al usuario. |
| T19 | Subir archivo inválido, exceder tamaño y descargar adjunto ajeno | Rechazo y control de autorización; archivo permitido se descarga correctamente. |
| T20 | Reintentar eventos/avisos y leer aviso ajeno | Sin duplicación ni acceso cruzado. |
| T21 | Reiniciar servidor y reinstalar desde instrucciones | Datos persistentes y migraciones reproducibles. |
| T22 | Restaurar base y archivos desde copia | Registros, acceso y adjuntos recuperados; RPO/RTO medidos. |
| T23 | Dos usuarios editan el mismo registro | El segundo recibe conflicto; no sobrescribe cambios silenciosamente. |
| T24 | Navegación móvil, teclado, errores y formularios | Acciones accesibles y mensajes visibles en entornos documentados. |
| T25 | Carga objetivo y exportación | Se registran p95 y errores; se cumplen metas o se documenta corrección. |

Datos de prueba: un laboratorio demostrativo principal y otro solo para probar separación de permisos; cinco roles; activos operativos/degradados/fuera de servicio/retirados; incidencias en cada estado; mantenimientos tardíos/cancelados; reservas aprobadas/pendientes y bloqueos. No usar nombres ni números de serie reales sin autorización.

## 13. Plan de implementación por bloques

| Bloque | Trabajo | Dependencia | Evidencia para cerrar |
|---|---|---|---|
| B0 — Base del producto | Acordar alcance y políticas, registrar decisiones y recibir diseño. | Este análisis | Requisitos versionados, mapa de pantallas y dudas operativas registradas. |
| B1 — Fundamentos | Repositorio, configuración, migraciones, sesiones, roles y usuarios. | B0 | Entorno reproducible, API inicial y T01–T03 aprobadas. |
| B2 — Laboratorio e inventario | Catálogos, ubicaciones, activos, historial y QR. | B1 | Flujo completo con persistencia y T04–T06. |
| B3 — Incidencias | Reportes, archivos, asignaciones, estados y avisos. | B2 | Caso desde reporte hasta cierre/reapertura; T07–T10, T19–T20. |
| B4 — Mantenimiento | Planes, órdenes, checklist, tiempos, costos e indisponibilidad. | B3 | Generación idempotente y ejecución verificable; T11–T12. |
| B5 — Reservas | Horarios, agenda, aprobaciones, bloqueos y concurrencia. | B2 y coordinación con B4 | T13–T15 con base real y solicitudes simultáneas. |
| B6 — Indicadores | Panel, exportaciones, línea base y comparación. | B3–B5 | T16–T17 con cifras calculadas independientemente. |
| B7 — Integración | Seguridad transversal, accesibilidad, compatibilidad y carga. | B1–B6 | T18, T23–T25 y regresión de flujos críticos. |
| B8 — Entrega piloto | Instalación, respaldos, restauración, manuales y capacitación. | B7 | T21–T22, acta de aceptación y responsables operativos. |

La auditoría se incorpora desde B1 y acompaña cada módulo; no se añade al final. El diseño visual se aplica progresivamente desde B1 con componentes compartidos. No conviene construir primero todas las pantallas desconectadas y posponer las reglas del servidor.

No se asignan semanas, costos o responsables personales sin conocer disponibilidad del equipo y fecha de entrega. Por bloque registrar: responsable de implementación, revisor, esfuerzo estimado, avance, evidencia y defectos pendientes. Cada cambio de alcance debe identificar requisito, motivo, impacto en datos/pantallas/pruebas y bloque afectado.

### 13.1 Riesgos de proyecto

| Riesgo | Señal temprana | Respuesta |
|---|---|---|
| Aumentar de un laboratorio a toda la universidad | Se solicitan permisos/jerarquías no previstas | Mantener piloto y tramitar ampliación con estimación. |
| Datos iniciales incompletos | Equipos sin código/ubicación o estados sin fecha | Levantamiento y conciliación antes de importación. |
| Encargado y técnicos no disponibles | Solicitudes y cierres sin validar | Acordar suplentes y funciones; no cerrar casos automáticamente. |
| Falta de conectividad o alojamiento | QR no abre desde celulares del laboratorio | Probar acceso real al dominio/LAN antes de imprimir etiquetas. |
| Falta de línea base | Se quiere mostrar mejora sin datos previos | Iniciar medición antes del piloto y declarar limitaciones. |
| Diseño exige flujos nuevos | Pantallas de compra, préstamos o reservas por equipo | Evaluar como cambio funcional, no solo cambio de estilo. |
| Fallo de disco o respaldo incompleto | Copias solo en el servidor o archivos ausentes | Ensayo de recuperación y verificación periódica. |

## 14. Entrega mínima y definición de terminado

La entrega final del desarrollo deberá contener código frontend/backend, migraciones, configuración de ejemplo sin secretos, datos DEMO, contrato OpenAPI, manual de instalación, manual por rol, procedimiento de respaldo/restauración, resultados de pruebas y registro de decisiones. La especificación se complementa ahora con el paquete fuente de B1; la entrega integral del resto del producto sigue pendiente.

Lista de aceptación del software:

- RF01–RF18 implementados o cambios formalmente acordados; evidencia asociada a cada requisito.
- Todos los flujos críticos y pruebas T01–T25 aplicables aprobados en un entorno identificado.
- Sin defectos bloqueantes o críticos abiertos; otras limitaciones expresamente registradas y aceptadas.
- Datos persistentes tras reinicio; autorizaciones comprobadas en API, archivos y exportaciones.
- Formularios y acciones conectados a servicios reales; sin métricas inventadas ni botones de demostración.
- Reservas simultáneas, reaperturas, mantenimiento y cambios de ubicación conservan consistencia.
- Instalación y recuperación probadas por instrucciones reproducibles.
- Responsables reales, laboratorio, horario, alojamiento y políticas de acceso definidos antes del piloto.
- Evidencias y manuales suficientes para que otra persona pueda operar el sistema.

La evaluación académica antes/después ocurre durante y al final del piloto. La aceptación funcional del software y la verificación de beneficios institucionales son entregables distintos.

## 15. Información que se resolverá al continuar

El siguiente insumo esperado es el diseño y estilo del usuario. Se mapeará contra las pantallas de la sección 5, identificando variantes por rol y estados vacíos/de error. A partir de ello se fijarán navegación, componentes, distribución móvil y primera sección a construir.

Antes de iniciar desarrollo, confirmar si existe ya un repositorio o tecnología obligatoria del curso; de no existir, utilizar la arquitectura propuesta como base. Antes del piloto, completar laboratorio real, usuarios/encargados, horario/aforo, inventario, disponibilidad del servidor, reglas definitivas de reserva y fuentes de línea base. Las incertidumbres operativas no impiden preparar el diseño y las pruebas, pero no deben disfrazarse como datos institucionales confirmados.

## 16. Fuentes y límites de verificación

Fuente principal: Monografia_SIGMALAB_UNAMBA_Corregida.docx, archivo proporcionado por el usuario. Localizadores utilizados: Resumen; Introducción; Capítulo I, Descripción del problema y Delimitación; Capítulo II, Objetivos e hipótesis; Capítulo III, justificaciones práctica, tecnológica, económica y metodológica; Figura 1 y Referencias.

Fuentes oficiales consultadas el 4 de diciembre de 2026:

1. ISO, ficha de ISO/IEC 25010:2023: https://www.iso.org/standard/78176.html. Verificada mediante resultado indexado oficial; la apertura directa no estuvo disponible. No se revisó el texto íntegro de pago ni se certificó cumplimiento.
2. UNAMBA, Ingeniería Informática y Sistemas: https://web2.unamba.edu.pe/carreras/ingenieria-informatica-y-sistemas/. El resultado oficial indexado enumera laboratorios de Programación I/II, Redes y Electrónica; apertura directa no disponible. No es un inventario ni un diagnóstico actual.
3. UNAMBA, Resolución 322-2020-CU-UNAMBA: https://www.unamba.edu.pe/la-universidad/normas-emitidas/resoluci%C3%B3n-nro-322-2020-cu-unamba.html. Se leyó el resumen oficial del artículo segundo; no se auditó íntegramente el anexo PDF.
4. Spring Boot: https://spring.io/projects/spring-boot/. Referencia oficial del marco propuesto; versiones por fijar al implementar.
5. Angular, compatibilidad de versiones: https://angular.dev/reference/versions. Referencia oficial de la interfaz adoptada tras la indicación del usuario.
6. PostgreSQL, tipos rango y exclusión: https://www.postgresql.org/docs/current/rangetypes.html. Sustenta la posibilidad técnica de impedir intervalos superpuestos; el diseño concreto sigue pendiente de implementación y prueba.

Las reglas, tablas, endpoints, metas y pruebas de este documento son propuestas de ingeniería derivadas del objetivo del proyecto. No deben atribuirse a la monografía, a las fuentes oficiales ni a una aprobación de la UNAMBA cuando allí no aparecen.
