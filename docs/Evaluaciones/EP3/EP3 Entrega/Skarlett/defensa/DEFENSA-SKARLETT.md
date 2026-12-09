# Defensa transversal — parte de Skarlett

**Asignatura:** DSY1107 · MesaTech Cloud  
**Fecha de la defensa:** lunes 14-dic-2026, 19:01, sala PA-DST1  
**Base de código:** `dev` en `36e2c11` (3-dic-2026). Este texto está solo en la rama local `feature/skarlett-defensa-transversal`. No está en el remoto.  
**Alcance:** lo que defiende Skarlett. Catálogo, Gateway, máquinas y `auditoria_prioridad` los explican Nicolás, Giannina y Ari.

La solicitud de esta parte es la **3** (folio 0003, título «Captura SKA3-02»), creada el 2-dic-2026 desde React con sesión de administrador. Prioridad Alta, nivel 4, categoría `EP3-captura-SKA3`.

## 2. Qué puede hacer cada rol con la solicitud 3

El BFF mira el claim `roles` antes de reenviar. Lo hace `EntraRoles` y `SolicitudesGatewayController`. Si el rol no alcanza, lanza `AccesoDenegadoException` y la respuesta es **403**. El microservicio no repite esa regla.

| Acción | Cliente | Operador | Administrador |
| --- | --- | --- | --- |
| Crear una solicitud (`POST /v1/solicitudes`) | Sí, con token | Sí | Sí |
| Ver las suyas en v1 (`GET /v1/solicitudes/mias`) | Sí | Sí | Sí |
| Ver las suyas en v2 (`GET /v2/solicitudes/mias`) | Sí. La v2 envuelve la misma lista con `version` y `usuario` | Sí | Sí |
| Ver la bandeja (`GET /v1/solicitudes`) | 403 | Sí | Sí |
| Cambiar el estado (`PATCH /v1/solicitudes/3/estado`) | 403 | Sí | Sí |
| Crear o editar una categoría | 403 | 403 | Sí (`CatalogoGatewayController`) |

La sesión del 2-dic era de administrador. Por eso las capturas de ese día muestran la bandeja y los cambios de estado, no el 403 del cliente ni el del operador.

## 4. Secuencia de la solicitud 3

Hay dos tiempos.

**Inmediato.** `SolicitudService.crear` guarda la fila en estado `CREADA` y devuelve esa solicitud. El POST ya respondió. El envío a Kafka va con `whenComplete`: la respuesta HTTP no espera al consumidor ni a la fila de seguimiento.

**Después.** El listener `onSolicitudCreada` lee `mesatech.solicitud.creada`. Si `prioridadNivel` es 4 o 5, escribe `PREFERENTE` en `seguimiento_solicitud`. Si es 1, 2 o 3, escribe `NORMAL`. Recién ahí confirma el offset.

```mermaid
sequenceDiagram
    actor Persona
    participant BFF
    participant MS as ms-solicitudes
    participant K as Kafka
    participant RDS as RDS Solicitudes

    Persona->>BFF: POST /v1/solicitudes
    BFF->>MS: reenvía el POST
    MS->>RDS: guarda la solicitud 3 en CREADA
    MS-->>Persona: respuesta inmediata
    MS->>K: solicitud.creada, key solicitud-3
    Note over K: Si el listener está detenido, el mensaje sigue en el tópico y el lag sube
    K->>MS: onSolicitudCreada
    MS->>RDS: inserta seguimiento_solicitud
    MS->>K: ack del offset
```

**Si el consumidor se detiene.** La persona igual recibe el alta, porque esa respuesta no depende del listener. Los mensajes quedan en el tópico. El grupo `mesatech-solicitudes-kafka` no avanza el offset. En `Evidencias/2026-11-29/lag-conc3-while-stopped.txt` el consumidor figura vacío y `mesatech.solicitud.creada` tiene lag 26 en la partición 0 y lag 37 en la 1. `mesatech.solicitud.estado` quedó en lag 0: ese día el lote se publicó solo en el tópico de alta. Cuando el proceso vuelve, confirma después de guardar. Si PostgreSQL falla, no hay ack y Kafka vuelve a entregar el mensaje.

**Seguir el alta hasta la RDS.**

