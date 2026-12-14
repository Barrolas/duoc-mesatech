package cl.duoc.mesatech.catalogo.bdd;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.utils.KafkaTestUtils;

import java.util.Map;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class Nic3PartitionSteps {

    @Autowired
    private Nic3EscenarioContext context;

    @Autowired
    private EmbeddedKafkaBroker embeddedKafka;

    private String topic;
    private String key;

    @Given("un broker Kafka con el tópico {string} y 3 particiones")
    public void brokerConTopico(String nombreTopico) {
        this.topic = nombreTopico;
    }

    @When("se publican dos mensajes con key {string}")
    public void publicarDosMensajes(String messageKey) throws Exception {
        this.key = messageKey;
        Map<String, Object> producerProps = KafkaTestUtils.producerProps(embeddedKafka);
        producerProps.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        producerProps.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class);

        DefaultKafkaProducerFactory<String, String> factory = new DefaultKafkaProducerFactory<>(producerProps);
        try {
            KafkaTemplate<String, String> template = new KafkaTemplate<>(factory);
            SendResult<String, String> first = template.send(topic, key, "{\"n\":1}").get(10, TimeUnit.SECONDS);
            SendResult<String, String> second = template.send(topic, key, "{\"n\":2}").get(10, TimeUnit.SECONDS);
            context.setPrimeraParticion(first.getRecordMetadata().partition());
            context.setPrimerOffset(first.getRecordMetadata().offset());
            context.setSegundaParticion(second.getRecordMetadata().partition());
            context.setSegundoOffset(second.getRecordMetadata().offset());
        } finally {
            factory.destroy();
        }
    }

    @Then("ambos mensajes quedan en la misma partición")
    public void mismaParticion() {
        assertEquals(context.getPrimeraParticion(), context.getSegundaParticion());
    }

    @Then("el segundo offset es el siguiente al primero")
    public void offsetConsecutivo() {
        assertEquals(context.getPrimerOffset() + 1, context.getSegundoOffset());
    }
}