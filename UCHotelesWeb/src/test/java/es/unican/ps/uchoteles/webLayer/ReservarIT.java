package es.unican.ps.uchoteles.webLayer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

/**
 * Prueba de aceptación automatizada del caso de uso Reservar (flujo principal).
 *
 * <p>Necesita la aplicación desplegada en GlassFish y los datos de
 * src/test/resources/datos-prueba.sql cargados en la BD. Por eso se llama *IT y
 * Maven no la ejecuta en {@code mvn verify}: se lanza desde Eclipse con
 * Run As &gt; JUnit Test. La URL se puede cambiar con -DbaseUrl=...</p>
 */
class ReservarIT {

    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private WebDriver driver;
    private String baseUrl;

    @BeforeEach
    void setUp() {
        driver = new ChromeDriver();
        driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(5));
        baseUrl = System.getProperty("baseUrl", "http://localhost:8080/UCHoteles/");
    }

    @AfterEach
    void tearDown() {
        driver.quit();
    }

    @Test
    void reservarHabitacionDoble() {
        // Fechas futuras: 2 noches dentro de 30 días
        LocalDate entrada = LocalDate.now().plusDays(30);
        LocalDate salida = entrada.plusDays(2);

        // 1. Buscar el hotel por nombre
        driver.get(baseUrl);
        driver.findElement(By.id("form:nombre")).sendKeys("Hotel Sardinero");
        pulsar("form:buscar");
        assertEquals("Hoteles encontrados", driver.getTitle());

        // 2. Introducir las fechas y consultar la disponibilidad
        driver.findElement(By.id("form:fechaEntrada")).sendKeys(entrada.format(FORMATO));
        driver.findElement(By.id("form:fechaSalida")).sendKeys(salida.format(FORMATO));
        pulsar("form:hoteles:0:verDisponibilidad");
        assertEquals("Disponibilidad", driver.getTitle());

        // 3. Pedir 1 habitación doble (80 €/noche) y reservar
        WebElement numDobles = driver.findElement(
                By.xpath("//table[@id='form:disponibilidad']//tr[normalize-space(td[1])='DOBLE']//input"));
        numDobles.clear();
        numDobles.sendKeys("1");
        pulsar("form:reservar");
        assertEquals("Datos de la reserva", driver.getTitle());
        assertTrue(driver.findElement(By.id("form:importe")).getText().startsWith("160"),
                "Importe esperado 160 (1 doble x 80 € x 2 noches)");

        // 4. Datos del cliente y del pago, y confirmar
        driver.findElement(By.id("form:dni")).sendKeys("12345678Z");
        driver.findElement(By.id("form:nombre")).sendKeys("Ana");
        driver.findElement(By.id("form:apellido1")).sendKeys("García");
        driver.findElement(By.id("form:apellido2")).sendKeys("López");
        driver.findElement(By.id("form:email")).sendKeys("ana@example.com");
        driver.findElement(By.id("form:numTarjeta")).sendKeys("4111111111111111");
        driver.findElement(By.id("form:cvc")).sendKeys("123");
        escribir("form:mesCaducidad", "12");
        escribir("form:anhoCaducidad", String.valueOf(LocalDate.now().getYear() + 2));
        pulsar("form:confirmar");

        // 5. Se muestra el número de reserva asignado
        assertEquals("Reserva confirmada", driver.getTitle());
        assertTrue(driver.findElement(By.id("form:numReserva")).getText().matches("\\d+"));
    }

    /** Sustituye el contenido de un campo (los numéricos vienen con un 0). */
    private void escribir(String id, String texto) {
        WebElement campo = driver.findElement(By.id(id));
        campo.clear();
        campo.sendKeys(texto);
    }

    /** Pulsa un botón y espera a que cargue la página siguiente. */
    private void pulsar(String id) {
        WebElement boton = driver.findElement(By.id(id));
        boton.click();
        new WebDriverWait(driver, Duration.ofSeconds(10)).until(ExpectedConditions.stalenessOf(boton));
    }
}
