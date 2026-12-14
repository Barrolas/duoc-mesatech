@NIC3 @ep3
Feature: Eventos Kafka prioridad en ms-catalogo

  Como integrante Nico
  Quiero cumplir la pauta EP3 NIC3-K01 a NIC3-K06
  Para evidenciar productor, consumidor, validación y continuidad Rabbit EP2

  @NIC3-K03
  Scenario: JSON inválido Giannina no escribe auditoría
    Given el archivo de contrato "prioridad-invalido.json"
    When el consumidor catálogo procesa el mensaje con key "prioridad-2"
    Then no se invoca persistencia de auditoría
    And se confirma el offset manualmente

  @NIC3-K04
  Scenario: JSON válido Giannina persiste auditoría
    Given el archivo de contrato "prioridad-valido.json"
    When el consumidor catálogo procesa el mensaje con key "prioridad-2"
    Then se registra auditoría en base de datos
    And el ack ocurre después del guardado

  @NIC3-K05
  Scenario: Crear categoría sigue publicando en Rabbit EP2
    When se publica evento categoria.creada para la categoría 7
    Then el mensaje usa exchange "catalogo.exchange" y routing "categoria.creada"

  @NIC3-K02
  Scenario: Actualizar prioridad publica en Kafka con key prioridad-id
    Given una prioridad existente con id 2 y nombre "Alta"
    When se actualiza el nombre a "Crítica operacional" y nivel 4
    Then el productor envía al tópico "mesatech.catalogo.prioridad" con key "prioridad-2"

  @NIC3-K06
  Scenario: Misma key usa la misma partición y offsets consecutivos
    Given un broker Kafka con el tópico "mesatech.catalogo.prioridad" y 3 particiones
    When se publican dos mensajes con key "prioridad-2"
    Then ambos mensajes quedan en la misma partición
    And el segundo offset es el siguiente al primero

  @NIC3-K01 @kafka-local
  Scenario: Tópico prioridad tiene tres particiones en broker local
    Given Kafka local en Docker con tópico "mesatech.catalogo.prioridad"
    Then el tópico reporta 3 particiones

  @NIC3-K02 @selenium @opcional
  Scenario: Captura UI de edición de prioridad
    Given que NIC3_SELENIUM está habilitado y el frontend está en ejecución
    When abro el panel de catálogo en el navegador
    Then guardo captura de pantalla en evidencias NIC3