# Informe de arquitectura — MesaTech Cloud

**Asignatura:** DSY1107 · Desarrollo Cloud Native I  
**Defensa:** lunes 14 de diciembre de 2026, 19:01, sala PA-DST1  
**Versión defendida:** rama `dev`, commit `36e2c11` (3 de diciembre de 2026)

## 1. Identificación y resumen ejecutivo

MesaTech Cloud es la mesa de ayuda del caso. Alguien pide soporte y el operador tiene que saber qué atender primero. La usan tres roles de Entra ID: cliente, operador y administrador.

El objetivo de la aplicación es registrar la solicitud y responder en el momento, y dejar el seguimiento escrito aunque el otro servicio se detenga. El alcance defendido es el desplegado en AWS: React, Entra ID, API Gateway, BFF, `ms-catalogo`, `ms-solicitudes`, RabbitMQ, Kafka y dos RDS PostgreSQL. No incluye un segundo broker ni republicación automática si RabbitMQ está caído al crear la categoría.

El resultado alcanzado es una solicitud real, la número 3, creada el 2 de diciembre de 2026 desde React con sesión de administrador. Quedó en la RDS de Solicitudes y su seguimiento quedó en Kafka: key `solicitud-3`, partición 0, offset 58, prioridad Alta, nivel 4, atención preferente.

| Integrante | Qué mantiene |
| --- | --- |
| Ari Araya | Cuatro EC2, dos RDS, RabbitMQ, Kafka y el lag |
| Nicolás Barra | Catálogo, la publicación `categoria.creada` y el tópico de prioridad |
| Giannina Guerrero | API Gateway, el diagrama y el contrato de eventos |
| Skarlett Tropan | Solicitudes, el consumidor, las pruebas y `operacion.jsonl` |

## 2. Requisitos y casos de uso

La aplicación cumple su propósito si una persona autenticada crea una solicitud y el operador puede verla y cambiarle el estado, y si la categoría creada en Catálogo aparece después en el formulario de Solicitudes sin que las dos bases sean la misma.

Figura 1. Casos de uso. El cliente no entra a la bandeja ni cambia el estado. El operador no escribe el catálogo.

```mermaid
flowchart LR
  cliente((Cliente))
  operador((Operador))
  admin((Administrador))
  uc1[Crear solicitud]
  uc2[Ver las suyas v1 y v2]
  uc3[Ver la bandeja]
  uc4[Cambiar estado]
  uc5[Crear categoría]
  cliente --> uc1
  cliente --> uc2
  operador --> uc1
  operador --> uc2
  operador --> uc3
  operador --> uc4
  admin --> uc1
  admin --> uc2
  admin --> uc3
  admin --> uc4
  admin --> uc5
```

### Caso A. Crear la solicitud 3

| | |
| --- | --- |
| Actor | Administrador |
| Condición inicial | Sesión con token. La categoría `EP3-captura-SKA3` ya está en `categorias_locales` |
| Flujo habitual | React envía `POST /v1/solicitudes`. El BFF revisa rol y reenvía. Solicitudes guarda la fila `CREADA` y responde. Después publica `solicitud.creada` |
| Alternativa | Sin token, 401. Rol cliente en la bandeja o en el cambio de estado, 403. JSON de seguimiento con `prioridadNivel` fuera de 1 a 5, no se escribe la fila de seguimiento y el evento va a `mesatech.dlq.eventos` |
| Resultado esperado | La persona ve el alta de inmediato. La fila de seguimiento aparece cuando el consumidor confirma |

Criterio de aceptación: folio 0003, título «Captura SKA3-02», prioridad Alta, nivel 4, key `solicitud-3`.

### Caso B. Copiar la categoría por RabbitMQ

| | |
| --- | --- |
| Actor | Administrador, en Catálogo |
| Condición inicial | RabbitMQ en marcha. Binding `categoria.creada` presente |
| Flujo habitual | Catálogo guarda la categoría, publica y sigue. Solicitudes lee la cola, guarda el mismo id y recién entonces confirma |
| Alternativa | Si Solicitudes está detenido, el mensaje espera en la cola. Si RabbitMQ está apagado, el alta de la categoría responde 503 y no se publica sola después |
| Resultado esperado | El mismo `categoriaId` en las dos bases. En la corrida del 2 de diciembre, id 7, nombre `EP3-captura-SKA3` |

### Caso C. Cambiar el estado de la solicitud 3

