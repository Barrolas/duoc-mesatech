# Defensa transversal — parte de Ari

**Asignatura:** DSY1107 · MesaTech Cloud  
**Defensa:** lunes 14-dic-2026, 19:01, sala PA-DST1  
**Alcance:** las máquinas, RabbitMQ, Kafka y el lag. Catálogo y `auditoria_prioridad` los explica Nicolás. El Gateway y el contrato JSON, Giannina. La solicitud y el consumidor, Skarlett.

## Lo que cierro yo

1. Cuatro EC2, cada una con Elastic IP para entrar por SSH, y dos RDS sin acceso público. Catálogo y Solicitudes no comparten base.
2. RabbitMQ en la EC2 C y Kafka en la EC2 D. Las aplicaciones usan la IP privada (`172.31.18.133:5672` y `172.31.19.10:9092`), no la Elastic IP.
3. `mesatech.dlq.eventos` tiene 3 particiones y factor de replicación 1. El volcado de Skarlett muestra dos mensajes en la partición 1. Las particiones 0 y 2 existen y ese día no tenían mensajes.
4. En la EC2 D la imagen es `apache/kafka:3.8.0`. El `3.9.0` es el compose local, no el de la máquina.
5. El 29 de noviembre el grupo `mesatech-solicitudes-kafka` recuperó el lag de `mesatech.solicitud.creada`.

## Evidencias

| Qué demuestra | Dónde |
| --- | --- |
| `--describe` del 4-dic-2026 en la EC2 D (`172.31.19.10`). Los cuatro tópicos de negocio, incluida `mesatech.dlq.eventos`, con `PartitionCount: 3` y `ReplicationFactor: 1`. La captura es de la ET | [`ARI-ET-kafka-describe-2026-12-04.png`](../../../../ET/Evidencias/ARI-ET-kafka-describe-2026-12-04.png) |
| Imagen `apache/kafka:3.8.0` en `~/kafka/compose.yaml` de la EC2 D, bootstrap `172.31.19.10:9092` | [`Inventario_AWS_EP3.md`](../Inventario_AWS_EP3.md) §4 |
| `docker ps` del 10-dic-2026 22:48 en la EC2 D. `apache/kafka:3.8.0` en 9092 y `kafka-ui` en 8088, los dos en marcha | [`ARI-kafka-docker-ps-2026-12-10.png`](../Evidencias/ARI-kafka-docker-ps-2026-12-10.png) |
| Cuatro EC2, EIP, IP privada, security groups y dueño de cada RDS | [`Inventario_AWS_EP3.md`](../Inventario_AWS_EP3.md) §1 y §2 |
| RDS de Catálogo y de Solicitudes sin acceso público | [`Evidencias/RDS-Catalogo.png`](../Evidencias/RDS-Catalogo.png), [`Evidencias/RDS-Solicitudes.png`](../Evidencias/RDS-Solicitudes.png) |
| Binding `catalogo.exchange` → `solicitudes.catalogo.queue`, etiqueta `categoria.creada` | [`Evidencias/Bindings-RabbitMQ.png`](../Evidencias/Bindings-RabbitMQ.png) |
| Rabbit en marcha en la EC2 C | [`Evidencias/ARI3-03.png`](../Evidencias/ARI3-03.png) |
| EIP, security groups y el `--describe` anterior, reunidos en el Word | [`Evidencias/Evidencia EP3 - Ari.docx`](../Evidencias/Evidencia%20EP3%20-%20Ari.docx) |
| Lag del 29-nov-2026. Grupo `mesatech-solicitudes-kafka`, tópico `mesatech.solicitud.creada`, 90 mensajes. Concurrencia 3: lag 0 a las 23:29:40 (~3 s). Concurrencia 1: lag 0 a las 23:32:02 (~4 s) | `Skarlett/Evidencias/2026-11-29/lag-conc3-while-stopped.txt`, `lag-conc3-recovery.txt`, `lag-conc1-while-stopped.txt`, `lag-conc1-recovery.txt` |
| Fila de `auditoria_prioridad` en la RDS de Catálogo. 11-dic-2026 03:24:51 UTC, EC2 A. Prioridad 3, `Alta` → `Alta opcional`, `REVISION_SUSTANTIVA`, `event_id` `2b2571d9-d164-4b7c-8272-2e7c951394ba`. Es la única fila | [`ARI-ET-auditoria-prioridad-2026-12-11.png`](../../../../ET/Evidencias/ARI-ET-auditoria-prioridad-2026-12-11.png) |

## Qué digo si preguntan

Las cuatro máquinas están separadas para que una pueda detenerse. RabbitMQ lleva la categoría de Catálogo a Solicitudes. Kafka no hace ese viaje: es el seguimiento, en la EC2 D, un solo broker, replicación 1. `acks=all` avisa que el líder escribió. La fila queda cuando el consumidor confirma, y eso lo muestra Skarlett.

Si el laboratorio se apaga, Rabbit, Kafka y Solicitudes vuelven solos. El BFF y Catálogo en la EC2 A no tienen systemd: hay que levantarlos con `~/apps/start-ms-catalogo.sh` y el `nohup` del BFF. El 4 de diciembre Catálogo quedó en el puerto 8082 y el BFF respondió **200** en `/public/hola`. Desde el PC, el Gateway respondió **401** en `/v1/solicitudes`.

La fila de `auditoria_prioridad` sí está en la RDS de Catálogo desde el 11 de diciembre: prioridad 3, `Alta` pasó a `Alta opcional`, `REVISION_SUSTANTIVA`. La prueba del 2 de diciembre fue local y no es esa fila. El Gateway no valida el token: lo revisa el BFF.
