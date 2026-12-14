package cl.duoc.mesatech.catalogo.web;

import cl.duoc.mesatech.catalogo.domain.Prioridad;
import cl.duoc.mesatech.catalogo.messaging.CategoriaEventPublisher;
import cl.duoc.mesatech.catalogo.repo.CategoriaRepository;
import cl.duoc.mesatech.catalogo.repo.PrioridadRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;
import tools.jackson.databind.json.JsonMapper;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * NIC3-K02 — PUT prioridad publica con key {@code prioridad-{id}}.
 */
@ExtendWith(MockitoExtension.class)
class CatalogoControllerKafkaTest {

    @Mock
    private CategoriaRepository categorias;

    @Mock
    private PrioridadRepository prioridades;

    @Mock
    private CategoriaEventPublisher eventos;

    @Mock
    private KafkaTemplate<String, String> kafkaTemplate;

    @Test
    void nic3K02_putPrioridadPublicaConKeyPrioridadId() {
        var controller = new CatalogoController(
                categorias,
                prioridades,
                eventos,
                kafkaTemplate,
                JsonMapper.builder().build(),
                "mesatech.catalogo.prioridad"
        );
        Prioridad existente = new Prioridad();
        existente.setId(2L);
        existente.setNombre("Alta");
        existente.setNivel(3);

        Prioridad body = new Prioridad();
        body.setNombre("Crítica operacional");
        body.setNivel(4);

        when(prioridades.findById(2L)).thenReturn(Optional.of(existente));
        when(prioridades.save(existente)).thenAnswer(inv -> inv.getArgument(0));

        controller.actualizarPrioridad(2L, body);

        ArgumentCaptor<String> keyCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> jsonCaptor = ArgumentCaptor.forClass(String.class);
        verify(kafkaTemplate).send(eq("mesatech.catalogo.prioridad"), keyCaptor.capture(), jsonCaptor.capture());
        assertEqualsKey("prioridad-2", keyCaptor.getValue());
        assertTrue(jsonCaptor.getValue().contains("catalogo.prioridad.renombrada"));
        assertTrue(jsonCaptor.getValue().contains("Crítica operacional"));
    }

    private static void assertEqualsKey(String expected, String actual) {
        org.junit.jupiter.api.Assertions.assertEquals(expected, actual);
    }
}