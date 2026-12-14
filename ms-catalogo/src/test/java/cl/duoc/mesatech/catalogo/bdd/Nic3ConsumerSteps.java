package cl.duoc.mesatech.catalogo.bdd;

import cl.duoc.mesatech.catalogo.consumer.CatalogoConsumer;
import cl.duoc.mesatech.catalogo.domain.AuditoriaPrioridad;
import cl.duoc.mesatech.catalogo.dto.PrioridadRenombradaDTO;
import cl.duoc.mesatech.catalogo.service.CatalogoPrioridadService;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import jakarta.validation.Validation;
import org.mockito.InOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.support.Acknowledgment;
import tools.jackson.databind.json.JsonMapper;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class Nic3ConsumerSteps {

  @Autowired
  private Nic3EscenarioContext context;

  private CatalogoPrioridadService prioridadService;
  private Acknowledgment acknowledgment;
  private boolean persistenciaLlamada;
  private boolean ackLlamado;
  private boolean ackDespuesDeGuardar;

  @Given("el archivo de contrato {string}")
  public void cargarContrato(String nombreArchivo) throws Exception {
    try (InputStream in = getClass().getClassLoader().getResourceAsStream("contratos/" + nombreArchivo)) {
      if (in == null) {
        throw new IllegalStateException("No existe contratos/" + nombreArchivo);
      }
      context.setContratoJson(new String(in.readAllBytes(), StandardCharsets.UTF_8));
    }
    prioridadService = mock(CatalogoPrioridadService.class);
    acknowledgment = mock(Acknowledgment.class);
    persistenciaLlamada = false;
    ackLlamado = false;
    ackDespuesDeGuardar = false;
  }

  @When("el consumidor catálogo procesa el mensaje con key {string}")
  public void procesarMensaje(String key) throws Exception {
    var consumer = new CatalogoConsumer(
            prioridadService,
            JsonMapper.builder().build(),
            Validation.buildDefaultValidatorFactory().getValidator()
    );

    when(prioridadService.registrarCambioPrioridad(any(PrioridadRenombradaDTO.class), eq(key), anyInt(), anyLong()))
            .thenAnswer(inv -> {
              persistenciaLlamada = true;
              AuditoriaPrioridad guardada = new AuditoriaPrioridad();
              guardada.setId(1L);
              return guardada;
            });

    consumer.listen(context.getContratoJson(), 1, 42L, key, acknowledgment);

    try {
      verify(acknowledgment).acknowledge();
      ackLlamado = true;
    } catch (AssertionError ignored) {
      ackLlamado = false;
    }

    if (persistenciaLlamada && ackLlamado) {
      InOrder orden = inOrder(prioridadService, acknowledgment);
      orden.verify(prioridadService).registrarCambioPrioridad(any(), eq(key), anyInt(), anyLong());
      orden.verify(acknowledgment).acknowledge();
      ackDespuesDeGuardar = true;
    }

    context.setPersistenciaInvocada(persistenciaLlamada);
    context.setAckInvocado(ackLlamado);
    context.setAckDespuesDePersistencia(ackDespuesDeGuardar);
  }

  @Then("no se invoca persistencia de auditoría")
  public void noPersistencia() {
    verify(prioridadService, never()).registrarCambioPrioridad(any(), any(), anyInt(), anyLong());
    assertFalse(context.isPersistenciaInvocada());
  }

  @Then("se confirma el offset manualmente")
  public void confirmaOffset() {
    assertTrue(context.isAckInvocado());
  }

  @Then("se registra auditoría en base de datos")
  public void siPersistencia() {
    assertTrue(context.isPersistenciaInvocada());
  }

  @Then("el ack ocurre después del guardado")
  public void ackPostGuardado() {
    assertTrue(context.isAckDespuesDePersistencia());
  }
}