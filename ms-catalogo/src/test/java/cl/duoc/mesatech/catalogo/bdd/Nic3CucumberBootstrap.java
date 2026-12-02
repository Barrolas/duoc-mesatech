package cl.duoc.mesatech.catalogo.bdd;

import cl.duoc.mesatech.catalogo.cucumber.Nic3KafkaTestConfig;
import io.cucumber.spring.CucumberContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

@CucumberContextConfiguration
@SpringJUnitConfig(classes = Nic3KafkaTestConfig.class)
public class Nic3CucumberBootstrap {
}