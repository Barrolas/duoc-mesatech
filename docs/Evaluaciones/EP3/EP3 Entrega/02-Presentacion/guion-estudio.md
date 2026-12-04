# Guión · EP3 MesaTech · video

Cloud Native I · DSY1107 · video antes del sábado 5 de diciembre, medianoche
Ari Araya · Nicolás Barra · Giannina Guerrero · Skarlett Tropan
Docente: Paulo Andrés Berríos Díaz

La cara se ve durante todo el video. Este texto es el mismo que aparece con la tecla **N** en `index.html`. Una frase por lámina, de memoria. Después de la 19 se corta a la aplicación.

| Bloque | Tiempo |
| --- | --- |
| Láminas 01 a 19 | 6 min 25 s |
| Funcionamiento y Kafka | 4 min |
| Total | unos 10 min 30 s |

## Quién habla

| Lámina | Sección | Quién | Tiempo |
| --- | --- | --- | --- |
| 01 | Portada | Giannina | 20 s |
| 02 | Cambio | Ari | 25 s |
| 03 | Arquitectura | Giannina | 25 s |
| 04 | Infraestructura | Ari | 20 s |
| 05 | RabbitMQ | Ari | 20 s |
| 06 | Red | Ari | 20 s |
| 07 | Mensajería | Ari | 20 s |
| 08 | Contrato | Giannina | 20 s |
| 09 | Confirmaciones | Nico | 25 s |
| 10 | Continuidad | Giannina | 20 s |
| 11 | Pruebas | Skarlett | 20 s |
| 12 | Diciembre | Skarlett | 15 s |
| 13 | Seguimiento | Nico | 20 s |
| 14 | Hechos | Giannina | 25 s |
| 15 | Lectura | Skarlett | 20 s |
| 16 | Atraso | Skarlett | 15 s |
| 17 | Estado | Nico | 15 s |
| 18 | Recorrido | Nico | 20 s |
| 19 | Cierre | Giannina | 20 s |
| — | Funcionamiento | Skarlett | 90 s |
| — | Log del productor | Skarlett | 40 s |
| — | Tópico | Ari | 50 s |
| — | Consumidor | Skarlett | 45 s |

Giannina: 01, 03, 08, 10, 14 y 19. Ari: 02, 04, 05, 06, 07 y el tópico. Nicolás: 09, 13, 17 y 18. Skarlett: 11, 12, 15, 16, la aplicación, el log y la base.

Antes de grabar: laboratorio prendido. En la EC2 A, BFF en 8080 y Catálogo en 8082 no vuelven solos. Kafka, Rabbit y Solicitudes sí.

## 01 · Portada

**Giannina** · 20 s

Somos MesaTech Cloud: Ari, Nicolás, Skarlett y yo. En esta entrega mostramos lo principal que aprendimos en Cloud Native: asegurar la entrada, desacoplar servicios y seguir eventos en tiempo real. Pasamos de llamadas directas entre servicios a un flujo con RabbitMQ, y sumamos Kafka para seguimiento. Después lo mostramos corriendo en el sistema.

## 02 · Cambio

**Ari** · 25 s

Cuando Catálogo crea una categoría, la guarda y publica `categoria.creada` sin quedar esperando a Solicitudes. Si Solicitudes está caído, el mensaje se queda en cola y se procesa cuando vuelva. Usamos exchange direct para enviar ese evento solo al servicio que corresponde. Así mantenemos el mismo id en ambos lados. Kafka acá cumple otro rol: seguimiento, no integración entre Catálogo y Solicitudes.

## 03 · Arquitectura

**Giannina** · 25 s

Acá se ven tres flujos. Primero, el de acceso: React, Entra ID, Gateway y BFF validando token y rol. Segundo, el de integración: RabbitMQ conecta Catálogo con Solicitudes sin depender de que ambos estén activos al mismo tiempo. Tercero, el de eventos: Kafka deja registro de lo que pasa para poder seguir cada cambio. Así cada capa cumple su función.

## 04 · Infraestructura

**Ari** · 20 s

Levantamos cuatro EC2 separadas: Catálogo, Solicitudes, RabbitMQ y Kafka. También usamos dos PostgreSQL en RDS, sin acceso público. Esta separación evita volver al acoplamiento de la EP1 y nos deja fallar por componente, no todo junto. Los servicios Java corren con OpenJDK 17.

## 05 · RabbitMQ

**Ari** · 20 s

RabbitMQ corre en un nodo con imagen `4.2-management`, hostname `mesatech-rabbitmq`. Para no perder mensajes al recrear el contenedor dejamos todo persistente: exchange durable, cola durable, mensaje persistente y volumen. Esa combinación fue clave para continuidad en las pruebas.

## 06 · Red

**Ari** · 20 s

En red aplicamos mínimo acceso. El puerto 5672 de Rabbit solo acepta Catálogo y Solicitudes. Consola y SSH quedan restringidos a una IP de administración. Cada RDS permite 5432 solo desde su instancia asociada. Desde fuera entramos por Elastic IP, y entre servicios usamos IP privada.

## 07 · Mensajería

**Ari** · 20 s

En mensajería, Catálogo publica en `catalogo.exchange`, tipo direct y durable. La routing key `categoria.creada` llega a `solicitudes.catalogo.queue`. Trabajamos en el vhost `mesatech` y separamos credenciales: un usuario publica y otro consume. Eso reduce riesgo y ordena permisos por rol técnico.

## 08 · Contrato

**Giannina** · 20 s

Aquí el punto es el contrato entre servicios. Catálogo y Solicitudes comparten un JSON versión 1.0, sin tocarse la base entre ellos. `eventId` marca cada envío y `categoriaId` mantiene la misma referencia en ambos lados. Si un mensaje se repite, se actualiza por `categoriaId` y no se duplica información. En Kafka ocupamos un contrato distinto, pensado para seguimiento.

