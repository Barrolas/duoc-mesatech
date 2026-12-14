# Evidencias Ari — EP3

**Archivo de capturas:** [`Evidencia EP3 - Ari.docx`](Evidencia%20EP3%20-%20Ari.docx)  
**Actualizado:** 2026-12-01 (America/Santiago)

| ID | Qué capturar | Estado | Dónde está la evidencia |
| --- | --- | --- | --- |
| ARI3-01 | EIP asociadas a las 4 EC2 | **Cubierto** | Word: asignación de las 4 EIP y listado de instancias |
| ARI3-02 | SG (matriz de puertos) | **Cubierto** | Word: reglas de entrada de A, B, C, D y de los 2 RDS |
| ARI3-03 | Rabbit `docker compose ps` + binding | **Cubierto** | Word: `docker compose ps`, `rabbitmqctl list_bindings -p mesatech` y UI (`catalogo.exchange` → `solicitudes.catalogo.queue`, routing key `categoria.creada`) |
| ARI3-04 | Kafka compose healthy + tópicos con 3 particiones | **Cubierto** | Word: `docker compose ps` en D y `kafka-topics --describe` (`PartitionCount: 3`, RF=1). PNG del 10-dic-2026 22:48: `ARI-kafka-docker-ps-2026-12-10.png`. En `172.31.19.10`, `apache/kafka:3.8.0` (puerto 9092) y `provectuslabs/kafka-ui:latest` (puerto 8088), los dos en marcha. |
| ARI3-05 | RDS sin acceso público | **Cubierto** | Word: ambos RDS con «Accesible públicamente: No», SG y endpoints |
| ARI3-L01 | Consumer group lag (`describe`) para el informe | **Cubierto** | Medición del 29-nov-2026 en `../../Skarlett/Evidencias/2026-11-29/` (`lag-conc3-while-stopped.txt`, `lag-conc3-recovery.txt`, `lag-conc1-while-stopped.txt`, `lag-conc1-recovery.txt`). Grupo `mesatech-solicitudes-kafka`, tópico `mesatech.solicitud.creada`, 90 mensajes. Concurrencia 3: lag 0 a las 23:29:40 (~3 s). Concurrencia 1: lag 0 a las 23:32:02 (~4 s). Resumen con `CURRENT-OFFSET`, `LOG-END-OFFSET` y lag por partición enviado a Giannina el 1-dic-2026. |
| ARI-ET-01 | `kafka-topics --describe` con `mesatech.dlq.eventos` en 3 particiones | **Cubierto en la ET** | La captura salió de esta carpeta. Está en [`../../../../ET/Evidencias/ARI-ET-kafka-describe-2026-12-04.png`](../../../../ET/Evidencias/ARI-ET-kafka-describe-2026-12-04.png). EC2 D, `172.31.19.10`, 4-dic-2026 22:12. `mesatech.dlq.eventos` con `PartitionCount: 3` y `ReplicationFactor: 1`, particiones 0, 1 y 2. También se ven `mesatech.catalogo.prioridad`, `mesatech.solicitud.creada` y `mesatech.solicitud.estado` con las mismas cifras. |
| ARI-ET-02 | Fila de `auditoria_prioridad` en la RDS de Catálogo | **Cubierto en la ET** | [`../../../../ET/Evidencias/ARI-ET-auditoria-prioridad-2026-12-11.png`](../../../../ET/Evidencias/ARI-ET-auditoria-prioridad-2026-12-11.png). EC2 A, 11-dic-2026 03:24:51 UTC. Prioridad 3, `Alta` → `Alta opcional`, `REVISION_SUSTANTIVA`, `event_id` `2b2571d9-d164-4b7c-8272-2e7c951394ba`. Una sola fila. |
