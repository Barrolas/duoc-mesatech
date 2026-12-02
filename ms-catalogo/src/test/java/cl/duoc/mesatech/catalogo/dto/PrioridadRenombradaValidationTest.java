package cl.duoc.mesatech.catalogo.dto;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.io.InputStream;
import java.time.Instant;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * NIC3-K03 / NIC3-K04 — contratos JSON Giannina en {@code src/test/resources/contratos/}.
 */
class PrioridadRenombradaValidationTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();
    private final JsonMapper jsonMapper = JsonMapper.builder().build();

    @Test
    void rechazaPrioridadInvalidoGiannina() throws Exception {
        PrioridadRenombradaDTO dto = leerContrato("contratos/prioridad-invalido.json");
        Set<ConstraintViolation<PrioridadRenombradaDTO>> violaciones = validator.validate(dto);
        assertFalse(violaciones.isEmpty());
        assertTrue(
                violaciones.stream().anyMatch(v -> v.getPropertyPath().toString().equals("nombreNuevo")),
                "Debe fallar por nombreNuevo vacío"
        );
    }

    @Test
    void aceptaPrioridadValidoGiannina() throws Exception {
        PrioridadRenombradaDTO dto = leerContrato("contratos/prioridad-valido.json");
        assertTrue(validator.validate(dto).isEmpty());
    }

    @Test
    void rechazaEventIdMalformado() {
        var dto = new PrioridadRenombradaDTO(
                "no-es-uuid",
                PrioridadRenombradaDTO.TIPO,
                Instant.parse("2026-11-24T21:14:00Z"),
                2L,
                "Alta",
                "Baja",
                2
        );
        assertFalse(validator.validate(dto).isEmpty());
    }

    private PrioridadRenombradaDTO leerContrato(String classpath) throws Exception {
        try (InputStream in = getClass().getClassLoader().getResourceAsStream(classpath)) {
            if (in == null) {
                throw new IllegalStateException("Falta recurso " + classpath);
            }
            return jsonMapper.readValue(in, PrioridadRenombradaDTO.class);
        }
    }
}