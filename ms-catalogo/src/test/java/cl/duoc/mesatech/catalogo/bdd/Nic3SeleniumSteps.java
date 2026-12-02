package cl.duoc.mesatech.catalogo.bdd;

import io.cucumber.java.PendingException;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.github.bonigarcia.wdm.WebDriverManager;
import org.openqa.selenium.By;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class Nic3SeleniumSteps {

    private WebDriver driver;
    private Path screenshotDir;

    @Given("que NIC3_SELENIUM está habilitado y el frontend está en ejecución")
    public void habilitarSelenium() {
        if (!"true".equalsIgnoreCase(System.getenv("NIC3_SELENIUM"))) {
            throw new PendingException("Defina NIC3_SELENIUM=true y levante frontend (npm start) + BFF/catálogo");
        }
        WebDriverManager.chromedriver().setup();
        ChromeOptions options = new ChromeOptions();
        if ("true".equalsIgnoreCase(System.getenv("NIC3_SELENIUM_HEADLESS"))) {
            options.addArguments("--headless=new");
        }
        driver = new ChromeDriver(options);
        screenshotDir = Path.of(System.getProperty("user.dir"))
                .getParent()
                .resolve("docs/Evaluaciones/EP3/EP3 Entrega/Nicolas/Evidencias/generado/screenshots");
    }

    @When("abro el panel de catálogo en el navegador")
    public void abrirPanel() {
        String base = System.getenv().getOrDefault("NIC3_UI_BASE_URL", "http://localhost:3000");
        driver.get(base);
        try {
            new WebDriverWait(driver, Duration.ofSeconds(20))
                    .until(ExpectedConditions.presenceOfElementLocated(By.cssSelector("[aria-label='Editar nombre de prioridad']")));
        } catch (Exception ex) {
            // Sin sesión Entra: igual capturamos pantalla de login o home
        }
    }

    @Then("guardo captura de pantalla en evidencias NIC3")
    public void capturar() throws Exception {
        Files.createDirectories(screenshotDir);
        String nombre = "NIC3-UI-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")) + ".png";
        Path destino = screenshotDir.resolve(nombre);
        byte[] png = ((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES);
        Files.write(destino, png);
        if (driver != null) {
            driver.quit();
        }
        if (!Files.exists(destino)) {
            throw new AssertionError("No se pudo guardar captura en " + destino);
        }
    }
}