# Evidencias Skarlett — EP3

Detalle en [PRUEBAS-EP3.md](../PRUEBAS-EP3.md) y [INFORME-EP3.md](../INFORME-EP3.md). Carpeta de la corrida: `2026-11-29/`.

| ID | Qué capturar | Estado |
| --- | --- | --- |
| SKA3-01 | POST categoría y copia Rabbit en RDS Solicitudes | Pendiente. Lab apagado el 1-dic-2026. |
| SKA3-02 | Crear solicitud desde la app (HTTP 2xx) | Pendiente. Misma causa. |
| SKA3-03 | v1 vs v2 con token | Parcial. Sin token, el Gateway responde 401 en v1 y en v2 (1-dic-2026). Falta con token. |
| SKA3-04 | 401 del Gateway sin token | Hecho. 401 en v1 y v2 el 1-dic-2026, con el BFF en A:8080. |
| SKA3-05 | Consumidor Rabbit EP2 sigue conectado | Hecho. `capturas/02-b-ss-rabbit-curl-401.png` |
| SKA3-10 | `mesatech.solicitud.creada` preferente y normal | Hecho. `operacion-funcionales.jsonl` y lote `operacion.jsonl` |
| SKA3-11 | `mesatech.solicitud.estado` sigue en seguimiento y sale de atención | Hecho. ASIGNADA y RESUELTA en el log |
| SKA3-12 | `mesatech.catalogo.prioridad` | Nico |
| SKA3-20 | DTO inválido y válido, misma key, creada | Hecho. DLQ + offset siguiente |
| SKA3-21 | DTO inválido y válido, misma key, estado | Hecho. DLQ + RESUELTA |
| SKA3-30 | Concurrencia 1 | Hecho. ~4 s, 90 mensajes |
| SKA3-31 | Concurrencia 3 | Hecho. ~3 s, 90 mensajes |
| SKA3-40..42 | Lag por partición, antes y después | Hecho. `lag-conc1-*.txt`, `lag-conc3-*.txt`, `lag-final-conc3.txt` |
| SKA3-50 | Búsqueda por eventId en `operacion.jsonl` | Hecho. `1523699b-6c1a-4790-a88a-5d0ae1a1f302` |