| | |
| --- | --- |
| Actor | Operador o administrador |
| Condición inicial | La solicitud 3 existe en `CREADA` |
| Flujo habitual | `PATCH /v1/solicitudes/3/estado`. Tras guardar, se publica `solicitud.estado` con la misma key |
| Alternativa | El cliente recibe 403. Un estado que no existe, como `FINALIZADA`, no se guarda y va a la cola de rechazados |
| Resultado esperado | `CREADA` → `ASIGNADA` → `EN_PROCESO` → `RESUELTA`. Al llegar a `RESUELTA`, `en_atencion` queda en falso |

## 3. Arquitectura y despliegue

Figura 2. Vista lógica. La línea continua es una llamada que espera respuesta. La línea punteada es un evento.

```mermaid
flowchart TB
  react[React]
  entra[Entra ID]
  gw[API Gateway]
  bff[BFF]
  cat[ms-catalogo]
  sol[ms-solicitudes]
  rabbit[RabbitMQ]
  kafka[Kafka]
  rdsC[(RDS Catálogo)]
  rdsS[(RDS Solicitudes)]
  react -->|HTTPS login| entra
  react -->|HTTPS Bearer| gw
  gw -->|HTTP| bff
  bff -->|HTTP 8082| cat
  bff -->|HTTP 8081| sol
  cat -->|SQL| rdsC
  sol -->|SQL| rdsS
  cat -.->|AMQP categoria.creada| rabbit
  rabbit -.->|AMQP| sol
  sol -.->|Kafka solicitud.creada y solicitud.estado| kafka
  kafka -.->|consumo| sol
  cat -.->|Kafka prioridad| kafka
  kafka -.->|consumo| cat
```

El Gateway no valida el token. La ruta es `ANY /{proxy+}` hacia `http://184.196.102.98:8080/{proxy}`. El BFF, en el puerto 8080, revisa el JWT y el claim `roles`.

Figura 3. Vista de despliegue. Región `us-east-1`. Las Elastic IP sirven para SSH y para que el Gateway llegue al BFF. Kafka y RabbitMQ, desde las aplicaciones, usan la IP privada.

| Pieza | Dónde | Protocolo y dirección | Dueño del dato |
| --- | --- | --- | --- |
| React | PC del equipo, `localhost:3000` | HTTPS hacia Entra ID y hacia el Gateway | — |
| API Gateway `mesatech-ep3-api` | AWS, id `v2khybjs2j` | HTTPS de entrada. HTTP de salida al BFF | — |
| BFF y `ms-catalogo` | EC2 A `172.31.17.69`, EIP `184.196.102.98` | BFF 8080. Catálogo 8082. SQL 5432 a su RDS | Nicolás, RDS Catálogo |
| `ms-solicitudes` | EC2 B `172.31.23.125`, EIP `3.221.105.184` | HTTP 8081 solo desde el security group de A | Skarlett, RDS Solicitudes |
| RabbitMQ 4.2 | EC2 C `172.31.18.133`, EIP `32.199.222.166` | AMQP 5672 desde A y B. Consola 15672 | Ari. No guarda el negocio |
| Kafka `apache/kafka:3.8.0` | EC2 D `172.31.19.10`, EIP `52.207.167.121` | TCP 9092 desde A y B | Ari. No guarda el negocio |
| RDS `mesatech-ep2-catalogo` | `us-east-1d`, no pública | PostgreSQL 5432 solo desde A | Nicolás |
| RDS `mesatech-ep2-solicitudes` | `us-east-1d`, no pública | PostgreSQL 5432 solo desde B | Skarlett |

El detalle de instancias y security groups está en `../EP3/EP3 Entrega/Ari/Inventario_AWS_EP3.md`. Las bases sin acceso público están en `../EP3/EP3 Entrega/Ari/Evidencias/RDS-Catalogo.png` y `../EP3/EP3 Entrega/Ari/Evidencias/RDS-Solicitudes.png`.

## 4. Comportamiento del sistema

Figura 4. Operación autenticada. Crear la solicitud 3. La persona no espera al consumidor de Kafka.

```mermaid
sequenceDiagram
  actor Persona
  participant React
  participant GW as API Gateway
  participant BFF
  participant MS as ms-solicitudes
  participant RDS as RDS Solicitudes
  Persona->>React: alta con sesión de administrador
  React->>GW: POST /v1/solicitudes
  GW->>BFF: reenvía, sin validar el JWT
  BFF->>BFF: token y rol
  BFF->>MS: POST
  MS->>RDS: guarda folio 0003 en CREADA
  MS-->>Persona: respuesta inmediata
```

