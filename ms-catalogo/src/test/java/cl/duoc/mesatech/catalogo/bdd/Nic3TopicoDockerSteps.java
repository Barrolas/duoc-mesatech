package cl.duoc.mesatech.catalogo.bdd;

import io.cucumber.java.PendingException;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertTrue;

public class Nic3TopicoDockerSteps {

    private static final Pattern TRES_PARTICIONES = Pattern.compile("PartitionCount:\\s*3");
    private String salidaDescribe;

    @Given("Kafka local en Docker con tópico {string}")
    public void kafkaLocalDocker(String topico) throws Exception {
        ProcessBuilder pb = new ProcessBuilder(
                "docker", "exec", "mesatech-kafka", "kafka-topics",
                "--bootstrap-server", "localhost:29092",
                "--describe",
                "--topic", topico
        );
        pb.redirectErrorStream(true);
        Process proceso = pb.start();
        if (!proceso.waitFor(30, TimeUnit.SECONDS)) {
            proceso.destroyForcibly();
            throw new PendingException("Timeout describiendo tópico. Levante: docker compose -f infra/kafka/compose.yaml up -d");
        }
        if (proceso.exitValue() != 0) {
            throw new PendingException(
                    "Kafka local no disponible. Ejecute: docker compose -f infra/kafka/compose.yaml up -d "
                            + "y .\\infra\\kafka\\crear-topicos-ep3.ps1"
            );
        }
        try (var reader = new BufferedReader(new InputStreamReader(proceso.getInputStream(), StandardCharsets.UTF_8))) {
            salidaDescribe = reader.lines().reduce("", (a, b) -> a + b + System.lineSeparator());
        }
    }

    @Then("el tópico reporta 3 particiones")
    public void verificarTresParticiones() {
        assertTrue(TRES_PARTICIONES.matcher(salidaDescribe).find(), () -> "Salida kafka-topics:\n" + salidaDescribe);
    }
}