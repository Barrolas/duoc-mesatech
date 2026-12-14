package cl.duoc.mesatech.catalogo.messaging;

import cl.duoc.mesatech.catalogo.domain.Categoria;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.verify;

/**
 * NIC3-K05 — continuidad publicador Rabbit categoría (sin broker real).
 */
@ExtendWith(MockitoExtension.class)
class CategoriaEventPublisherTest {

    @Mock
    private RabbitTemplate rabbitTemplate;

    private CategoriaEventPublisher publisher;

    @BeforeEach
    void setUp() {
        publisher = new CategoriaEventPublisher(rabbitTemplate, "catalogo.exchange", "categoria.creada");
        doAnswer(invocation -> {
            CorrelationData correlation = invocation.getArgument(4);
            correlation.getFuture().complete(new CorrelationData.Confirm(true, null));
            return null;
        }).when(rabbitTemplate).convertAndSend(any(), any(), any(), any(), any());
    }

    @Test
    void publicaEnExchangeYRoutingKeyAcordados() {
        Categoria categoria = new Categoria();
        categoria.setId(7L);
        categoria.setNombre("Hardware");

        publisher.publicarCategoriaCreada(categoria);

        ArgumentCaptor<CategoriaCreadaEvent> eventoCaptor = ArgumentCaptor.forClass(CategoriaCreadaEvent.class);
        verify(rabbitTemplate).convertAndSend(
                eq("catalogo.exchange"),
                eq("categoria.creada"),
                eventoCaptor.capture(),
                any(),
                any(CorrelationData.class)
        );
        assertEquals(7L, eventoCaptor.getValue().categoriaId());
        assertEquals(CategoriaCreadaEvent.TIPO, eventoCaptor.getValue().tipoEvento());
    }
}