package cl.duoc.mesatech.catalogo.cucumber;

import cl.duoc.mesatech.catalogo.bdd.Nic3EscenarioContext;
import io.cucumber.spring.ScenarioScope;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.EmbeddedKafkaKraftBroker;

@Configuration
public class Nic3KafkaTestConfig {

    @Bean
    static EmbeddedKafkaBroker embeddedKafkaBroker() {
        return new EmbeddedKafkaKraftBroker(3, 1, "mesatech.catalogo.prioridad");
    }

    @Bean
    @ScenarioScope
    Nic3EscenarioContext nic3EscenarioContext() {
        return new Nic3EscenarioContext();
    }
}