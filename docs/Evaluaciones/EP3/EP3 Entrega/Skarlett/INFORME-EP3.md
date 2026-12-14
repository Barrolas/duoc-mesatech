# Bitácora de Solicitudes — corrida del 29-nov-2026

El informe del equipo, con el formato de la etapa anterior, está en [MesaTech_EP3_Informe_Tecnico.docx](../01-Informe/MesaTech_EP3_Informe_Tecnico.docx). Este archivo conserva el detalle de `ms-solicitudes`. La nota del 1-dic que decía laboratorio apagado y Gateway en 503 corresponde solo a la mañana: por la tarde el BFF estaba arriba y la invoke URL respondió 401 y 200. El 2-dic la continuidad desde React quedó hecha.

**Equipo MesaTech · DSY1107**  
**Corrida de esta bitácora:** domingo 29-nov-2026, 23:21–23:33 (America/Santiago). En UTC, 30-nov-2026 02:26–02:32.  
**Commit de esa corrida en `dev`:** `61ff3f3` (evidencias en `072d72d`). No es el estado del repositorio al 2-dic-2026.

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

**Kafka y lag, hechos.** El inválido de creada (`prioridadNivel` 9, key `910002`) fue a la DLQ y el válido siguiente, con la misma key, se guardó en la partición 1, offset 1. El inválido de estado (`FINALIZADA`, key `910003`) siguió el mismo camino. Con el consumidor detenido se publicaron 90 eventos solo en `mesatech.solicitud.creada`; `mesatech.solicitud.estado` quedó en lag 0. Concurrencia 3: un listener por partición, lag 26+37+27. A las 23:29:36 el lag ya era 41 y a las 23:29:40 estaba en 0. Concurrencia 1: lag 30+34+26; a las 23:31:59 el lag era 38 y a las 23:32:02 estaba en 0. Dividir 90 por esos segundos contaría mensajes ya leídos antes de la asignación. Lo que cambia es la asignación.

**Afinidad de key.** `910001` en `mesatech.solicitud.creada` ocupa la partición 0 en el offset 0 y, al reenviar el mismo evento, el offset 1. El 1-dic-2026 la solicitud `940010`, key `solicitud-940010`, tuvo dos cambios seguidos en `mesatech.solicitud.estado`, partición 2: offset 0 `ASIGNADA→EN_PROCESO` (`en_atencion=true`) y offset 1 `EN_PROCESO→RESUELTA` (`en_atencion=false`). Las filas están en `historial_estado_solicitud`.

**Continuidad, hecha el 2-dic-2026.** El 1-dic B sigue conectado a Rabbit (`solicitudes_consumidor` en `172.31.18.133:5672`). El BFF escuchaba en A:8080. Sin token, la invoke URL respondió **401** en `/v1/solicitudes` y en `/v2/solicitudes/mias`. Con token de Administrador respondió **200**. Sin rol de Operador o Administrador, **403**. El 2-dic, desde React, la categoría `EP3-captura-SKA3` quedó en Catálogo y apareció al crear la solicitud. La solicitud quedó `CREADA`, prioridad Alta, folio 0003. La bandeja v1 mostró la fila. El 10-dic, el JSON v2 en `localhost:3000` también la listó, el cliente recibió 403 en `/v1/solicitudes` y el operador recibió 403 en `/v1/catalogo/categorias`. Capturas en `Evidencias/2026-12-02/capturas/` y `Evidencias/2026-12-10/capturas/`.

Los eventos del 29-nov se publicaron en el broker de D para probar el consumidor, la DLQ y el lag. El alta del 2-dic nació del POST de la aplicación. En `/home/ubuntu/apps/logs/operacion.jsonl` de la EC2 B, a las 18:35:57 UTC, quedó `PRODUCTOR_ENVIADO_ACK` en `mesatech.solicitud.creada`, key `solicitud-3`, eventId `d76e10d5-6344-4593-95bb-666ddc5ba99a`, partición 0, offset 58. La fila de `seguimiento_solicitud` repite esa partición y ese offset: prioridad Alta, nivel 4, tipo de atención PREFERENTE. Esa línea está copiada en `Evidencias/2026-12-02/PRUEBAS-EP3-RESULTADOS.md`. La captura de pantalla es `Evidencias/2026-12-10/capturas/SKA3-LOG-solicitud-3.png`.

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

El 2-dic-2026 la solicitud 3 (`Captura SKA3-02`) devolvió una fila: key `solicitud-3`, partición 0, offset 58, `prioridad_nivel` 4, `tipo_atencion` PREFERENTE. La categoría `EP3-captura-SKA3` está en `categorias_locales` (id 7, eventId `0fec4571-2fb5-4e65-a893-2d27d3412e5e`). Desde la bandeja, la misma key `solicitud-3` pasó por `mesatech.solicitud.estado`, partición 0: offset 2 `CREADA→ASIGNADA`, offset 3 `ASIGNADA→EN_PROCESO` (sigue en atención) y offset 4 `EN_PROCESO→RESUELTA` (`en_atencion` falso). Las capturas de las dos últimas están en `Evidencias/2026-12-02/capturas/SKA3-11-en-proceso.png` y `SKA3-11-resuelta.png`.

## 5. Qué quedó cerrado y qué no

1. Las EIP de la sección 1 siguen asociadas. Kafka, Rabbit y `ms-solicitudes` vuelven solos. El BFF (A:8080) y Catálogo (A:8082) no: si el laboratorio se detiene, hay que arrancarlos de nuevo.
2. El Gateway sin token respondió 401 el 1-dic por la tarde, y 200 con token de Administrador. En la mañana de ese día, con el BFF caído, la misma URL dio 503.
3. La categoría y la solicitud desde React quedaron hechas el 2-dic (`EP3-captura-SKA3`). La copia está en `categorias_locales`, id 7.
4. El ACK del POST y la fila de `seguimiento_solicitud` están escritos en `Evidencias/2026-12-02/PRUEBAS-EP3-RESULTADOS.md` (partición 0, offset 58, PREFERENTE). La captura es `Evidencias/2026-12-10/capturas/SKA3-LOG-solicitud-3.png`.
5. La misma solicitud 3 cambió de estado desde la bandeja, key `solicitud-3`, partición 0, offsets 2, 3 y 4. El 1-dic la solicitud `940010` ya había hecho dos cambios seguidos en la partición 2.
6. La prioridad (corrección de formato y revisión sustantiva en `auditoria_prioridad` de AWS) no está en esta bitácora. El código es de Nicolás. La prueba del 2-dic es local.