1. El POST de la aplicación creó la solicitud 3.
2. En el log de la EC2 B, a las 18:35:57 UTC, quedó `PRODUCTOR_ENVIADO_ACK` en `mesatech.solicitud.creada`.
3. Key `solicitud-3`, eventId `d76e10d5-6344-4593-95bb-666ddc5ba99a`, partición 0, offset 58.
4. La fila de `seguimiento_solicitud` repite esa partición y ese offset: prioridad Alta, nivel 4, `PREFERENTE`.
5. La copia de esa línea está en `Evidencias/2026-12-02/PRUEBAS-EP3-RESULTADOS.md`.

La misma key siguió en `mesatech.solicitud.estado`, partición 0:

| Paso | Offset | Cambio | `en_atencion` | eventId |
| --- | --- | --- | --- | --- |
| Sigue en atención | 2 | CREADA → ASIGNADA | verdadero | `cba0e88e-2af4-4ea6-9c29-e1f7e93df236` |
| Sigue en atención | 3 | ASIGNADA → EN_PROCESO | verdadero | `78aed0f5-4e8c-415f-8581-3e65bc4cf3eb` |
| Sale de atención | 4 | EN_PROCESO → RESUELTA | falso | `32c9d3a4-af38-4c0e-8edf-2e02e15883e2` |

`RESUELTA` y `CERRADA` ponen `en_atencion` en falso. Otro estado válido lo deja en verdadero. La regla está en `SeguimientoSolicitudService.registrarCambioEstado`.

## 5. Datos que escribe este servicio

Las dos tablas están en la RDS de Solicitudes. `event_id` es único: el mismo evento no inserta otra fila.

| Tabla | Cuándo se escribe | Campos que hay que poder nombrar |
| --- | --- | --- |
| `seguimiento_solicitud` | Al consumir `mesatech.solicitud.creada` | `event_id`, `solicitud_id`, `prioridad_nivel`, `tipo_atencion`, `particion`, `offset_kafka`, `evento_key` |
| `historial_estado_solicitud` | Al consumir `mesatech.solicitud.estado` | `event_id`, `solicitud_id`, `estado_anterior`, `estado_nuevo`, `en_atencion`, `particion`, `offset_kafka`, `evento_key` |

El JSON de alta lleva `eventId`, `tipoEvento` = `solicitud.creada`, `fechaEvento`, `solicitudId`, `titulo`, `prioridadNombre`, `prioridadNivel` (de 1 a 5) y `categoriaNombre`. El de estado lleva `estadoAnterior` y `estadoNuevo`. El contrato lo armó Giannina. Skarlett lo aplica en `SolicitudCreadaDTO` y `SolicitudEstadoDTO`.

```mermaid
erDiagram
    SEGUIMIENTO_SOLICITUD {
        string event_id
        long solicitud_id
        int prioridad_nivel
        string tipo_atencion
        int particion
        long offset_kafka
        string evento_key
    }
    HISTORIAL_ESTADO_SOLICITUD {
        string event_id
        long solicitud_id
        string estado_anterior
        string estado_nuevo
        boolean en_atencion
        int particion
        long offset_kafka
        string evento_key
    }
```

## 6. Decisión de Skarlett

Confirmo el offset **después** de guardar en PostgreSQL.

- Si la base falla, no confirmo. Kafka reintenta y la fila no se pierde.
- Si ese `eventId` ya está guardado, no inserto otra fila, pero sí confirmo. Un duplicado no deja la partición trabada.
- Si el JSON no pasa la validación, confirmo y publico el rechazo en `mesatech.dlq.eventos`. Leer el mismo JSON otra vez daría el mismo error.

Kafka, en esta parte, no copia datos de Catálogo hacia Solicitudes. Eso sigue en RabbitMQ, con `categoria.creada`, y el publicador es de Nicolás. Kafka deja la historia de **esta** solicitud: se creó y después cambió de estado. La key `solicitud-3` junta esos hechos. Por eso el alta y los tres cambios de estado cayeron en la partición 0.

## 7. Evidencia que sí puedo mostrar

