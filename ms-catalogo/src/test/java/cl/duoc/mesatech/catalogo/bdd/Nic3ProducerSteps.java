package cl.duoc.mesatech.catalogo.bdd;

import cl.duoc.mesatech.catalogo.domain.Prioridad;
import cl.duoc.mesatech.catalogo.messaging.CategoriaEventPublisher;
import cl.duoc.mesatech.catalogo.repo.CategoriaRepository;
import cl.duoc.mesatech.catalogo.repo.PrioridadRepository;
import cl.duoc.mesatech.catalogo.web.CatalogoController;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.core.KafkaTemplate;
import tools.jackson.databind.json.JsonMapper;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class Nic3ProducerSteps {

    @Autowired
    private Nic3EscenarioContext context;

    private PrioridadRepository prioridades;
    private KafkaTemplate<String, String> kafkaTemplate;
    private Prioridad existente;

    @Given("una prioridad existente con id {long} y nombre {string}")
    public void prioridadExistente(long id, String nombre) {
        prioridades = mock(PrioridadRepository.class);
        kafkaTemplate = mock(KafkaTemplate.class);
        existente = new Prioridad();
        existente.setId(id);
        existente.setNombre(nombre);
        existente.setNivel(3);
        when(prioridades.findById(id)).thenReturn(Optional.of(existente));
        when(prioridades.save(existente)).thenAnswer(inv -> inv.getArgument(0));
    }

    @When("se actualiza el nombre a {string} y nivel {int}")
    public void actualizarPrioridad(String nombreNuevo, int nivel) {
        var controller = new CatalogoController(
                mock(CategoriaRepository.class),
                prioridades,
                mock(CategoriaEventPublisher.class),
                kafkaTemplate,
                JsonMapper.builder().build(),
                "mesatech.catalogo.prioridad"
        );
        Prioridad body = new Prioridad();
        body.setNombre(nombreNuevo);
        body.setNivel(nivel);
        controller.actualizarPrioridad(existente.getId(), body);
    }

    @Then("el productor envía al tópico {string} con key {string}")
    public void verificarEnvio(String topico, String key) {
        ArgumentCaptor<String> keyCaptor = ArgumentCaptor.forClass(String.class);
        verify(kafkaTemplate).send(eq(topico), keyCaptor.capture(), org.mockito.ArgumentMatchers.anyString());
        assertEquals(key, keyCaptor.getValue());
        context.setUltimoTopico(topico);
        context.setUltimaKafkaKey(keyCaptor.getValue());
    }
}