## 09 · Confirmaciones

**Nico** · 25 s

Recibir un mensaje no basta; tiene que quedar persistido. En Catálogo usamos publisher confirms para saber si Rabbit recibió. En Solicitudes el ack es manual y se envía solo después de guardar en PostgreSQL. En Kafka, un JSON inválido se deriva a rechazados. Y si llega duplicado, mantenemos una sola fila.

## 10 · Continuidad

**Giannina** · 20 s

En seguridad aplicamos el flujo completo: React pide token en Entra ID, el Gateway lo reenvía y el BFF valida token y rol. Por eso podemos diferenciar bien un 401 de un 403. Con la ruta `ANY /{proxy+}` mantenemos la misma política de acceso para todas las operaciones y evitamos reglas sueltas por endpoint.

## 11 · Pruebas

**Skarlett** · 20 s

Tomamos tres pruebas que muestran el comportamiento esperado. Con Solicitudes detenido, el mensaje espera en cola. Cuando vuelve, guarda y recién confirma. Con RabbitMQ apagado, el alta responde 503 y no hay publicación silenciosa. El recorrido completo lo repetimos en vivo al final.

## 12 · Diciembre

**Skarlett** · 15 s

El 2 de diciembre validamos el flujo desde React: categoría creada, categoría replicada y solicitud registrada. Esa evidencia ya está guardada. En este video haremos una nueva corrida y seguiremos su `eventId` en log, tópico y base para comparar resultados.

## 13 · Seguimiento

**Nico** · 20 s

RabbitMQ sigue resolviendo integración operativa; Kafka lo usamos para seguimiento de eventos. Definimos tres tópicos con tres particiones y replicación 1. En el productor usamos `acks=all` para confirmar escritura en broker líder. En consumo, damos por cerrado solo cuando se guarda y luego se confirma.

## 14 · Hechos

**Giannina** · 25 s

En esta parte mostramos cómo definimos los eventos en Kafka. Tenemos tópicos separados por tipo de cambio, y la key nos permite mantener orden por solicitud o prioridad. Si una prioridad es 4 o más, queda como preferente; si pasa a RESUELTA o CERRADA, sale de atención. Los eventos inválidos no se guardan. Y cada caso lo seguimos con `eventId`, partición y offset hasta la fila final.

## 15 · Lectura

**Skarlett** · 20 s

`operacion.jsonl` nos deja trazabilidad completa: fecha, grupo, tópico, partición, offset, key, `eventId` y resultado. Si un `eventId` se repite, se ignora para evitar duplicidad. Si llega estado o nivel inválido, se deriva a `mesatech.dlq.eventos`. El siguiente evento válido de esa key sí continúa su flujo.

## 16 · Atraso

**Skarlett** · 15 s

Cargamos 90 mensajes en `mesatech.solicitud.creada`. Con tres consumidores tomó cerca de 3 segundos; con uno, cerca de 4. Lo que cambia es cómo se reparte el trabajo, más que la tasa base del broker. Si aparece lag en una partición, revisamos ese listener y las keys que concentra.

## 17 · Estado

**Nico** · 15 s

Operamos con un broker único y replicación 1, así que dejamos explícito ese límite. Si Rabbit cae durante el alta, la categoría queda local en Catálogo y no se reenvía sola. Además, en nuestra EC2 A, BFF y Catálogo no reinician automáticamente. Por eso la prueba final se hace en entorno levantado y controlado.

## 18 · Recorrido

**Nico** · 20 s

El recorrido completo es este: React envía el alta con token, Gateway deriva al BFF, Catálogo guarda y publica `categoria.creada`, y Solicitudes consume, persiste y confirma. En Kafka aplicamos la misma lógica: primero persistencia, después confirmación. Ahora lo mostramos paso a paso.

## 19 · Cierre

**Giannina** · 20 s

Como cierre, la idea es simple: dejamos una solución más ordenada y más robusta. La entrada queda segura con identidad, Catálogo y Solicitudes trabajan desacoplados, y con Kafka podemos seguir lo que pasa en cada solicitud. Ari armó infraestructura, Nicolás Catálogo, Skarlett Solicitudes y yo Gateway y contratos. Ahora pasamos a mostrarlo funcionando.

## Demo · funcionamiento

**Skarlett** · 90 s

Con la cámara en cuadro, en React y con rol Administrador creo una categoría y luego una solicitud asociada. El alta responde al instante. Digo el folio en voz alta porque será la key `solicitud-{id}` que seguiremos en los siguientes pasos.

## Demo · 3.1 Log al publicar

**Skarlett** · 40 s

En la EC2 B abro `operacion.jsonl` y ubico la línea nueva `PRODUCTOR_ENVIADO_ACK`. Ahí mostramos tópico `mesatech.solicitud.creada`, partición, offset, key y `eventId`. Ese `eventId` corresponde a la corrida actual, no a la evidencia anterior.

## Demo · 3.2 Tópico

**Ari** · 50 s

En la EC2 D, desde Kafka UI o consola, abrimos `mesatech.solicitud.creada` y validamos la misma key y el mismo offset del log. El broker activo es `172.31.19.10:9092`, con tres particiones y replicación 1.

## Demo · 3.3 Consumidor

**Skarlett** · 45 s

Vuelvo a la EC2 B y muestro la línea `CONSUMIDO_GUARDADO_…` del mismo `eventId`, o la nueva fila en `seguimiento_solicitud`. Con eso se ve que el ack del consumidor ocurre después del guardado. Cierro mostrando el folio en la bandeja.