Si no hay token, el BFF responde 401. Si el rol no alcanza para esa ruta, responde 403. El microservicio no repite esa regla.

Figura 5. Evento `solicitud.creada` de la solicitud 3. La confirmación del offset ocurre después de guardar.

```mermaid
sequenceDiagram
  participant MS as ms-solicitudes
  participant K as Kafka
  participant RDS as RDS Solicitudes
  MS->>K: key solicitud-3, partición 0, offset 58
  Note over K: Si el listener está detenido, el mensaje sigue en el tópico y el lag sube
  K->>MS: onSolicitudCreada
  MS->>MS: valida el JSON y la regla de nivel
  MS->>RDS: inserta seguimiento_solicitud PREFERENTE
  MS->>K: ack del offset
```

Qué ve la persona si hay retraso: el alta ya está en pantalla. El seguimiento todavía no está en `seguimiento_solicitud`. Si el JSON es inválido, no hay fila de seguimiento y el mensaje queda en `mesatech.dlq.eventos`. Si la base falla, no hay ack y Kafka vuelve a entregar el mensaje.

La copia de la categoría es el otro evento, por RabbitMQ. Catálogo publica `categoria.creada` en `catalogo.exchange`. La etiqueta calza con `solicitudes.catalogo.queue`. Solicitudes guarda el mismo id y recién entonces confirma. Si el consumidor de esa cola está detenido, el aviso espera. Si el broker está caído al crear, la categoría queda solo en Catálogo.

## 5. Datos y contratos de integración

Cada microservicio escribe solo en su RDS.

| Servicio | Tabla | Cuándo | Clave que hay que poder nombrar |
| --- | --- | --- | --- |
| Solicitudes | `solicitudes` | En el POST, antes de Kafka | id de la solicitud. La 3 es el folio 0003 |
| Solicitudes | `categorias_locales` | Al consumir `categoria.creada` | `categoria_id`. La copia del 2 de diciembre es el id 7 |
| Solicitudes | `seguimiento_solicitud` | Al consumir `mesatech.solicitud.creada` | `event_id` único, `solicitud_id`, `evento_key` |
| Solicitudes | `historial_estado_solicitud` | Al consumir `mesatech.solicitud.estado` | `event_id` único, `estado_anterior`, `estado_nuevo` |
| Catálogo | categoría y prioridad | En la petición en línea | id de la categoría, id de la prioridad |
| Catálogo | `auditoria_prioridad` | Al consumir `mesatech.catalogo.prioridad` | `event_id`. El 11 de diciembre, prioridad 3, `Alta` → `Alta opcional`, `REVISION_SUSTANTIVA`, `2b2571d9-d164-4b7c-8272-2e7c951394ba`. La prueba del 2 de diciembre fue local y no dejó fila |

RabbitMQ. Exchange `catalogo.exchange`, direct y durable. Routing key `categoria.creada`. Cola `solicitudes.catalogo.queue`. Vhost `mesatech`. Un usuario publica y otro lee. La captura del binding es `../EP3/EP3 Entrega/Ari/Evidencias/Bindings-RabbitMQ.png`.

Kafka. Un broker, tres particiones, replicación 1. La key va aparte del JSON: `solicitud-{id}` o `prioridad-{id}`. La misma key cae en la misma partición.

| Tópico | Grupo | Quién publica | Quién lee | Regla al guardar |
| --- | --- | --- | --- | --- |
| `mesatech.solicitud.creada` | `mesatech-solicitudes-kafka` | `ms-solicitudes` | el mismo servicio | Nivel 4 o 5: `PREFERENTE`. Nivel 1 a 3: `NORMAL` |
| `mesatech.solicitud.estado` | `mesatech-solicitudes-kafka` | `ms-solicitudes` | el mismo servicio | `RESUELTA` o `CERRADA`: sale de atención. Otro estado válido: sigue |
| `mesatech.catalogo.prioridad` | `mesatech-catalogo-kafka` | `ms-catalogo` | el mismo servicio | Si el nombre ya normalizado no cambia, es corrección de formato. Si cambia, es revisión |
| `mesatech.dlq.eventos` | — | el consumidor que rechaza | consulta de operación | El inválido no se reencola |

Figura 6. JSON anonimizado de `solicitud.creada`, el del contrato. El de la solicitud 3 usa la misma forma: `solicitudId` 3, `prioridadNivel` 4, `prioridadNombre` Alta.

