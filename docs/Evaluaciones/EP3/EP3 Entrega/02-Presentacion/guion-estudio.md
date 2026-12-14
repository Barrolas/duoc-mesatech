# Guión de estudio · EP3 MesaTech

Cloud Native I · DSY1107 · 2 de diciembre de 2026
Ari Araya · Nicolás Barra · Giannina Guerrero · Skarlett Tropan
Docente: Paulo Andrés Berríos Díaz

Este texto es el mismo que aparece con la tecla **N** en `index.html`. Léelo en voz alta, con el tiempo de la lámina.

## Quién habla, y por qué

| Lámina | Sección | Quién | Por qué le toca | Tiempo |
| --- | --- | --- | --- | --- |
| 01 | Portada | Giannina | Abre el relato y el informe | 30 s |
| 02 | Cambio | Ari | Separó las máquinas para que uno pueda detenerse | 50 s |
| 03 | Arquitectura | Giannina | Dibujó el despliegue | 50 s |
| 04 | Infraestructura | Ari | EC2, Elastic IP y las dos RDS | 55 s |
| 05 | RabbitMQ | Ari | Dejó el broker en disco | 45 s |
| 06 | Red | Ari | Security groups y puertos | 45 s |
| 07 | Mensajería | Ari | Exchange, cola y usuarios | 45 s |
| 08 | Contrato | Giannina | El JSON de la categoría y los seis de Kafka | 50 s |
| 09 | Confirmaciones | Nico | Publisher confirms en Catálogo; nombra el ack de Skarlett | 55 s |
| 10 | Continuidad | Giannina | Gateway, ruta y token en el BFF | 45 s |
| 11 | Pruebas | Skarlett | Corridas de la etapa anterior y el límite del 503 | 45 s |
| 12 | Diciembre | Skarlett | Recorrido desde React | 40 s |
| 13 | Seguimiento | Nico | Kafka de prioridad en Catálogo | 40 s |
| 14 | Hechos | Giannina | Contrato de los tres tópicos | 55 s |
| 15 | Lectura | Skarlett | Log de Solicitudes y la cola de rechazados | 50 s |
| 16 | Atraso | Skarlett | Medición de lag | 40 s |
| 17 | Estado | Nico | Lo que su prueba de prioridad muestra, y lo que no | 45 s |
| 18 | Recorrido | Nico | Catálogo guarda y publica categoria.creada | 60 s |
| 19 | Cierre | Giannina | Cierra con las tres frases del informe | 30 s |

Tus láminas, Giannina: 01, 03, 08, 10, 14 y 19.
Ari: 02, 04, 05, 06 y 07. Nicolás: 09, 13, 17 y 18. Skarlett: 11, 12, 15 y 16.

## 01 · Portada

**Giannina** · 30 s

Buenas noches. Somos MesaTech Cloud: Ari, Nicolás, Skarlett y yo. El caso sigue igual: alguien pide soporte y el operador tiene que saber qué atender primero. Lo que cambió es dónde queda escrito. En la EP1, Solicitudes se quedaba esperando a Catálogo. En la EP2, Catálogo publica y sigue. Ese mensaje lo mantenemos. Kafka entra para el seguimiento. La persona igual recibe su respuesta en el momento.

*Si preguntan.* Desde las 20:00: «buenas noches». No ofrecer demo en vivo. Si preguntan por el portal: el trámite del usuario sigue igual. La pregunta de la EP3 es el seguimiento con Kafka. RabbitMQ no se apaga.

## 02 · Cambio

**Ari** · 50 s

Para poder separarlos, Catálogo dejó de esperar la respuesta. En la EP1, Solicitudes pedía la categoría por API y las dos bases estaban en el mismo Postgres. Si uno se caía, el otro no podía seguir. Ahora Catálogo guarda la categoría, publica categoria.creada y sigue. Si Solicitudes está detenido, el mensaje se queda en la cola. El exchange es direct porque el aviso es solo para Solicitudes. La copia llega un poco después, con el mismo id. En P2 fue Redes-EP2-AWS. Kafka no reemplaza ese viaje.

