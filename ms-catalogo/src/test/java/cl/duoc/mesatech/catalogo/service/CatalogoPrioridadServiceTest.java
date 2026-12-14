package cl.duoc.mesatech.catalogo.service;

import cl.duoc.mesatech.catalogo.domain.AuditoriaPrioridad;
import cl.duoc.mesatech.catalogo.dto.PrioridadRenombradaDTO;
import cl.duoc.mesatech.catalogo.repo.AuditoriaPrioridadRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CatalogoPrioridadServiceTest {

    @Mock
    private AuditoriaPrioridadRepository repository;

    @Test
    void clasificaCorreccionDeFormato() {
        assertEquals(
                "CORRECCION_FORMATO",
                CatalogoPrioridadService.clasificarCambio("Alta", "alta")
        );
    }

    @Test
    void clasificaRevisionSustantiva() {
        assertEquals(
                "REVISION_SUSTANTIVA",
                CatalogoPrioridadService.clasificarCambio("Alta", "Crítica operacional")
        );
    }

    @Test
    void rechazaTipoEventoIncorrecto() {
        var service = new CatalogoPrioridadService(repository);
        var dto = new PrioridadRenombradaDTO(
                "e6f7a8b9-0123-4cde-a012-3456789abcde",
                "otro.tipo",
                Instant.parse("2026-11-24T21:14:00Z"),
                2L,
                "Alta",
                "Crítica",
                4
        );

        assertThrows(IllegalArgumentException.class, () -> service.registrarCambioPrioridad(dto, "prioridad-2", 1, 0L));
        verify(repository, never()).save(any());
    }

    @Test
    void persisteAuditoriaConJsonValidoGiannina() {
        when(repository.save(any())).thenAnswer(inv -> {
            AuditoriaPrioridad fila = inv.getArgument(0);
            fila.setId(99L);
            return fila;
        });
        var service = new CatalogoPrioridadService(repository);
        var dto = new PrioridadRenombradaDTO(
                "e6f7a8b9-0123-4cde-a012-3456789abcde",
                PrioridadRenombradaDTO.TIPO,
                Instant.parse("2026-11-24T21:14:00Z"),
                2L,
                "Alta",
                "Crítica operacional",
                4
        );

        service.registrarCambioPrioridad(dto, "prioridad-2", 1, 3L);

        var captor = ArgumentCaptor.forClass(AuditoriaPrioridad.class);
        verify(repository).save(captor.capture());
        assertEquals("REVISION_SUSTANTIVA", captor.getValue().getTipoCambio());
        assertEquals("e6f7a8b9-0123-4cde-a012-3456789abcde", captor.getValue().getEventId());
    }
}