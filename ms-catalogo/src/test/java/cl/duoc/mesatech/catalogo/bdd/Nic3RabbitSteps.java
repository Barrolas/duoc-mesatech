package cl.duoc.mesatech.catalogo.bdd;

import cl.duoc.mesatech.catalogo.domain.Categoria;
import cl.duoc.mesatech.catalogo.messaging.CategoriaCreadaEvent;
import cl.duoc.mesatech.catalogo.messaging.CategoriaEventPublisher;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

public class Nic3RabbitSteps {

    @Autowired
    private Nic3EscenarioContext context;

    private RabbitTemplate rabbitTemplate;

    @When("se publica evento categoria.creada para la categoría {long}")
    public void publicarCategoria(long id) {
        rabbitTemplate = mock(RabbitTemplate.class);
        doAnswer(invocation -> {
            CorrelationData correlation = invocation.getArgument(4);
            correlation.getFuture().complete(new CorrelationData.Confirm(true, null));
            return null;
        }).when(rabbitTemplate).convertAndSend(any(), any(), any(), any(), any());

        var publisher = new CategoriaEventPublisher(rabbitTemplate, "catalogo.exchange", "categoria.creada");
        Categoria categoria = new Categoria();
        categoria.setId(id);
        categoria.setNombre("Hardware");
        publisher.publicarCategoriaCreada(categoria);
    }

    @Then("el mensaje usa exchange {string} y routing {string}")
    public void verificarRabbit(String exchange, String routing) {
        ArgumentCaptor<CategoriaCreadaEvent> captor = ArgumentCaptor.forClass(CategoriaCreadaEvent.class);
        verify(rabbitTemplate).convertAndSend(
                eq(exchange),
                eq(routing),
                captor.capture(),
                any(),
                any(CorrelationData.class)
        );
        assertEquals(CategoriaCreadaEvent.TIPO, captor.getValue().tipoEvento());
        context.setUltimoTopico(exchange + "/" + routing);
    }
}