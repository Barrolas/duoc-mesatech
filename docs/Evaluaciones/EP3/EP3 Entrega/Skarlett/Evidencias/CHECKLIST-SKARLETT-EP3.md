# Evidencias Skarlett — EP3

Detalle en [PRUEBAS-EP3.md](../PRUEBAS-EP3.md) y [INFORME-EP3.md](../INFORME-EP3.md). Carpeta de la corrida: `2026-11-29/`.

| ID | Qué capturar | Estado |
| --- | --- | --- |
| SKA3-01 | POST categoría y copia Rabbit en RDS Solicitudes | Hecho el 2-dic-2026. `2026-12-02/capturas/SKA3-01-categoria-catalogo.png`. En `categorias_locales`: id 7, `EP3-captura-SKA3`, eventId `0fec4571-2fb5-4e65-a893-2d27d3412e5e`. |
| SKA3-02 | Crear solicitud desde la app (HTTP 2xx) | Hecho el 2-dic-2026. Folio 0003, estado CREADA, categoría `EP3-captura-SKA3`, prioridad Alta. Captura `2026-12-02/capturas/SKA3-02-solicitud-creada.png`. En la EC2 B, `PRODUCTOR_ENVIADO_ACK` de `solicitud-3` (partición 0, offset 58) y fila en `seguimiento_solicitud`: nivel 4, PREFERENTE. Detalle en `2026-12-02/PRUEBAS-EP3-RESULTADOS.md`. |
| SKA3-03 | v1 vs v2 con token | Hecho el 2-dic-2026 con rol Administrador. v1: `2026-12-02/capturas/SKA3-03-bandeja-v1-con-token.png`. v2: la misma sesión listó la solicitud nueva en Mis solicitudes. |
| SKA3-04 | 401 del Gateway sin token | Hecho. 401 en v1 y v2 el 1-dic-2026, con el BFF en A:8080. |
| SKA3-05 | Consumidor Rabbit EP2 sigue conectado | Hecho. `capturas/02-b-ss-rabbit-curl-401.png` |
| SKA3-10 | `mesatech.solicitud.creada` preferente y normal | Hecho. `operacion-funcionales.jsonl` y lote `operacion.jsonl` |
| SKA3-11 | `mesatech.solicitud.estado` sigue en seguimiento y sale de atención | Hecho. El 2-dic-2026 el PATCH de la solicitud 3 (CREADA→ASIGNADA) dejó `PRODUCTOR_ENVIADO_ACK` en partición 0, offset 2, y la fila en `historial_estado_solicitud` con `en_atencion` verdadero. Los casos del 29-nov y del 1-dic cubren la salida de atención. |
| SKA3-12 | `mesatech.catalogo.prioridad` | Nico |
| SKA3-20 | DTO inválido y válido, misma key, creada | Hecho. DLQ + offset siguiente |
| SKA3-21 | DTO inválido y válido, misma key, estado | Hecho. DLQ + RESUELTA |
| SKA3-30 | Concurrencia 1 | Hecho. ~4 s, 90 mensajes |
| SKA3-31 | Concurrencia 3 | Hecho. ~3 s, 90 mensajes |
| SKA3-40..42 | Lag por partición, antes y después | Hecho. `lag-conc1-*.txt`, `lag-conc3-*.txt`, `lag-final-conc3.txt` |
| SKA3-50 | Búsqueda por eventId en `operacion.jsonl` | Hecho. `1523699b-6c1a-4790-a88a-5d0ae1a1f302` |
