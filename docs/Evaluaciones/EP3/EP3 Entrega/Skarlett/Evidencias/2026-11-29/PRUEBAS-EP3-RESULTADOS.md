# Pruebas EP3 — resultados (borrador)

**Fecha:** domingo 29-nov-2026, 23:21–23:33 (America/Santiago, UTC-3)  
**Repo:** `origin/dev` `03d94f5` · **Servicio:** `mesatech-ms-solicitudes` en EC2 B (`3.221.105.184`) · puerto 8081  
**Kafka:** EC2 D (`52.207.167.121`), bootstrap privado `172.31.19.10:9092`, grupo `mesatech-solicitudes-kafka`  
**No se hizo commit ni push.** El servicio quedó corriendo con `KAFKA_LISTENER_CONCURRENCY=3`.

Evidencias en esta carpeta: `operacion-funcionales.jsonl`, `operacion.jsonl` (188 líneas), `dlq-mesatech.dlq.eventos.txt`, `lag-conc3-*.txt`, `lag-conc1-*.txt`, `lag-final-conc3.txt`.

Nota: el tópico `mesatech.dlq.eventos` no existía en el broker (Ari había creado solo los 3 de negocio). Se creó con 3 particiones y RF=1 para poder completar el flujo inválido → DLQ.

---

## Continuidad EP2

| # | Entrada | Esperado | Obtenido | Evidencia |
| --- | --- | --- | --- | --- |
| C1 | POST categoría vía app (Rabbit) | Copia en RDS Solicitudes | **No ejecutado.** Requiere JWT Entra (login interactivo / client SPA). El Gateway además responde 503 porque el BFF en la EC2 A no está levantado. | — |
| C2 | Crear solicitud con categoría | HTTP 2xx | **No ejecutado.** Misma causa: hace falta token Entra y BFF en A. | — |
| C3 | v1 vs v2 | Respuesta según versión | **No ejecutado.** Misma causa. En B, sin token, `/v1/solicitudes` y `/v2/solicitudes/mias` responden 401. | SKA3-03 parcial |
| C4 | Sin token en Gateway | 401 | **Parcial.** `curl` al Invoke URL `https://v2khybjs2j.execute-api.us-east-1.amazonaws.com/v1/solicitudes` (y `/`, `/v2/solicitudes`) → **503** (BFF de A caído, como advierte el inventario de Ari). En la EC2 B, `curl http://127.0.0.1:8081/v1/solicitudes` → **401**. | SKA3-04 |
| C-Rabbit | Consumidor Rabbit EP2 sigue conectado | Conexión AMQP establecida | **OK.** Tras el deploy y tras cada restart (incl. el final a conc. 3): `Created new connection: ... amqp://solicitudes_consumidor@172.31.18.133:5672/mesatech`. `ss` en B: `ESTAB` hacia `172.31.18.133:5672`. | journalctl + `ss` en B, 23:32:50 |

---

## Tres flujos Kafka (consumo en B)

| Tópico | Evento | Key | Partición | Offset | RDS / log | Evidencia |
| --- | --- | --- | --- | --- | --- | --- |
| `mesatech.solicitud.creada` | `eventId=1523699b-6c1a-4790-a88a-5d0ae1a1f302` · `solicitudId=910001` · `tipoEvento=solicitud.creada` | `910001` | 0 | 0 | `CONSUMIDO_GUARDADO_PREFERENTE` en `operacion.jsonl` y journal a las **23:26:45** | SKA3-10 |
| `mesatech.solicitud.estado` | `eventId=b4f25f63-dcb5-4bf0-a9ec-4edd85901c06` · `CREADA→ASIGNADA` · `solicitudId=910001` | `910001` | 0 | 0 | `CONSUMIDO_GUARDADO_CONTINUA_EN_SEGUIMIENTO` a las **23:26:54** | SKA3-11 |
| `mesatech.catalogo.prioridad` | (evidencia de Nico; este MS no consume ese tópico) | — | — | — | No corresponde a Skarlett | SKA3-12 |

---

## Idempotencia y validación DTO (inválido → DLQ, luego válido misma key)

| # | Entrada | Esperado | Obtenido | Evidencia |
| --- | --- | --- | --- | --- |
| I1 | Reenviar el mismo `eventId` de creada (`1523699b-…f302`, key `910001`) | Ignorar duplicado, ack | **OK.** offset 1, `IGNORADO_DUPLICADO_IDEMPOTENTE` a las **23:26:46** | `operacion-funcionales.jsonl` |
| I2 | Reenviar el mismo `eventId` de estado (`b4f25f63-…1c06`, key `910001`) | Ignorar duplicado, ack | **OK.** offset 1, `IGNORADO_DUPLICADO_IDEMPOTENTE` a las **23:26:56** | `operacion-funcionales.jsonl` |
| V1 creada | Inválido: `prioridadNivel=9`, key `910002`, `eventId=5c07671b-…547d` | Rechazo de contrato y envío a DLQ | **OK.** `RECHAZADO_VALIDACION_DLT:mesatech.dlq.eventos`, detalle `prioridadNivel: debe estar entre 1 y 5` (**23:26:49**, p1 off 0). El mensaje está en `mesatech.dlq.eventos` p1 off 0. | SKA3-20 · `dlq-mesatech.dlq.eventos.txt` |
| V1b | Válido misma key `910002`, nuevo `eventId=0eba1444-…a800`, nivel 5 | Consumido y guardado | **OK.** `CONSUMIDO_GUARDADO_PREFERENTE`, p1 off 1, **23:26:51** | SKA3-20 |
| V2 estado | Inválido: `estadoNuevo=FINALIZADA`, key `910003`, `eventId=aea7aae7-…4e9e` | Rechazo y DLQ | **OK.** `RECHAZADO_VALIDACION_DLT:mesatech.dlq.eventos`, detalle `estadoNuevo: debe pertenecer a EstadoSolicitud` (**23:26:59**, p1 off 0). En DLQ p1 off 1. | SKA3-21 · `dlq-mesatech.dlq.eventos.txt` |
| V2b | Válido misma key `910003`, `eventId=e6f7863a-…e852`, `EN_PROCESO→RESUELTA` | Consumido y guardado | **OK.** `CONSUMIDO_GUARDADO_SALIO_DE_ATENCION`, p1 off 1, **23:27:02** | SKA3-21 |

