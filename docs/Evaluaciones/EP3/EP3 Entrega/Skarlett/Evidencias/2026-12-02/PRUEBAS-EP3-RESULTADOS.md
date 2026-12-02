# Pruebas EP3 — 2-dic-2026

Alta desde la aplicación, con la sesión de administrador. La captura de la bandeja está en `capturas/SKA3-02-solicitud-creada.png`.

## Productor

EC2 B (`3.221.105.184`), archivo `/home/ubuntu/apps/logs/operacion.jsonl`.

```json
{"timestampUtc":"2026-12-02T18:35:57.607520825Z","nivel":"INFO","servicio":"ms-solicitudes","grupo":"mesatech-solicitudes-kafka","topico":"mesatech.solicitud.creada","particion":0,"offset":58,"key":"solicitud-3","eventId":"d76e10d5-6344-4593-95bb-666ddc5ba99a","resultado":"PRODUCTOR_ENVIADO_ACK"}
```

## Fila en seguimiento_solicitud

Consulta desde la EC2 B a la RDS de solicitudes.

| solicitud_id | titulo | prioridad_nombre | prioridad_nivel | tipo_atencion | particion | offset_kafka | evento_key |
| --- | --- | --- | --- | --- | --- | --- | --- |
| 3 | Captura SKA3-02 | Alta | 4 | PREFERENTE | 0 | 58 | solicitud-3 |

El nivel guardado es 4. El consumidor marca PREFERENTE desde el nivel 4.
