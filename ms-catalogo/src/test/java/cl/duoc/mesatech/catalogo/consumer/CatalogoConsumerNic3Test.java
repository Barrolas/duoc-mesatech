package cl.duoc.mesatech.catalogo.consumer;

import cl.duoc.mesatech.catalogo.domain.AuditoriaPrioridad;
import cl.duoc.mesatech.catalogo.dto.PrioridadRenombradaDTO;
import cl.duoc.mesatech.catalogo.service.CatalogoPrioridadService;
import jakarta.validation.Validation;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.support.Acknowledgment;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * NIC3-K03 rechazo sin RDS · NIC3-K04 éxito con ack manual post-save.
 */
@ExtendWith(MockitoExtension.class)
class CatalogoConsumerNic3Test {

    @Mock
    private CatalogoPrioridadService prioridadService;

    @Mock
    private Acknowledgment acknowledgment;

    private CatalogoConsumer consumer;

    @BeforeEach
    void setUp() {
        consumer = new CatalogoConsumer(
                prioridadService,
                JsonMapper.builder().build(),
                Validation.buildDefaultValidatorFactory().getValidator()
        );
    }

    @Test
    void nic3K03_jsonInvalidoGianninaNoPersisteYConfirmaOffset() throws Exception {
        String json = new String(
                getClass().getClassLoader().getResourceAsStream("contratos/prioridad-invalido.json").readAllBytes(),
                StandardCharsets.UTF_8
        );

        consumer.listen(json, 1, 10L, "prioridad-2", acknowledgment);

        verify(prioridadService, never()).registrarCambioPrioridad(any(), any(), anyInt(), anyLong());
        verify(acknowledgment).acknowledge();
    }

    @Test
    void nic3K04_jsonValidoGianninaPersisteAntesDeAck() throws Exception {
        String json = new String(
                getClass().getClassLoader().getResourceAsStream("contratos/prioridad-valido.json").readAllBytes(),
                StandardCharsets.UTF_8
        );
        AuditoriaPrioridad guardada = new AuditoriaPrioridad();
        guardada.setId(1L);
        when(prioridadService.registrarCambioPrioridad(any(PrioridadRenombradaDTO.class), eq("prioridad-2"), eq(1), eq(11L)))
                .thenReturn(guardada);

        consumer.listen(json, 1, 11L, "prioridad-2", acknowledgment);

        InOrder orden = inOrder(prioridadService, acknowledgment);
        orden.verify(prioridadService).registrarCambioPrioridad(any(), eq("prioridad-2"), eq(1), eq(11L));
        orden.verify(acknowledgment).acknowledge();
    }

    @Test
    void payloadNoJsonConfirmaSinPersistir() {
        consumer.listen("{mal json", 0, 0L, "prioridad-1", acknowledgment);
        verify(prioridadService, never()).registrarCambioPrioridad(any(), anyString(), anyInt(), anyLong());
        verify(acknowledgment).acknowledge();
    }
}