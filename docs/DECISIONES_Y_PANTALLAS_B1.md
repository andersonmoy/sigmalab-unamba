# Decisiones y pantallas del bloque 1

## Decisión vigente

El 4 de diciembre de 2026 el usuario confirmó ejecución en su PC Windows y manifestó que esperaba Angular. La implementación del frontend se cambió a Angular; se mantienen Java/Spring Boot y PostgreSQL. El borrador de React fue retirado del paquete. No se publica un sitio alojado desde ChatGPT.

La monografía aporta contexto y no limita las funciones necesarias. La referencia visual sigue siendo el HTML proporcionado: fondo oscuro, cian, paneles grafito, tipografía clara y detalles de iluminación. Se simplifican animaciones para no interferir con la lectura y se respeta movimiento reducido.

## Pantallas implementadas

| Ruta Angular | Vista | Usuarios / acción |
|---|---|---|
| /#/acceso | Inicio y recuperación | Sin sesión; ingresar o usar código entregado por administrador. |
| /#/clave | Primer cambio de clave | Cuenta autenticada con contraseña inicial; obliga a cambiarla. |
| /#/inicio | Resumen | Cuenta activa con clave personal; números del backend. |
| /#/usuarios | Cuentas, edición, roles y recuperación | Solo administrador; operaciones autorizadas en servidor. |
| /#/auditoria | Eventos paginados de 50 en 50 | Solo administrador; consulta sin eliminar eventos. |
| /#/cuenta | Identidad, ámbitos y contraseña | Cada usuario ve su propia información. |

Los formularios ofrecen carga, error y confirmación; los diálogos usan la etiqueta nativa dialog para foco y Escape, con cierre bloqueado durante guardado. Los datos se interpolan como texto por Angular y no se montan como HTML del usuario.

## Lo que continúa

B2 incorporará laboratorios y puestos, categorías, ficha de equipo, ubicación, condición técnica, ciclo administrativo, historial y QR. No se implementan las reservas ni las métricas finales en este bloque. Sus tarjetas en Inicio dicen Pendiente.

## Requisitos pendientes de decisión institucional

Laboratorio real, horario, aforo, responsables, reglas finales de reserva, tratamiento de evidencias y línea base. No se inventaron esos datos durante el desarrollo del acceso.

## Referencias de implementación

- Angular: https://angular.dev/reference/versions
- Angular standalone bootstrap: https://angular.dev/api/platform-browser/bootstrapApplication
- Spring Security CSRF: https://docs.spring.io/spring-security/reference/servlet/exploits/csrf.html

Se verificó la compilación con las versiones fijadas en los archivos de dependencias. La matriz visual completa del resto de módulos se desarrollará con sus respectivos bloques.
