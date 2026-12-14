# Pruebas de aceptación EP3 — bitácora

Completar una fila por prueba ejecutada.

Resultados de la ejecución del 29-nov-2026: [Evidencias/2026-11-29/PRUEBAS-EP3-RESULTADOS.md](Evidencias/2026-11-29/PRUEBAS-EP3-RESULTADOS.md).

Resultados del alta desde la app, el 2-dic-2026: [Evidencias/2026-12-02/PRUEBAS-EP3-RESULTADOS.md](Evidencias/2026-12-02/PRUEBAS-EP3-RESULTADOS.md).

Informe: [INFORME-EP3.md](INFORME-EP3.md).

## Continuidad EP2

| # | Entrada | Esperado | Obtenido | Evidencia |
| --- | --- | --- | --- | --- |
| C1 | POST categoría vía app | Copia en RDS Solicitudes (Rabbit) | Hecho el 2-dic-2026. `EP3-captura-SKA3` quedó en Catálogo y apareció al crear la solicitud. | SKA3-01 · `2026-12-02/capturas/SKA3-01-categoria-catalogo.png` |
| C2 | Crear solicitud con categoría | HTTP 2xx | Hecho el 2-dic-2026. Folio 0003, CREADA, categoría `EP3-captura-SKA3`, prioridad Alta, cuenta administrador. El productor confirmó `solicitud-3` y la fila quedó en `seguimiento_solicitud` como PREFERENTE (nivel 4). | SKA3-02 · `2026-12-02/capturas/SKA3-02-solicitud-creada.png` · `2026-12-10/capturas/SKA3-LOG-solicitud-3.png` · `2026-12-02/PRUEBAS-EP3-RESULTADOS.md` |
| C3 | v1 vs v2 | Respuesta según versión | Hecho. El 2-dic-2026, con token de Administrador, la bandeja v1 lista folios. El 10-dic-2026 el JSON en `localhost:3000` trae `version` v2 y la solicitud `EP3-captura-SKA3`. | SKA3-03 · `2026-12-02/capturas/SKA3-03-bandeja-v1-con-token.png` · `2026-12-10/capturas/SKA3-V2-solicitudes.png` |
| C4 | Sin token en Gateway | 401 | Hecho el 1-dic-2026, con el BFF escuchando en A:8080. `GET https://v2khybjs2j.execute-api.us-east-1.amazonaws.com/v1/solicitudes` y `/v2/solicitudes/mias` responden **401**. | SKA3-04 |
| C5 | Cliente en la bandeja | 403 | Hecho el 10-dic-2026. Rol `cliente`, `GET /v1/solicitudes`, respuesta 403. | SKA3-06 · `2026-12-10/capturas/SKA3-403-cliente.png` |
| C6 | Operador en el catálogo | 403 | Hecho el 10-dic-2026. Rol `operador`, `GET /v1/catalogo/categorias`, respuesta 403. | SKA3-07 · `2026-12-10/capturas/SKA3-403-operador.png` |
| C-Rabbit | Consumidor Rabbit EP2 tras el deploy Kafka | Conexión AMQP | OK. `amqp://solicitudes_consumidor@172.31.18.133:5672/mesatech` y `ESTAB` hacia `172.31.18.133:5672` a las 23:32:50. | `capturas/02-b-ss-rabbit-curl-401.png` |

## Tres flujos Kafka

Ejecutados el 29-nov-2026 en la EC2 B, con eventos publicados en el broker de la EC2 D. El alta desde React queda en C2.

