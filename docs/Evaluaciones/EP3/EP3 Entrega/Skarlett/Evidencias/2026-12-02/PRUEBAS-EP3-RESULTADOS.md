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

## Copia de la categoría

En `categorias_locales`, misma RDS:

| categoria_id | nombre | event_id | fecha_evento |
| --- | --- | --- | --- |
| 7 | EP3-captura-SKA3 | 0fec4571-2fb5-4e65-a893-2d27d3412e5e | 2026-12-02 18:35:21 UTC |

## Cambio de estado desde la aplicación

PATCH de la solicitud 3, de CREADA a ASIGNADA. La fila de `solicitudes` quedó en ASIGNADA.

```json
{"timestampUtc":"2026-12-02T20:35:53.817644253Z","nivel":"INFO","servicio":"ms-solicitudes","grupo":"mesatech-solicitudes-kafka","topico":"mesatech.solicitud.estado","particion":0,"offset":2,"key":"solicitud-3","eventId":"cba0e88e-2af4-4ea6-9c29-e1f7e93df236","resultado":"PRODUCTOR_ENVIADO_ACK"}
```

| estado_anterior | estado_nuevo | en_atencion | particion | offset_kafka | evento_key | event_id |
| --- | --- | --- | --- | --- | --- | --- |
| CREADA | ASIGNADA | verdadero | 0 | 2 | solicitud-3 | cba0e88e-2af4-4ea6-9c29-e1f7e93df236 |