*Si preguntan.* Consistencia eventual: las bases quedan iguales después de un breve tiempo, no en el mismo instante. Fanout copiaría el mensaje a varias colas. Aquí hay un solo consumidor. Si preguntan por qué no seguir con la API: los dos servicios tenían que estar disponibles al mismo tiempo.

## 03 · Arquitectura

**Giannina** · 50 s

En el dibujo hay tres recorridos. El de la persona responde en el momento: React, Entra ID, el Gateway y el BFF. El BFF llama a Catálogo en el 8082 y a Solicitudes en el 8081. El de la categoría puede esperar: sale de la EC2 A, pasa por el exchange y la cola en la C, y llega a la B. Esa es la línea punteada. Kafka está abajo, al centro. Catálogo publica y lee prioridad. Solicitudes publica y lee sus dos tópicos. Kafka no lleva el dato de A hacia B. Cada uno escribe en su base. Ari cuenta por qué están separados.

*Si preguntan.* Las dos flechas salen del BFF: 8082 a Catálogo y 8081 a Solicitudes. Seguir la línea punteada. No leer IDs ni direcciones. El BFF está en la EC2 A, puerto 8080. El 1 de diciembre la invoke URL respondió 401 sin token y 200 con token. Las capturas P2 y P8 son de la EP2, cuando el BFF corría en el PC.

## 04 · Infraestructura

**Ari** · 55 s

El mensaje sirve si un servicio se puede detener y el otro sigue. En us-east-1 dejé tres EC2 t3.medium para Catálogo, Solicitudes y RabbitMQ, y en esta etapa sumé una cuarta para Kafka. Cada una tiene su security group. Hay dos RDS PostgreSQL, db.t3.micro, sin acceso público. Si compartieran base, aunque fuera con esquemas distintos, volveríamos a la EP1. Los JAR corren con OpenJDK 17. La captura es de cuando se crearon. El 28 de noviembre las dos bases ya figuraban sin acceso público.

*Si preguntan.* Las bases son mesatech_catalogo y mesatech_solicitudes. El usuario maestro está fuera del repositorio. No leer los IDs de instancia. Si preguntan si son públicas, el botón bajo la captura abre las dos consolas del 28 de noviembre.

## 05 · RabbitMQ

**Ari** · 45 s

Si el mensaje se pierde, Solicitudes no se entera de la categoría. Por eso la imagen queda fija en rabbitmq 4.2-management, un solo nodo, y el hostname es mesatech-rabbitmq: RabbitMQ guarda los datos según el nombre del nodo. El 5672 es el puerto de las aplicaciones. El 15672 es la consola. Para que la cola aguante al recrear el contenedor hacen falta las tres cosas juntas: exchange durable, cola durable y mensaje persistente, más el volumen. Si falta una, el mensaje se va. Eso lo vimos en P5.

*Si preguntan.* Las credenciales van en un .env en la EC2, fuera de git. Sin volumen, o con el mensaje solo en memoria, recrear el contenedor pierde la cola. No hay segundo nodo ni cookie de Erlang.

## 06 · Red

**Ari** · 45 s

Al poner el broker aparece un puerto que antes no teníamos. Lo abrimos solo para Catálogo y Solicitudes. El 5672 acepta a sus security groups. La consola y el SSH quedan en una IP, máscara /32. Cada base acepta el 5432 desde su propia EC2. El permiso apunta al security group, porque la dirección puede cambiar. Cada EC2 tiene Elastic IP para entrar desde afuera. Kafka y Rabbit, desde las aplicaciones, usan la IP privada. Cada aplicación entra con su usuario.

*Si preguntan.* /32 es una sola dirección. Las RDS no tienen acceso público. Los puertos 8081 y 8082 se abren solo desde el BFF, al desplegar.

## 07 · Mensajería

**Ari** · 45 s

Catálogo publica en un exchange. No tiene que saber el nombre de la cola. El nuestro se llama catalogo.exchange. Es direct y durable: la etiqueta categoria.creada tiene que coincidir completa, y ahí el mensaje cae en solicitudes.catalogo.queue. El exchange elige el destino. El mensaje lo guarda la cola. El vhost mesatech separa este proyecto del resto del broker. Hay un usuario para publicar y otro para leer, sin permiso de administrador. Si la etiqueta no calza, el mensaje vuelve a Catálogo.

