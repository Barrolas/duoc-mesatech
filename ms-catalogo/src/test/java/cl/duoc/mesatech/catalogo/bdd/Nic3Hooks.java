package cl.duoc.mesatech.catalogo.bdd;

import io.cucumber.java.Before;
import org.springframework.beans.factory.annotation.Autowired;
public class Nic3Hooks {

    @Autowired
    private Nic3EscenarioContext context;

    @Before
    public void limpiarContexto() {
        if (context != null) {
            context.reset();
        }
    }
}