| Qué | Dónde |
| --- | --- |
| Alta de la solicitud 3 y fila PREFERENTE | `Evidencias/2026-12-02/PRUEBAS-EP3-RESULTADOS.md` y `capturas/SKA3-02-solicitud-creada.png` |
| Bandeja v1 con token de administrador | `capturas/SKA3-03-bandeja-v1-con-token.png` |
| EN_PROCESO y RESUELTA desde la bandeja | `capturas/SKA3-11-en-proceso.png`, `capturas/SKA3-11-resuelta.png` |
| Consumidor detenido y lag | `Evidencias/2026-11-29/lag-conc3-while-stopped.txt` |
| Dos rechazos en la DLQ, partición 1 | `Evidencias/2026-11-29/dlq-mesatech.dlq.eventos.txt` (nivel 9 y estado `FINALIZADA`) |
| Regla de 403 | `bff/.../SolicitudesGatewayController.java` y `EntraRoles.java` |
| Ack después de guardar | `ms-solicitudes/.../consumer/SolicitudesConsumer.java` |

## 8. Pendientes de Skarlett

| Id | [VERIFICAR] | Lo que hay | Lo que falta |
| --- | --- | --- | --- |
| S-1 | Foto del log del offset 58 | La línea está copiada en `PRUEBAS-EP3-RESULTADOS.md` | No hay captura de pantalla de `operacion.jsonl` en la EC2 B |
| S-2 | Cliente con 403 | El BFF responde 403 en la bandeja y en el cambio de estado. La bitácora dice que el 1-dic, sin rol de operador o administrador, la invoke URL dio 403 | No hay PNG de ese 403 en `Evidencias/2026-12-02/capturas/`. La foto de la EP2 (`P8-cliente-403-y-v2.jpg`) es de otra etapa y solo muestra al cliente |
| S-3 | Operador con 403 | El operador recibe 403 si escribe el catálogo | No hay captura de esa respuesta |
| S-4 | Pantalla de v2 | El checklist SKA3-03 dice que, en la misma sesión, Mis solicitudes v2 mostró la fila | El único archivo es `SKA3-03-bandeja-v1-con-token.png` |
| S-5 | Lag de la partición 2 | El txt muestra lag 26 y 37, con el consumidor vacío | La bitácora suma un tercer lag de 27. Esa línea no está en `lag-conc3-while-stopped.txt`. No la uso como cifra |
| S-6 | DLQ de 3 particiones | El volcado muestra dos mensajes en la partición 1. El script `infra/kafka/crear-topicos-ep3.sh` pide `--partitions 3` | No hay `kafka-topics --describe`. Esa salida la cierra Ari. Desde este archivo no afirmo las 3 particiones |
| S-7 | Commit de `dev` | La punta remota sigue en `36e2c11` | Este documento no se sube. `dev` no se mueve |

No hablo como hecho propio de la RDS de Catálogo ni de las unidades systemd de la EC2 A. Eso es de Nicolás.

## Guion

La solicitud 3 salió de la aplicación el 2 de diciembre. El POST responde en el momento: la fila queda creada, folio 0003, prioridad Alta. La persona no espera al seguimiento.

El seguimiento llega después. El servicio publica `solicitud.creada` con la key `solicitud-3`. El listener guarda en `seguimiento_solicitud` y recién entonces confirma. Nivel 4, atención preferente, partición 0, offset 58. El eventId es `d76e10d5-6344-4593-95bb-666ddc5ba99a`.

Si ese listener está detenido, el POST igual ya respondió. El mensaje se queda en el tópico y el lag sube. El 29 de noviembre, con el grupo sin consumidor, la partición 0 tenía lag 26 y la 1 lag 37.

El cliente ve la solicitud 3 en Mis solicitudes, versión 1 y versión 2. Si pide la bandeja o cambia el estado, el BFF responde 403. Operador y administrador la ven en la bandeja y pueden llevarla de creada a asignada, a en proceso y a resuelta. Esos tres pasos quedaron en la misma partición 0, offsets 2, 3 y 4. En resuelta, `en_atencion` queda en falso. El operador no escribe el catálogo: eso también es 403. El administrador sí.

Confirmé el offset después de guardar. Si la base falla, Kafka reintenta. Si el evento ya estaba, no duplico la fila, pero confirmo para no trabar la partición. Si el JSON no sirve, lo dejo en la cola de rechazos. Ahí hay dos mensajes, en la partición 1: un nivel 9 y un estado que no existe. No tengo el `--describe`, así que no digo desde aquí que esa cola tenga tres particiones.

Me falta la foto del log del offset 58, la foto del 403 de cliente y de operador, y la foto de la v2. El texto y el código sí están. El commit de `dev` que uso es `36e2c11`.
