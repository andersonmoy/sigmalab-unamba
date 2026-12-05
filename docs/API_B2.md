# API B2
Todas las rutas usan el prefijo /api/v1, sesión y protección CSRF para escrituras.

| Método / ruta | Función |
|---|---|
| GET /laboratories | Laboratorios accesibles; agrega location, capacity y version. |
| POST /laboratories | Crear, solo ADMIN. |
| PUT /laboratories/{id} | Editar, solo ADMIN; version obligatorio. |
| GET /inventory?q=&labId=&status=&page=0 | Listado filtrado y paginado, 25 por página. |
| GET /inventory/summary | Totales por estado en laboratorios permitidos. |
| POST /inventory | Crear equipo, código automático. |
| GET /inventory/{id} | Ficha con control de ámbito. |
| PUT /inventory/{id} | Editar con version y motivo, control de ámbito. |
| GET /inventory/{id}/history?page=0 | Historial paginado y total. |

Payload laboratorio: code, name, location, capacity (0–1000), active, version (0 al crear).
Payload equipo: labId UUID, name, category, brand, model, serial, patrimonial, position, notes, status, version (0 al crear), reason (8–500 caracteres).
Los campos de texto opcionales se envían como cadena vacía, no null. Catálogos en Inventory.java y inventory.ts. Código de equipo solo lectura.
Respuestas: 201 alta; 200 consulta/edición; 400 validación; 401 sin sesión; 403 permisos/CSRF; 404 inexistente; 409 duplicado, versión obsoleta o regla de negocio.
Sin endpoints de borrado. QR generado localmente en el frontend, sin enviar los datos a servicios externos.