| Tópico | Evento | Key | Partición | RDS / decisión | Log |
| --- | --- | --- | --- | --- | --- |
| solicitud.creada | `d76e10d5-6344-4593-95bb-666ddc5ba99a` · solicitud 3 · folio 0003 · nivel 4 · nacida del POST de la app | `solicitud-3` | 0 offset 58 | `PRODUCTOR_ENVIADO_ACK` y fila PREFERENTE en `seguimiento_solicitud` | SKA3-02 · `2026-12-10/capturas/SKA3-LOG-solicitud-3.png` |
| solicitud.estado | `cba0e88e-2af4-4ea6-9c29-e1f7e93df236` · solicitud 3 · CREADA→ASIGNADA · nacida del PATCH de la app | `solicitud-3` | 0 offset 2 | `PRODUCTOR_ENVIADO_ACK` y fila en `historial_estado_solicitud`, `en_atencion=t` | 2-dic-2026 |
| solicitud.estado | `78aed0f5-4e8c-415f-8581-3e65bc4cf3eb` · solicitud 3 · ASIGNADA→EN_PROCESO | `solicitud-3` | 0 offset 3 | `PRODUCTOR_ENVIADO_ACK`, `en_atencion=t` | `2026-12-02/capturas/SKA3-11-en-proceso.png` |
| solicitud.estado | `32c9d3a4-af38-4c0e-8edf-2e02e15883e2` · solicitud 3 · EN_PROCESO→RESUELTA | `solicitud-3` | 0 offset 4 | `PRODUCTOR_ENVIADO_ACK`, `en_atencion=f` | `2026-12-02/capturas/SKA3-11-resuelta.png` |
| solicitud.creada | `1523699b-6c1a-4790-a88a-5d0ae1a1f302` · solicitud 910001 · nivel 5 | `910001` | 0 offset 0 | `CONSUMIDO_GUARDADO_PREFERENTE` | SKA3-10 |
| solicitud.creada | `ec679d1f-5f61-4f06-9040-164fa940025b` · solicitud 930001 | `930001` | 2 offset 0 | `CONSUMIDO_GUARDADO_NORMAL` | SKA3-10 · lote de lag |
| solicitud.estado | `b4f25f63-dcb5-4bf0-a9ec-4edd85901c06` · CREADA→ASIGNADA | `910001` | 0 offset 0 | `CONSUMIDO_GUARDADO_CONTINUA_EN_SEGUIMIENTO` | SKA3-11 |
| solicitud.estado | `e6f7863a-4452-47b4-95a9-baca9e9ce852` · EN_PROCESO→RESUELTA | `910003` | 1 offset 1 | `CONSUMIDO_GUARDADO_SALIO_DE_ATENCION` | SKA3-21 |
| solicitud.estado | `6d052163-e5ea-4cef-a9c1-c9d6feb007f4` · ASIGNADA→EN_PROCESO · solicitud 940010 | `solicitud-940010` | 2 offset 0 | `CONSUMIDO_GUARDADO_CONTINUA_EN_SEGUIMIENTO` · RDS `en_atencion=t` | 1-dic-2026 |
| solicitud.estado | `67c25718-c88a-4d32-9f8d-dbedb4080eb8` · EN_PROCESO→RESUELTA · misma solicitud | `solicitud-940010` | 2 offset 1 | `CONSUMIDO_GUARDADO_SALIO_DE_ATENCION` · RDS `en_atencion=f` | 1-dic-2026 |
| catalogo.prioridad | Evidencia de Nico. Este servicio no consume ese tópico. | | | | SKA3-12 |

## Validación DTO (por tópico)

| Tópico | Inválido (motivo) | Válido misma key | Evidencia |
| --- | --- | --- | --- |
| solicitud.creada | key `910002`, `prioridadNivel: debe estar entre 1 y 5` → DLQ | key `910002`, nivel 5, `CONSUMIDO_GUARDADO_PREFERENTE` p1 off 1 | SKA3-20 · `dlq-mesatech.dlq.eventos.txt` |
| solicitud.estado | key `910003`, `estadoNuevo: debe pertenecer a EstadoSolicitud` (`FINALIZADA`) → DLQ | key `910003`, EN_PROCESO→RESUELTA, `CONSUMIDO_GUARDADO_SALIO_DE_ATENCION` p1 off 1 | SKA3-21 |
| catalogo.prioridad | Nico | Nico | SKA3-22 |

Idempotencia: el mismo `eventId` de creada y de estado se volvió a publicar y quedó `IGNORADO_DUPLICADO_IDEMPOTENTE` (offsets 1).

## Concurrencia

Lote de 90 eventos en `mesatech.solicitud.creada`. `mesatech.solicitud.estado` se mantuvo en lag 0. El tiempo es desde la asignación de particiones hasta lag 0. El arranque de Spring (~13 s) no entra en esa cifra.

| Run | concurrency | Volumen lote | Tiempo recuperación | Evidencia |
| --- | --- | --- | --- | --- |
| 1 | 1 | 90 (keys 931001–931090). Lag p0=30, p1=34, p2=26. Un listener con las 3 particiones de creada. | ~4 s (23:31:58 → 23:32:02) | SKA3-30 · `lag-conc1-while-stopped.txt`, `lag-conc1-recovery.txt` |
| 2 | 3 | 90 (keys 930001–930090). Lag p0=26, p1=37, p2=27. Un listener por partición. | ~3 s (23:29:37 → 23:29:40) | SKA3-31 · `lag-conc3-while-stopped.txt`, `lag-conc3-recovery.txt` |

## Lag

Ver [`PROCEDIMIENTO-CONSUMER-LAG.md`](PROCEDIMIENTO-CONSUMER-LAG.md).

| Momento | Evidencia |
| --- | --- |
| Antes / durante, concurrencia 3 | `lag-conc3-while-stopped.txt` |
| Después, concurrencia 3 | `lag-conc3-recovery.txt` |
| Antes / durante, concurrencia 1 | `lag-conc1-while-stopped.txt` |
| Después, concurrencia 1 | `lag-conc1-recovery.txt` |
| Cierre con concurrencia 3 y lag 0 | `lag-final-conc3.txt` |

## Búsqueda por eventId

En `Evidencias/2026-11-29/operacion.jsonl`, `eventId` `1523699b-6c1a-4790-a88a-5d0ae1a1f302` aparece dos veces en `mesatech.solicitud.creada`, partición 0: offset 0 `CONSUMIDO_GUARDADO_PREFERENTE` y offset 1 `IGNORADO_DUPLICADO_IDEMPOTENTE`. SKA3-50.
