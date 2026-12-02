# Informe EP3 — Skarlett (`ms-solicitudes`)

**Equipo MesaTech · DSY1107**  
**Corrida:** domingo 29-nov-2026, 23:21–23:33 (America/Santiago). En UTC, 30-nov-2026 02:26–02:32.  
**Commit de referencia en `dev`:** `61ff3f3` (evidencias en `072d72d`).  
**Revisión de este informe:** 1-dic-2026. El Learner Lab no respondió (22, 8080, 8081, 9092 y 8088 en timeout). El API Gateway siguió respondiendo 503.

## 1. Versiones, EC2 y RDS

| Pieza | Versión / dato |
| --- | --- |
| `ms-solicitudes` | Spring Boot 4.1.1, Java 17, `spring-boot-starter-kafka` |
| Broker | `apache/kafka:3.8.0` (KRaft) en EC2 D, Compose en `~/kafka/compose.yaml` |
| Rabbit | 4.2.9, imagen `rabbitmq:4.2-management`, EC2 C |
| Grupo | `mesatech-solicitudes-kafka` |
| Tópicos de este servicio | `mesatech.solicitud.creada`, `mesatech.solicitud.estado` (3 particiones, RF=1) |
| Rechazo | `mesatech.dlq.eventos` |
| Log | `Evidencias/2026-11-29/operacion.jsonl` (188 líneas) |

| Rol | EC2 | EIP (28-nov-2026) | Privada | Dueño del dato |
| --- | --- | --- | --- | --- |
| B · este servicio | `i-0b99595991c09d866` | `3.221.105.184` | `172.31.23.125` | RDS Solicitudes, Skarlett. `mesatech-ep2-solicitudes` / base `mesatech_solicitudes`. No pública. 5432 solo desde el SG de B. |
| D · Kafka | `i-06e5ec5c80e7d4101` | `52.207.167.121` | `172.31.19.10` | Ari. Bootstrap de las apps: `172.31.19.10:9092` |
| C · Rabbit | `i-05fc13c5d3273e566` | `32.199.222.166` | `172.31.18.133` | Ari. AMQP `172.31.18.133:5672`, vhost `mesatech` |
| A · Catálogo y BFF | `i-0a7c485a5fd3c064c` | `184.196.102.98` | `172.31.17.69` | RDS Catálogo, Nicolás |

La Elastic IP se usa para entrar por SSH. Kafka y Rabbit, desde las aplicaciones, usan la IP privada.

## 2. Reglas de este servicio

| Tópico | Regla | Los dos resultados, 29-nov |
| --- | --- | --- |
| `mesatech.solicitud.creada` | `prioridadNivel >= 4` → `PREFERENTE`; si no, `NORMAL` | `910001` nivel 5 → `CONSUMIDO_GUARDADO_PREFERENTE`. `930001` → `CONSUMIDO_GUARDADO_NORMAL` (partición 2, offset 0). En `operacion.jsonl` hay 74 preferentes y 108 normales. |
| `mesatech.solicitud.estado` | `RESUELTA` o `CERRADA` → fuera de atención; otro estado válido → sigue en seguimiento | `910001` CREADA→ASIGNADA → `CONSUMIDO_GUARDADO_CONTINUA_EN_SEGUIMIENTO`. `910003` EN_PROCESO→RESUELTA → `CONSUMIDO_GUARDADO_SALIO_DE_ATENCION`. |

El ack es manual y ocurre después de guardar. Un `eventId` ya guardado se ignora y también se confirma, para no dejar la partición trabada. Un DTO inválido se confirma y se publica en `mesatech.dlq.eventos`, con el campo y el motivo en el log. Un fallo de base no se confirma: Kafka reintenta.

## 3. Pruebas

Entrada, esperado, obtenido y archivo están en [PRUEBAS-EP3.md](PRUEBAS-EP3.md). Resumen:

**Kafka y lag, hechos.** El inválido de creada (`prioridadNivel` 9, key `910002`) fue a la DLQ y el válido siguiente, con la misma key, se guardó en la partición 1, offset 1. El inválido de estado (`FINALIZADA`, key `910003`) siguió el mismo camino. Con el consumidor detenido se publicaron 90 eventos solo en `mesatech.solicitud.creada`; `mesatech.solicitud.estado` quedó en lag 0. Concurrencia 3: un listener por partición, lag 26+37+27, recuperación ~3 s (~30 eventos/s). Concurrencia 1: un listener con las tres particiones, lag 30+34+26, recuperación ~4 s (~22 eventos/s). La diferencia visible es la asignación, no el reloj: con 90 mensajes ambos lotes se vacían en pocos segundos. Si una partición se quedara atrás, el operador mira ese listener y las keys de esa partición.

