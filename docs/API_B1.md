# Contrato implementado — B1

Base `/api/v1`. Sesiones de servidor, mismo origen. Antes de cada POST/PUT, GET `/auth/csrf` devuelve token y headerName. Enviar el token en ese encabezado y conservar la cookie de sesión. Tras autenticar y al cambiar de sesión se obtiene otro token. Fechas en ISO 8601; la interfaz presenta hora de Perú.

| Método / ruta | Entrada | Resultado / permiso |
|---|---|---|
| GET /auth/csrf | Ninguna | 200 token, headerName. Público. |
| POST /auth/login | Form-urlencoded username, password | 200 e inicio de sesión; 401 credencial inválida, 403 sin CSRF, 429 exceso de intentos. |
| POST /auth/logout | CSRF | 204, sesión invalidada. |
| GET /auth/me | Sesión | Cuenta actual sin hashes, 401 sin sesión o revocada. |
| POST /auth/change-password | JSON currentPassword, newPassword | 204 y cierre de sesiones; 400 si datos inválidos. |
| POST /auth/redeem-reset | JSON code, newPassword | 204; código público de un uso válido 30 min; CSRF requerido. |
| GET /laboratories | Sesión con clave personal | Laboratorios accesibles según roles. |
| GET /admin/users | ADMIN | Lista de cuentas; 403 si otro rol. |
| POST /admin/users | username, name, password, grants | 201 cuenta nueva, 409 nombre duplicado. |
| PUT /admin/users/{uuid} | name, active, version, grants | Cuenta actualizada; 409 edición antigua o pérdida del último ADM. |
| POST /admin/users/{uuid}/reset-access | CSRF y ADMIN | code, expiresAt, username; se muestra una sola vez. |
| GET /admin/audit?page=0 | ADMIN | Hasta 50 eventos ordenados por id descendente; paginación de base cero. |

Cuenta: id, username, name, active, mustChange, version, grants. Grant: role y labId. ADMIN exige labId=null; demás roles exigen UUID de laboratorio activo. El servidor rechaza roles desconocidos, duplicados y ámbitos inexistentes. Una cuenta puede combinar roles.

Username: 3–50 caracteres en minúsculas, números, punto, guion y guion bajo. Nombre no vacío, máximo 120 caracteres. Clave: al menos 12 caracteres y hasta 72 bytes UTF-8 por BCrypt. Nunca devolver la clave o hash de una cuenta.

Código 428: la cuenta debe cambiar su clave inicial. Mientras tanto solo se permiten me, csrf, cambio de clave y logout. El error esperado es JSON con code y message; la validación de campos añade fields. Respuestas inesperadas no deben incluir trazas internas.

Este documento corresponde a las rutas implementadas en B1. El catálogo más amplio del plan maestro es una propuesta para los siguientes módulos; todavía no existe un contrato OpenAPI completo validado.
