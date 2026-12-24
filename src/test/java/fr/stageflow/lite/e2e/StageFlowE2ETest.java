package fr.stageflow.lite.e2e;

import org.junit.jupiter.api.Test;
import org.openqa.selenium.*;
import org.openqa.selenium.htmlunit.HtmlUnitDriver;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.TestPropertySource;

import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:stageflow-e2e;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class StageFlowE2ETest {
    @LocalServerPort int port;

    @Test
    void studentTutorAndManagerCompleteAnInternshipPlacementInTheBrowser() {
        WebDriver browser = new HtmlUnitDriver(true);
        try {
            String base = "http://localhost:" + port;
            login(browser, base, "etudiant.info");
            assertTrue(browser.getPageSource().contains("Développement web"));
            WebElement motivation = browser.findElement(By.name("lettre"));
            motivation.sendKeys("Je souhaite contribuer à vos projets web.");
            motivation.findElement(By.xpath("ancestor::form")).findElement(By.cssSelector("button[type='submit']")).click();
            assertTrue(browser.getPageSource().contains("Votre candidature a été envoyée."));

            logout(browser);
            login(browser, base, "tuteur.nova");
            assertTrue(browser.getPageSource().contains("CANDIDATURES REÇUES"), browser.getPageSource());
            browser.findElement(By.cssSelector("input[value='UNDER_REVIEW']")).findElement(By.xpath("ancestor::form"))
                    .findElement(By.cssSelector("button[type='submit']")).click();
            browser.findElement(By.cssSelector("input[value='SELECTED']")).findElement(By.xpath("ancestor::form"))
                    .findElement(By.cssSelector("button[type='submit']")).click();
            assertTrue(browser.getPageSource().contains("Retenue"));

            logout(browser);
            login(browser, base, "etudiant.info");
            browser.findElement(By.xpath("//button[contains(., 'Accepter le stage')]")).click();
            assertTrue(browser.getPageSource().contains("Acceptée"));

            logout(browser);
            login(browser, base, "responsable.info");
            assertTrue(browser.getPageSource().contains("Pourvue"));
            assertTrue(browser.getPageSource().matches("(?s).*100[,.]0.*"));
        } finally {
            browser.quit();
        }
    }

    private static void login(WebDriver browser, String base, String username) {
        browser.get(base + "/login");
        browser.findElement(By.name("username")).sendKeys(username);
        browser.findElement(By.name("password")).sendKeys("DemoStage2026!");
        browser.findElement(By.cssSelector("button[type='submit']")).click();
    }

    private static void logout(WebDriver browser) {
        browser.findElement(By.cssSelector("form[action$='/logout'] button")).click();
    }
}
