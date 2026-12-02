package cl.duoc.mesatech.catalogo.kafka;

import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.util.Map;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * NIC3-K06 — misma key {@code prioridad-2} → misma partición (EmbeddedKafka, 3 particiones).
 */
@SpringJUnitConfig
@EmbeddedKafka(
        topics = "mesatech.catalogo.prioridad",
        partitions = 3
)
class PrioridadKeyPartitionTest {

    @Autowired
    private EmbeddedKafkaBroker embeddedKafka;

    @Test
    void nic3K06_mismaKeyMismaParticion() throws Exception {
        String topic = "mesatech.catalogo.prioridad";
        String key = "prioridad-2";
        Map<String, Object> producerProps = KafkaTestUtils.producerProps(embeddedKafka);
        producerProps.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        producerProps.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        DefaultKafkaProducerFactory<String, String> factory = new DefaultKafkaProducerFactory<>(producerProps);
        try {
            KafkaTemplate<String, String> template = new KafkaTemplate<>(factory);

            SendResult<String, String> first = template.send(topic, key, "{\"evento\":1}").get(10, TimeUnit.SECONDS);
            SendResult<String, String> second = template.send(topic, key, "{\"evento\":2}").get(10, TimeUnit.SECONDS);

            RecordMetadata m1 = first.getRecordMetadata();
            RecordMetadata m2 = second.getRecordMetadata();

            assertEquals(m1.partition(), m2.partition(), "Dos envíos con la misma key deben usar la misma partición");
            assertEquals(m1.offset() + 1, m2.offset(), "Offsets consecutivos en la misma partición");
        } finally {
            factory.destroy();
        }
    }
}