```json
{
  "eventId": "a3f2c8e1-9b4d-4c7a-8f1e-2d6b5a4c3e2f",
  "tipoEvento": "solicitud.creada",
  "fechaEvento": "2026-11-24T21:10:00Z",
  "solicitudId": 1001,
  "titulo": "Incidente red sucursal Oriente",
  "prioridadNombre": "URGENTE",
  "prioridadNivel": 5,
  "categoriaNombre": "Infraestructura"
}
```

El inválido de ese tópico trae `prioridadNivel` 9. No pasa `@Min(1)` `@Max(5)`. El de estado inválido trae un `estadoNuevo` que no existe. El de prioridad inválido trae `nombreNuevo` vacío. Los seis archivos están en `../EP3/EP3 Entrega/Giannina/contratos-json/`.

Al recibir el evento, el consumidor valida el DTO. Si falla la validación, confirma el offset y publica en la cola de rechazados, porque leer el mismo JSON otra vez daría el mismo error. Si el `eventId` ya está guardado, no inserta otra fila y sí confirma, para no dejar la partición trabada. Si la base falla, no confirma.

## 6. Decisiones, seguridad y operación

| Decisión | Beneficio | Costo |
| --- | --- | --- |
| Cuatro EC2 y dos RDS | Un servicio puede detenerse sin apagar al otro | Hay que operar cuatro máquinas y dos bases |
| RabbitMQ para la categoría y Kafka para el seguimiento | La persona no espera la copia ni el seguimiento | Hay dos brokers y dos formas de confirmar |
| Ack manual después de guardar | La fila no se pierde si la base falla | Si se confirma antes, el evento se pierde |
| Un solo broker, replicación 1 | Alcanza para el laboratorio | No hay otra copia del mensaje |
| Gateway sin JWT Authorizer | Una sola ruta `ANY /{proxy+}` y el rol vive en el BFF | Un 401 visto en el Gateway lo produce el BFF, no la consola del Gateway |
| Sin outbox | El flujo cabe en la defensa | Si RabbitMQ cae al crear, la categoría queda solo en Catálogo |

El acceso por rol lo decide el BFF con el claim `roles`. Cliente, operador y administrador pueden crear una solicitud y ver las suyas en v1 y en v2. La bandeja `GET /v1/solicitudes` y el cambio de estado exigen operador o administrador. Crear o editar una categoría exige administrador. Sin token, 401. Sin el rol, 403.

Las credenciales no están en Git. Viven en `.env` de la EC2 y en el canal del equipo. Las RDS no son públicas. El 5432 de cada base acepta solo el security group de su EC2. Kafka y RabbitMQ no se anuncian con la Elastic IP.

Para reconstruir un evento se busca el `eventId` en `operacion.jsonl`. La solicitud 3 dejó esta línea el 2 de diciembre a las 18:35:57 UTC, en la EC2 B:

```json
{"timestampUtc":"2026-12-02T18:35:57.607520825Z","nivel":"INFO","servicio":"ms-solicitudes","grupo":"mesatech-solicitudes-kafka","topico":"mesatech.solicitud.creada","particion":0,"offset":58,"key":"solicitud-3","eventId":"d76e10d5-6344-4593-95bb-666ddc5ba99a","resultado":"PRODUCTOR_ENVIADO_ACK"}
```

La fila de `seguimiento_solicitud` repite partición 0, offset 58, key `solicitud-3`, nivel 4 y `PREFERENTE`. El texto está en `../EP3/EP3 Entrega/Skarlett/Evidencias/2026-12-02/PRUEBAS-EP3-RESULTADOS.md`. La foto de esa línea está en `../EP3/EP3 Entrega/Skarlett/Evidencias/2026-12-10/capturas/SKA3-LOG-solicitud-3.png`: `zgrep` de `operacion.jsonl` en la EC2 B, 10 de diciembre de 2026.

El lag se midió el 29 de noviembre sobre `mesatech.solicitud.creada`, grupo `mesatech-solicitudes-kafka`, 90 mensajes. Con el consumidor detenido había trabajo pendiente. Al volver, concurrencia 3 llegó a lag 0 a las 23:29:40, unos 3 segundos, y concurrencia 1 a las 23:32:02, unos 4 segundos. El otro tópico de Solicitudes quedó en lag 0 porque el lote se publicó solo en el de alta. Los archivos son `lag-conc3-while-stopped.txt`, `lag-conc3-recovery.txt`, `lag-conc1-while-stopped.txt` y `lag-conc1-recovery.txt` en `../EP3/EP3 Entrega/Skarlett/Evidencias/2026-11-29/`.