*Si preguntan.* Direct es coincidencia exacta de la etiqueta. Fanout la ignoraría y copiaría el mensaje a todas las colas. Durable es la definición del exchange y de la cola. El mensaje, además, va persistente. En la EC2 B el consumidor corre con RABBITMQ_DECLARE igual a false. Si preguntan si el enlace sigue en la máquina, el botón abre la terminal de la EC2 C.

## 08 · Contrato

**Giannina** · 50 s

Catálogo y Solicitudes se compilan aparte, así que lo único que comparten es este JSON, versión 1.0. En la tabla hay cinco campos. eventId es este envío. tipoEvento es categoria.creada. fechaEvento va en UTC. categoriaId es el mismo número en las dos bases. nombre es lo que ve el técnico. El mensaje puede llegar dos veces: Solicitudes actualiza la fila por categoriaId. Si falta un campo, lo rechaza. En P2, el id 1 y Redes-EP2-AWS quedaron iguales. Esto es el aviso de la categoría, por RabbitMQ. El acuerdo de Kafka lo vemos en hechos: tres tópicos, un JSON válido y uno inválido.

*Si preguntan.* Contrato versión 1.0. La actualización es por categoriaId, no por eventId. Renombrar un campo obliga a subir la versión y a cambiar los dos servicios. Los seis JSON de Kafka están en la lámina de hechos.

## 09 · Confirmaciones

**Nico** · 55 s

Recibir el mensaje no es lo mismo que haberlo guardado. Hay dos confirmaciones, y cada una cubre un tramo. En Catálogo usamos publisher confirms: RabbitMQ avisa si recibió el mensaje. Si la etiqueta no tiene cola, lo devuelve. Eso es returned. En Solicitudes, Skarlett dejó la confirmación a mano, y solo después de guardar la copia en PostgreSQL. Si se confirma antes y la base falla, la categoría se pierde. Si el JSON está mal, no se reencola, porque leerlo de nuevo da el mismo error. En Rabbit ese inválido no se archiva. En Kafka, Solicitudes sí lo deja en la cola de rechazados. Si falla el guardado, el mensaje vuelve a la cola. Si llega dos veces, queda una sola fila.

*Si preguntan.* Confirm significa que el broker recibió el mensaje. Ack significa que la copia ya está en PostgreSQL. Sin outbox: en P7, con el broker caído, Catálogo responde 503 y la fila queda solo en su base.

## 10 · Continuidad

**Giannina** · 45 s

La petición de la persona sigue en línea. React pide el token a Entra ID, el Gateway lo reenvía y el BFF revisa token y rol. Sin token, el BFF responde 401. Sin el rol, 403. v1 y v2 siguen las dos. Las categorías del formulario salen de la copia local, por GET /v1/solicitudes/categorias. La ruta publicada es ANY /{proxy+}. El 1 de diciembre, sin token, la invoke URL respondió 401 a las 13:15. Con token de Administrador, 200 a las 13:28. El token lo revisa el BFF.

*Si preguntan.* 401 es falta de identidad. 403 es que el rol no alcanza. 409 es una transición no permitida. El 401 lo produce el BFF. El Gateway no valida el token. Las capturas del 4 de noviembre tenían el BFF en el PC. Clic en la captura: el 401, el 200 con token, la ruta del Gateway y el CORS.

## 11 · Pruebas

**Skarlett** · 45 s

Estas pruebas las corrimos en AWS el 4 de noviembre. Para hoy alcanzan tres. P3: con Solicitudes detenido, el mensaje espera en la cola. P4: al volver, guarda la copia y recién ahí confirma. P7: con RabbitMQ apagado, el alta responde 503. La categoría queda en Catálogo y no se publica sola después. Las otras cinco están en la lámina. Un clic abre la captura.

*Si preguntan.* P7 es el caso para la defensa: 503, fila solo en Catálogo, sin outbox. P2 y P8 son de la etapa anterior, con el BFF en el PC. El 1 de diciembre el BFF ya estaba en la EC2 A. Clic en cualquier tarjeta abre la captura; si hay más de una, la flecha pasa a la siguiente.

