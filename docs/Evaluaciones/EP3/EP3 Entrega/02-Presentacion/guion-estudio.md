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

Somos MesaTech Cloud: Ari, Nicolás, Skarlett y yo. Alguien pide soporte y el operador tiene que saber qué atender primero. En la EP1, Solicitudes esperaba a Catálogo. En la EP2, Catálogo publica y sigue. Kafka entra para el seguimiento. La persona recibe su respuesta en el momento. Después de las láminas lo hacemos en el sistema.

## 02 · Cambio

**Ari** · 25 s

Catálogo guarda la categoría, publica categoria.creada y sigue. Si Solicitudes está detenido, el mensaje espera en la cola. El exchange es direct: el aviso es solo para Solicitudes. La copia llega después, con el mismo id. Kafka no reemplaza ese viaje.

## 03 · Arquitectura

**Giannina** · 25 s

Hay tres recorridos. El de la persona es en línea: React, Entra ID, Gateway y BFF. El de la categoría puede esperar: de la EC2 A al exchange en la C y a Solicitudes en la B. Kafka está aparte. Cada servicio publica y lee sus tópicos y escribe en su base. Kafka no lleva el dato de A hacia B.

## 04 · Infraestructura

**Ari** · 20 s

Hay cuatro EC2: Catálogo, Solicitudes, RabbitMQ y Kafka. Dos RDS PostgreSQL, sin acceso público. Si compartieran base, volveríamos a la EP1. Los JAR corren con OpenJDK 17.

## 05 · RabbitMQ

**Ari** · 20 s

RabbitMQ es un nodo, imagen 4.2-management, hostname mesatech-rabbitmq. Para que el aviso sobreviva al recrear el contenedor hacen falta exchange durable, cola durable, mensaje persistente y el volumen.

## 06 · Red

**Ari** · 20 s

El 5672 solo acepta a Catálogo y Solicitudes. La consola y SSH quedan en una IP. Cada RDS acepta el 5432 solo desde su EC2. Desde afuera entramos por la Elastic IP. Kafka y Rabbit, entre las aplicaciones, usan la IP privada.

## 07 · Mensajería

**Ari** · 20 s

Catálogo publica en catalogo.exchange, direct y durable. La etiqueta categoria.creada cae en solicitudes.catalogo.queue. El vhost es mesatech. Hay un usuario para publicar y otro para leer.

## 08 · Contrato

**Giannina** · 20 s

Catálogo y Solicitudes solo comparten el JSON, versión 1.0. eventId es este envío. categoriaId es el mismo número en las dos bases. Si el mensaje llega dos veces, Solicitudes actualiza por categoriaId. El acuerdo de Kafka está en la lámina de hechos.

## 09 · Confirmaciones

**Nico** · 25 s

Recibir el mensaje no es haberlo guardado. En Catálogo, publisher confirms: RabbitMQ avisa si recibió el aviso. En Solicitudes, el ack es manual y va después de guardar en PostgreSQL. En Kafka, un JSON inválido va a la cola de rechazados. Si llega dos veces, queda una sola fila.

## 10 · Continuidad

**Giannina** · 20 s

React pide el token a Entra ID. El Gateway lo reenvía. El BFF revisa token y rol: 401 sin token, 403 sin el rol. La ruta es ANY /{proxy+}. El 1 de diciembre vimos 401 sin token y 200 con Administrador.

## 11 · Pruebas

**Skarlett** · 20 s

De la EP2 bastan tres pruebas. Con Solicitudes detenido, el mensaje espera. Al volver, guarda y recién ahí confirma. Con RabbitMQ apagado, el alta responde 503 y la categoría no se publica sola. El recorrido de hoy lo hacemos al final, en vivo.

## 12 · Diciembre

**Skarlett** · 15 s

El 2 de diciembre, desde React, la categoría llegó por RabbitMQ y con ella creamos la solicitud. Esa corrida ya está hecha. En el video creamos otra y seguimos el mismo eventId en el log, en el tópico y en la base.

## 13 · Seguimiento

**Nico** · 20 s

RabbitMQ sigue llevando la categoría. Kafka es el seguimiento. Tres tópicos, tres particiones, replicación 1. acks=all dice que el líder escribió. La fila existe cuando el consumidor confirma, después de guardar.

## 14 · Hechos

**Giannina** · 25 s

Tres tópicos: solicitud creada, solicitud estado y prioridad. La key junta lo de la misma solicitud o la misma prioridad. Nivel 4 o más es preferente. RESUELTA o CERRADA sale de atención. El inválido no escribe fila. Para seguir un eventId: log, key, partición, offset y la fila.

## 15 · Lectura

**Skarlett** · 20 s

operacion.jsonl deja fecha, grupo, tópico, partición, offset, key, eventId y resultado. Un eventId repetido se ignora. Un nivel o un estado inválido va a mesatech.dlq.eventos. El válido que sigue, con la misma key, sí se guarda.

## 16 · Atraso

**Skarlett** · 15 s

Noventa mensajes en mesatech.solicitud.creada. Con tres lectores, unos 3 segundos. Con uno, unos 4. Cambia el reparto, no la tasa. Si una partición se atrasa, se mira ese listener y esas keys.

## 17 · Estado

**Nico** · 15 s

Un solo broker, replicación 1. Si Rabbit se cae al crear, la fila queda en Catálogo y no se republica sola. El BFF y Catálogo en la EC2 A no vuelven solos. La prueba de hoy es una solicitud nueva, en AWS.

## 18 · Recorrido

**Nico** · 20 s

React manda el alta con el token. El Gateway lo pasa al BFF. Catálogo guarda y publica categoria.creada. Solicitudes lee, guarda el mismo id y recién entonces confirma. En Kafka es igual: primero la fila, después el ack. Eso lo vemos ahora.

## 19 · Cierre

**Giannina** · 20 s

Catálogo publica y sigue. Solicitudes lee cuando puede. La petición de la persona sigue en línea. Ari armó las máquinas. Nicolás, Catálogo. Skarlett, Solicitudes. Yo, el Gateway y los contratos. Pasamos al sistema.

## Demo · funcionamiento

**Skarlett** · 90 s

La cara sigue en cuadro. En React, con rol Administrador, creo una categoría y después una solicitud con esa categoría. El alta responde en el momento. Digo el folio en voz alta: es la key `solicitud-{id}` que vamos a buscar.

## Demo · 3.1 Log al publicar

**Skarlett** · 40 s

En la EC2 B abro `operacion.jsonl`. Leo la línea nueva: `PRODUCTOR_ENVIADO_ACK`, tópico `mesatech.solicitud.creada`, partición, offset, key y eventId. Ese eventId es el de esta solicitud, no el del 2 de diciembre.

## Demo · 3.2 Tópico

**Ari** · 50 s

En la EC2 D, Kafka UI o la consola del broker, abro `mesatech.solicitud.creada`. Muestro el mismo offset y la misma key. El broker es `172.31.19.10:9092`, tres particiones, replicación 1.

## Demo · 3.3 Consumidor

**Skarlett** · 45 s

Vuelvo a la EC2 B. Muestro la línea `CONSUMIDO_GUARDADO_…` del mismo eventId, o la fila nueva en `seguimiento_solicitud`. El ack del consumidor va después de guardar. Cierro con el folio en la bandeja.