## 7. Pruebas y evidencias

| Caso | Esperado | Obtenido | Cómo se cruza | Evidencia |
| --- | --- | --- | --- | --- |
| Alta autorizada de la solicitud 3 | HTTP de creación y fila `CREADA` | Folio 0003, título «Captura SKA3-02», prioridad Alta | `solicitud_id` 3 | `../EP3/EP3 Entrega/Skarlett/Evidencias/2026-12-02/capturas/SKA3-02-solicitud-creada.png` |
| Bandeja con administrador | 200 y la solicitud visible | Bandeja v1 en la misma sesión | folio 0003 | `../EP3/EP3 Entrega/Skarlett/Evidencias/2026-12-02/capturas/SKA3-03-bandeja-v1-con-token.png` |
| Versión 2 | El JSON trae `version` v2 y la solicitud | 10 de diciembre, `localhost:3000`, usuario administrador, incluye `EP3-captura-SKA3` | folio de esa categoría | `../EP3/EP3 Entrega/Skarlett/Evidencias/2026-12-10/capturas/SKA3-V2-solicitudes.png` |
| Cliente en la bandeja | 403 | Rol `cliente`, `GET /v1/solicitudes` | — | `../EP3/EP3 Entrega/Skarlett/Evidencias/2026-12-10/capturas/SKA3-403-cliente.png` |
| Operador en el catálogo | 403 | Rol `operador`, `POST /v1/catalogo/categorias` | — | `../EP3/EP3 Entrega/Skarlett/Evidencias/2026-12-10/capturas/SKA3-403-operador.png` |
| Prioridad renombrada en la RDS | Fila en `auditoria_prioridad` | Prioridad 3, `Alta` → `Alta opcional`, `REVISION_SUSTANTIVA`. Una sola fila: la del 2 de diciembre no está | `event_id` `2b2571d9-d164-4b7c-8272-2e7c951394ba`, `fecha_registro` 2026-12-11 03:24:51 UTC | `Evidencias/ARI-ET-auditoria-prioridad-2026-12-11.png` |
| Acceso sin token | 401 | 1 de diciembre, 13:15, invoke URL `/v1/solicitudes` | — | `../EP3/EP3 Entrega/Giannina/Evidencias/NIN-EP3-02-401-sin-token.jpg` |
| Acceso con administrador | 200 | 1 de diciembre, 13:28, la misma URL | — | `../EP3/EP3 Entrega/Giannina/Evidencias/NIN-EP3-03-200-con-token.jpg` |
| Evento válido persistido | Fila de seguimiento con el mismo offset | Nivel 4, `PREFERENTE`, partición 0, offset 58 | `eventId` `d76e10d5-6344-4593-95bb-666ddc5ba99a` | `../EP3/EP3 Entrega/Skarlett/Evidencias/2026-12-10/capturas/SKA3-LOG-solicitud-3.png` |
| Cambio de estado | Misma key, offsets crecientes, y salida de atención al resolver | Offsets 2, 3 y 4. En `RESUELTA`, `en_atencion` falso | key `solicitud-3` | `SKA3-11-en-proceso.png` y `SKA3-11-resuelta.png` |
| Mensaje inválido | Rechazo sin fila de negocio y mensaje en la DLQ | Nivel 9 y estado `FINALIZADA`, dos mensajes en la partición 1 | keys de la corrida del 29 de noviembre | `../EP3/EP3 Entrega/Skarlett/Evidencias/2026-11-29/dlq-mesatech.dlq.eventos.txt` |
| Consumo diferido | Con el consumidor detenido el lag sube y al volver vuelve a 0 | 90 mensajes, lag 0 en unos 3 s con 3 lectores y unos 4 s con 1 | grupo `mesatech-solicitudes-kafka` | `lag-conc3-*.txt` y `lag-conc1-*.txt` |
| Tópico de rechazados con 3 particiones | `PartitionCount: 3` | 4 de diciembre, EC2 D, particiones 0, 1 y 2 | — | `Evidencias/ARI-ET-kafka-describe-2026-12-04.png` |
| Broker y consola de Kafka | Contenedores en marcha | 10 de diciembre, EC2 D, `apache/kafka:3.8.0` en 9092 y `kafka-ui` en 8088 | — | `../EP3/EP3 Entrega/Ari/Evidencias/ARI-kafka-docker-ps-2026-12-10.png` |
| Categoría copiada | Mismo id en Solicitudes | Id 7, `EP3-captura-SKA3` | `event_id` `0fec4571-2fb5-4e65-a893-2d27d3412e5e` | `SKA3-01-categoria-catalogo.png` y la tabla de `categorias_locales` |