**Afinidad de key.** `910001` en `mesatech.solicitud.creada` ocupa la partición 0 en el offset 0 y, al reenviar el mismo evento, el offset 1. El 1-dic-2026 la solicitud `940010`, key `solicitud-940010`, tuvo dos cambios seguidos en `mesatech.solicitud.estado`, partición 2: offset 0 `ASIGNADA→EN_PROCESO` (`en_atencion=true`) y offset 1 `EN_PROCESO→RESUELTA` (`en_atencion=false`). Las filas están en `historial_estado_solicitud`.

**Continuidad EP2.** El 1-dic-2026 B sigue conectado a Rabbit (`solicitudes_consumidor` en `172.31.18.133:5672`). El BFF volvió a escuchar en A:8080 y el Gateway responde **401** sin token en `/v1/solicitudes` y en `/v2/solicitudes/mias`. El catálogo escucha en A:8082 y también responde 401 sin token. El 2-dic-2026, con la sesión de administrador en React, se creó la categoría `EP3-captura-SKA3` y la solicitud folio 0003 (`Captura SKA3-02`, estado CREADA, prioridad Alta).

Los eventos del 29-nov se publicaron en el broker de D para probar el consumidor, la DLQ y el lag. El alta del 2-dic nació del POST de la aplicación. En `/home/ubuntu/apps/logs/operacion.jsonl` de la EC2 B, a las 18:35:57 UTC, quedó `PRODUCTOR_ENVIADO_ACK` en `mesatech.solicitud.creada`, key `solicitud-3`, eventId `d76e10d5-6344-4593-95bb-666ddc5ba99a`, partición 0, offset 58. La fila de `seguimiento_solicitud` repite esa partición y ese offset: prioridad Alta, nivel 4, tipo de atención PREFERENTE.

## 4. Búsqueda por eventId

En `operacion.jsonl`, el caso `1523699b-6c1a-4790-a88a-5d0ae1a1f302` reconstruye así:

1. `2026-11-30T02:26:45Z` · INFO · `mesatech.solicitud.creada` · partición 0 · offset 0 · key `910001` · `CONSUMIDO_GUARDADO_PREFERENTE`.
2. `2026-11-30T02:26:46Z` · misma key, partición y `eventId` · offset 1 · `IGNORADO_DUPLICADO_IDEMPOTENTE`.

Consultas para la RDS de Solicitudes, desde la EC2 B, cuando el lab esté encendido:

```sql
SELECT event_id, solicitud_id, prioridad_nivel, tipo_atencion, particion, offset_kafka, evento_key
FROM seguimiento_solicitud
WHERE event_id = '1523699b-6c1a-4790-a88a-5d0ae1a1f302';

SELECT event_id, solicitud_id, estado_anterior, estado_nuevo, en_atencion, particion, offset_kafka
FROM historial_estado_solicitud
WHERE solicitud_id IN (910001, 910003, 940010)
ORDER BY solicitud_id, offset_kafka;
```

El 1-dic-2026, con el lab encendido, la consulta de `940010` devolvió dos filas: partición 2, offsets 0 y 1, `en_atencion` verdadero y después falso.

El 2-dic-2026 la solicitud 3 (`Captura SKA3-02`) devolvió una fila: key `solicitud-3`, partición 0, offset 58, `prioridad_nivel` 4, `tipo_atencion` PREFERENTE. La categoría `EP3-captura-SKA3` está en `categorias_locales` (id 7, eventId `0fec4571-2fb5-4e65-a893-2d27d3412e5e`). El PATCH de esa solicitud, de CREADA a ASIGNADA, dejó `PRODUCTOR_ENVIADO_ACK` en `mesatech.solicitud.estado` (partición 0, offset 2, eventId `cba0e88e-2af4-4ea6-9c29-e1f7e93df236`) y la fila correspondiente en `historial_estado_solicitud`, con `en_atencion` verdadero.

## 5. Lo que sigue, con el lab encendido

1. Las EIP de la sección 1 siguen asociadas. Kafka, Rabbit, `ms-solicitudes`, el BFF (A:8080) y el catálogo (A:8082) quedaron escuchando.
2. El Gateway sin token ya responde 401 en v1 y en v2.
3. Hecho el 2-dic-2026: la categoría `EP3-captura-SKA3` se creó desde React y quedó disponible al armar la solicitud.
4. Hecho el 2-dic-2026: la solicitud 3 tiene `PRODUCTOR_ENVIADO_ACK` y fila en `seguimiento_solicitud` (partición 0, offset 58, PREFERENTE).
5. Los dos cambios de estado de la misma solicitud quedaron hechos: key `solicitud-940010`, partición 2, offsets 0 y 1.