## 12 · Diciembre

**Skarlett** · 40 s

El 2 de diciembre lo hicimos desde React, con rol Administrador, como lo haría la persona. Creamos la categoría EP3-captura-SKA3. Al crear la solicitud, esa categoría ya estaba en la lista: la copia por RabbitMQ había llegado. Quedó CREADA, con esa categoría y prioridad Alta. La bandeja que guardamos es la versión 1. La versión 2 quedó el 10 de diciembre: el JSON en localhost:3000 lista esa solicitud. Esta pantalla muestra la solicitud. El log de la EC2 B muestra el ACK: solicitud-3, partición 0, offset 58, nivel 4, preferente.

*Si preguntan.* Si preguntan por v2: la captura del 10 de diciembre es el JSON con version v2 y la solicitud EP3-captura-SKA3. Si preguntan por el evento: la foto del log es el zgrep de operacion.jsonl en la EC2 B. El cliente responde 403 en /v1/solicitudes y el operador responde 403 en /v1/catalogo/categorias. El botón abre el log, la v2, los 403, EN_PROCESO y RESUELTA.

## 13 · Seguimiento

**Nico** · 40 s

Lo de Rabbit sigue. Kafka es otra cosa, y en Catálogo me tocó la prioridad. La petición de la persona sigue en línea. RabbitMQ sigue llevando la categoría de Catálogo a Solicitudes. Cada servicio publica lo que le pasa a sus datos y después lo lee para guardarlo en su base. Son tres tópicos, de tres particiones, con factor de replicación 1. acks=all avisa que el líder escribió el mensaje. Con un solo broker no hay otra copia. La fila queda cuando el consumidor confirma, después de guardar.

*Si preguntan.* Si preguntan quién valida el token: el BFF, no el Gateway. Kafka y Rabbit usan la IP privada. acks=all no es la fila en RDS.

## 14 · Hechos

**Giannina** · 55 s

Acá está el acuerdo de Kafka. Tres tópicos, y cada uno tiene un JSON que pasa y otro que no. La key va aparte del JSON: junta lo de la misma solicitud, o de la misma prioridad. En la primera tarjeta, nivel 4 o 5 es preferente y del 1 al 3 es normal. En la segunda, RESUELTA o CERRADA sale de atención, y otro estado válido sigue. En la tercera, si el texto ya normalizado queda igual, es una corrección de formato. Si el texto cambia, es revisión. El inválido no escribe fila. El válido que viene después, con la misma key, sí. Para seguir un eventId lo buscamos en el log, vemos la key, la partición y el offset, y miramos la fila en la base de ese servicio.

*Si preguntan.* Grupos: mesatech-solicitudes-kafka y mesatech-catalogo-kafka. Tópicos: mesatech.solicitud.creada, mesatech.solicitud.estado y mesatech.catalogo.prioridad. Keys: solicitud-{id} y prioridad-{id}. Solicitudes archiva el inválido en mesatech.dlq.eventos. Catálogo lo confirma y lo descarta. Solicitudes ignora un eventId repetido. En Catálogo, cada evento válido de prioridad inserta una fila. Los seis JSON están en contratos-json.

## 15 · Lectura

**Skarlett** · 50 s

Si nos pasan un eventId, tenemos que poder decir qué pasó. El 29 de noviembre, en la EC2 B, operacion.jsonl dejó 188 líneas. La key 910001, partición 0, offset 0, quedó preferente, nivel 5. El offset 1 repite el eventId y se ignora: llegó dos veces y la fila es una. La key 910002 llegó con nivel 9 y se fue a la cola de rechazados. El offset siguiente, válido, sí se guardó. La key 910003 llegó con FINALIZADA, que no es un estado, y también se fue a esa cola. El válido siguiente pasó de EN_PROCESO a RESUELTA y salió de atención. Esos los publicamos para la prueba. No salieron del clic en React del 2 de diciembre.

*Si preguntan.* La cola es mesatech.dlq.eventos, dos mensajes, partición 1. El corte del final es el timeout de 8 segundos del consumidor de consola. 930001 cayó en la partición 2 y es atención normal.

## 16 · Atraso

**Skarlett** · 40 s