La versión 2, el 403 del cliente y el 403 del operador quedaron el 10 de diciembre de 2026, en `../EP3/EP3 Entrega/Skarlett/Evidencias/2026-12-10/capturas/`. El 11 de diciembre, en la EC2 A, el renombre de la prioridad 3 escribió la única fila de `auditoria_prioridad`: `Alta` pasó a `Alta opcional`, tipo `REVISION_SUSTANTIVA`, a las 03:24:51 UTC. La captura es `Evidencias/ARI-ET-auditoria-prioridad-2026-12-11.png`. La prueba del 2 de diciembre sigue siendo local y no está en esa tabla.

## 8. Conclusiones y anexos

El objetivo se cumplió en el caso elegido. La solicitud 3 se creó en línea, la categoría llegó por RabbitMQ y el seguimiento quedó en Kafka con la misma key, la misma partición y el mismo offset en el log y en la RDS.

Limitaciones. Kafka tiene un solo broker y replicación 1. No hay outbox: si RabbitMQ cae al crear la categoría, la fila no se republica sola. El BFF y Catálogo en la EC2 A no tienen systemd. La prueba de prioridad del 2 de diciembre fue local. La fila de la RDS es la del 11 de diciembre.

Qué mejoraríamos. Un segundo broker.

### Anexo A. Cómo reproducir la demostración

1. Prender el laboratorio. RabbitMQ, Kafka y Solicitudes vuelven solos. En la EC2 A, Catálogo primero (`~/apps/start-ms-catalogo.sh`) y después el BFF. El 4 de diciembre el BFF respondió 200 en `http://127.0.0.1:8080/public/hola` y el Gateway respondió 401 sin token en `https://v2khybjs2j.execute-api.us-east-1.amazonaws.com/v1/solicitudes`.
2. React en el PC, con la invoke URL del Gateway, sesión de administrador.
3. Crear una categoría y esperar a que aparezca en el formulario. Crear la solicitud y anotar el folio. La key es `solicitud-{id}`.
4. En la EC2 B, leer `/home/ubuntu/apps/logs/operacion.jsonl` y buscar `PRODUCTOR_ENVIADO_ACK` de esa key.
5. En la EC2 D, abrir el mismo offset en `mesatech.solicitud.creada`. La UI está en el puerto 8088. La imagen del broker es `apache/kafka:3.8.0`. El 10 de diciembre `docker ps` mostró esos dos contenedores en marcha: `../EP3/EP3 Entrega/Ari/Evidencias/ARI-kafka-docker-ps-2026-12-10.png`.
6. En la RDS de Solicitudes, mostrar la fila de `seguimiento_solicitud` con esa key y ese offset.

El orden completo, sin secretos, está en `../EP3/EP3 Entrega/Giannina/INSTRUCCIONES-ARRANQUE-EP3.md`. Las direcciones están en `../EP3/EP3 Entrega/Ari/Inventario_AWS_EP3.md`.

### Anexo B. Figuras y referencias

| Figura | Qué demuestra |
| --- | --- |
| 1 | Quién puede hacer cada caso |
| 2 | Llamadas que esperan respuesta y eventos que no |
| 3 | Dónde está cada pieza y de quién es cada RDS |
| 4 | El alta autenticada hasta la respuesta |
| 5 | El evento hasta la fila y el ack |
| 6 | La forma del JSON, sin datos de una persona real |

Referencias del propio repositorio: `../EP3/EP3 Entrega/Giannina/Contrato-eventos-EP3.md`, `../EP3/EP3 Entrega/Ari/defensa/DEFENSA-ARI.md`, `../EP3/EP3 Entrega/Skarlett/defensa/DEFENSA-SKARLETT.md`, `../EP3/EP3 Entrega/Skarlett/Evidencias/2026-12-02/PRUEBAS-EP3-RESULTADOS.md`, `../EP3/EP3 Entrega/Skarlett/Evidencias/2026-11-29/operacion.jsonl`.

Este informe no incluye contraseñas, tokens ni datos personales.
