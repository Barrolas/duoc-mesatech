# Evidencias Giannina — EP3

Consola de API Gateway enviada por Ari el 1-dic-2026. Cuenta Learner Lab, región us-east-1, API `mesatech-ep3-api` (`v2khybjs2j`).

| ID | Qué capturar | Estado |
| --- | --- | --- |
| NIN-EP3-01 | API Gateway creado / rutas | Listo. Cinco capturas de consola, abajo. La ruta no tiene autorizador: el JWT lo valida el BFF. |
| NIN-EP3-02 | 401 sin JWT vía invoke URL | Listo. `NIN-EP3-02-401-sin-token.jpg`. 1-dic-2026 13:15. `curl` sin `Authorization` a `/v1/solicitudes` respondió 401. El header `www-authenticate` apunta al BFF `184.196.102.98:8080`. |
| NIN-EP3-03 | 200 con JWT en ruta protegida | Listo. `NIN-EP3-03-200-con-token.jpg`. 1-dic-2026 13:28. La misma URL con token de Administrador respondió 200. El token no queda en la captura: va en la variable `$TOKEN`. El 10-dic-2026 el rol cliente respondió 403 en `/v1/solicitudes` y el operador en `/v1/catalogo/categorias`. Esas dos fotos están en `../../Skarlett/Evidencias/2026-12-10/capturas/`. |
| NIN-EP3-04 | Diagrama EP3 (Kafka + EIP) | Listo en `../Diagrama-despliegue-EP3-source.html` y `../Diagrama-despliegue-EP3.png`. |

## NIN-EP3-01 · consola del 1-dic-2026

| Archivo | Qué muestra |
| --- | --- |
| `NIN-EP3-01-apis.jpg` | API `mesatech-ep3-api`, ID `v2khybjs2j`, protocolo HTTP, regional. Creada el 28-nov-2026. |
| `NIN-EP3-01-rutas.jpg` | Ruta `ANY /{proxy+}` (ID `9iud9re`). Sin autorizador asociado. |
| `NIN-EP3-01-integracion.jpg` | Integración `klh8o6d`: `ANY http://184.196.102.98:8080/{proxy}`. |
| `NIN-EP3-01-cors.jpg` | Origen `http://localhost:3000`. Headers `authorization` y `content-type`. Métodos GET, POST, PATCH, PUT, DELETE, OPTIONS. |
| `NIN-EP3-01-etapa.jpg` | Etapa `$default`. Invoke URL `https://v2khybjs2j.execute-api.us-east-1.amazonaws.com`. Última actualización 1-dic-2026 12:12. |

## NIN-EP3-02 y NIN-EP3-03 · invoke URL del 1-dic-2026

URL: `https://v2khybjs2j.execute-api.us-east-1.amazonaws.com/v1/solicitudes`.

| Archivo | Qué muestra |
| --- | --- |
| `NIN-EP3-02-401-sin-token.jpg` | Sin header `Authorization`. Respuesta `HTTP/1.1 401 Unauthorized`. `www-authenticate` cita el BFF en `184.196.102.98:8080`. Hora 13:15. |
| `NIN-EP3-03-200-con-token.jpg` | Con `Authorization: Bearer $TOKEN`. Respuesta `HTTP/1.1 200 OK` y un arreglo JSON. Hora 13:28. |