Publicamos 90 mensajes solo en mesatech.solicitud.creada. El tópico de estado quedó en lag 0. El atraso era de ese tópico. Con 3 lectores, una partición cada uno: 26, 37 y 27, unos 3 segundos. Con 1 lector, las tres juntas: 30, 34 y 26, unos 4 segundos. Antes de esa marca el lag ya iba en 41, así que 90 dividido por 3 segundos no es la tasa. Cambia el reparto. Si una partición se queda atrás, se mira ese listener y esas keys. 940010 quedó en la partición 2, offsets 0 y 1, en orden.

*Si preguntan.* 910001 en la partición 0, 910002 en la 1 y 930001 en la 2. 930001 es atención normal. Si una partición se queda atrás, se mira ese listener y esas keys. El botón de la frase final abre el cierre en lag 0 y, con la flecha, la asignación de particiones.

## 17 · Estado

**Nico** · 45 s

Al 2 de diciembre el camino en línea ya estaba. La solicitud 3, la del POST, quedó escrita: key solicitud-3, partición 0, offset 58, atención preferente. La foto de ese log está en la EC2 B, del 10 de diciembre. Las dos decisiones de prioridad no están en la RDS de Catálogo: esa prueba la corrí en local. En Rabbit, si el broker se cae al crear, la categoría queda en Catálogo y no se publica sola después. Kafka tiene un solo broker, factor de replicación 1. El BFF y Catálogo no vuelven solos si se apaga el laboratorio.

*Si preguntan.* Si preguntan por el informe: el Word dice lo mismo. El ACK está en la foto del log del 10 de diciembre. Si preguntan por el token: lo valida el BFF, no el Gateway. La prioridad local no reemplaza la fila en la RDS. El botón abre el describe local del tópico de prioridad: 3 particiones y replicación 1, en Docker, no en la EC2 D.

## 18 · Recorrido

**Nico** · 60 s

Si nos piden seguir el caso, los cuatro primeros pasos son una llamada y responden en el momento. Uno: React manda el alta con el token. Dos: el Gateway lo pasa al BFF. Tres: el BFF pide rol administrador y llama a Catálogo. Cuatro: Catálogo, el servicio que mantengo, guarda la fila y saca el id. Hasta ahí espera la persona. Cinco: publica categoria.creada en el exchange. Seis: la etiqueta calza y el JSON espera en la cola de Solicitudes. Si Solicitudes está detenido, el mensaje sigue ahí. Siete: Skarlett lo lee en Solicitudes. Ocho: guarda el mismo id y recién entonces confirma. Ahí RabbitMQ puede borrar el mensaje. En Kafka es igual: primero la fila, después la confirmación.

*Si preguntan.* Si el broker está caído, el paso 4 ocurre y el 5 no confirma: eso es P7. Si el consumidor está detenido, el mensaje espera en el paso 6: eso es P3 y P4.

## 19 · Cierre

**Giannina** · 30 s

Dejo tres cosas. Dejamos de esperar: Catálogo publica y sigue, y Solicitudes lee cuando puede. El seguimiento queda aparte: acks=all dice que el líder escribió, y la fila existe cuando el consumidor confirma. La petición de la persona sigue en línea. Ari armó las máquinas, Rabbit y Kafka. Nicolás mantiene Catálogo y la prioridad. Skarlett, Solicitudes, las pruebas y el log. Yo, el Gateway, el diagrama, los contratos y este relato. Quedamos atentos.

*Si preguntan.* Después de «preguntas», esperar en silencio. Si preguntan por lo abierto en Rabbit: la fila no se republica sola y no hay un segundo nodo. En Kafka, Solicitudes sí tiene cola de fallidos. El token lo valida el BFF.

## El informe y las láminas

El informe y las láminas 12 y 17 dicen lo mismo. La solicitud 3 quedó escrita: key `solicitud-3`, partición 0, offset 58, nivel 4, atención preferente. La foto de ese log está en `Skarlett/Evidencias/2026-12-10/capturas/SKA3-LOG-solicitud-3.png`.

Lo que sigue sin fila en la RDS de Catálogo son las dos decisiones de prioridad. Esa prueba la corrió Nicolás en local.