---

## Concurrencia y consumer lag

Procedimiento: detener el consumidor (pausa controlada), publicar un lote de **90** eventos únicos en `mesatech.solicitud.creada`, medir lag máximo, arrancar y cronometrar hasta lag ≈ 0. Luego repetir con la otra concurrencia. Los tópicos `estado` se mantuvieron en lag 0.

El arranque de Spring (~13 s) domina el tiempo total. El dato comparable de procesamiento es **desde “partitions assigned” hasta lag 0**.

| Run | concurrency | Volumen lote | Lag máximo (detenido) | Asignación | Tiempo recuperación | Evidencia |
| --- | --- | --- | --- | --- | --- | --- |
| 2 | **3** | 90 msgs (keys 930001–930090) | p0=26, p1=37, p2=27 (total **90**; p2 no aparecía en `--describe` hasta que hubo offset committed) | Un listener por partición (`creada-0/1/2`) | Assigned **23:29:37** → lag 0 **23:29:40** (**~3 s**). Mid 23:29:36: lag 41. Started 23:29:33. | SKA3-31 · `lag-conc3-while-stopped.txt`, `lag-conc3-recovery.txt` |
| 1 | **1** | 90 msgs (keys 931001–931090) | p0=30, p1=34, p2=26 (total **90**), log-end 184 | Un solo listener: `[creada-0, creada-1, creada-2]` (y otro con las 3 de estado) | Assigned **23:31:58** → lag 0 **23:32:02** (**~4 s**). Mid 23:31:59: lag 38. Started 23:31:55. | SKA3-30 · `lag-conc1-while-stopped.txt`, `lag-conc1-recovery.txt` |

Con 90 mensajes el cuello no alcanza a notarse fuerte (ambos lotes se drenan en 3–4 s). La diferencia clara para la lámina es la **asignación**: conc. 3 reparte una partición por listener; conc. 1 concentra las 3 en un consumer. Si una partición queda con lag alto, el operador debería mirar ese listener / esa key grouping, no el grupo entero.

Tras las pruebas se restauró `KAFKA_LISTENER_CONCURRENCY=3`, se reinició y a las **23:32:54** volvieron a asignarse las 6 particiones (3+3), lag 0. Archivo: `lag-final-conc3.txt`. `operacion.jsonl` quedó con **188** líneas (8 funcionales + 180 del lag, todos los eventId del lote únicos y `CONSUMIDO_GUARDADO_*`).

---

## Comandos para capturas (Skarlett)

Hacerlo en la EC2 con el lab prendido. SSH desde su PC:

```powershell
ssh -i C:\Users\Skarlett\.ssh\mesatech-ep2.pem ubuntu@3.221.105.184
ssh -i C:\Users\Skarlett\.ssh\mesatech-ep2.pem ubuntu@52.207.167.121
```

**SKA3-04 (401 en B):** en B  
`curl -sS -o /dev/null -w "%{http_code}\n" http://127.0.0.1:8081/v1/solicitudes`

**SKA3-10/11 e idempotencia / DLQ (logs):** en B  
`grep -E '910001|910002|910003|IGNORADO_DUPLICADO|RECHAZADO_VALIDACION' /home/ubuntu/apps/logs/operacion.jsonl`  
`sudo journalctl -u mesatech-ms-solicitudes.service --since "2026-11-30 02:26:40" | grep -E "eventId=1523699b|eventId=b4f25f63|RECHAZADO_VALIDACION|IGNORADO_DUPLICADO"`

**SKA3-20/21 (DLQ):** en D  
`docker exec kafka /opt/kafka/bin/kafka-console-consumer.sh --bootstrap-server localhost:9092 --topic mesatech.dlq.eventos --from-beginning --property print.key=true --property print.partition=true --property print.offset=true --timeout-ms 8000`

**SKA3-30/31/40-42 (lag y asignación):** en D  
`docker exec kafka /opt/kafka/bin/kafka-consumer-groups.sh --bootstrap-server localhost:9092 --describe --group mesatech-solicitudes-kafka`

Quedó lag 0 y 3 consumers de `creada` (host `172.31.23.125`). Opcional: UI Kafka `http://52.207.167.121:8088` (grupo + tópicos + DLQ).

**Rabbit (continuidad):** en B  
`ss -tnp | grep 5672`  
`sudo journalctl -u mesatech-ms-solicitudes.service --since "2026-11-30 02:32:40" | grep "Created new connection"`

**Estado del servicio (conc. 3):** en B  
`systemctl status mesatech-ms-solicitudes.service`  
`grep KAFKA_LISTENER_CONCURRENCY /home/ubuntu/mesatech.env`
