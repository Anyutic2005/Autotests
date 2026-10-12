package tests;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import io.github.bonigarcia.wdm.WebDriverManager;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.testng.Assert;
import org.testng.annotations.*;
import pages.LoginPage;

import java.net.URL;

import static com.github.tomakehurst.wiremock.client.WireMock.*;

public class LoginTest {

    private WireMockServer wireMock;
    private WebDriver driver;
    private LoginPage loginPage;

    @BeforeClass
    public void startWireMock() {
        wireMock = new WireMockServer(WireMockConfiguration.options().port(8081));
        wireMock.start();

        // CORS preflight — Chrome сначала шлёт OPTIONS и требует эти заголовки
        wireMock.stubFor(options(urlEqualTo("/api/login"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Access-Control-Allow-Origin", "*")
                        .withHeader("Access-Control-Allow-Methods", "POST, OPTIONS")
                        .withHeader("Access-Control-Allow-Headers", "Content-Type")));

        // успешный вход — добавляем CORS-заголовок и в основной ответ
        wireMock.stubFor(post(urlEqualTo("/api/login"))
                .withRequestBody(matchingJsonPath(
                        "$[?(@.username == 'testuser' && @.password == 'correct123')]"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Access-Control-Allow-Origin", "*")
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"token\":\"fake-jwt-token\",\"user\":\"testuser\"}")));

        // неверный пароль
        wireMock.stubFor(post(urlEqualTo("/api/login"))
                .withRequestBody(matchingJsonPath(
                        "$[?(@.username == 'testuser' && @.password == 'wrong')]"))
                .willReturn(aResponse()
                        .withStatus(401)
                        .withHeader("Access-Control-Allow-Origin", "*")
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"error\":\"Неверный логин или пароль\"}")));

        WebDriverManager.chromedriver().setup();
        driver = new ChromeDriver();
        driver.manage().window().maximize();
    }

    @BeforeMethod
    public void openPage() {
        URL resource = getClass().getClassLoader().getResource("login.html");
        if (resource == null) {
            throw new IllegalStateException("Файл login.html не найден в src/test/resources");
        }
        driver.get(resource.toString());
        loginPage = new LoginPage(driver);
    }

    @Test(description = "TC_LOGIN_001: Успешный вход в систему")
    public void testSuccessfulLogin() {
        loginPage.enterUsername("testuser");
        loginPage.enterPassword("correct123");
        loginPage.clickLogin();

        Assert.assertTrue(loginPage.isMainPageDisplayed(),
                "Пользователь должен быть перенаправлен на главную страницу");
    }

    @Test(description = "Неверный пароль — показ ошибки, редиректа нет")
    public void testLoginWithWrongPassword() {
        loginPage.enterUsername("testuser");
        loginPage.enterPassword("wrong");
        loginPage.clickLogin();

        Assert.assertEquals(loginPage.getErrorMessage(), "Неверный логин или пароль",
                "Должно быть показано сообщение об ошибке");
        Assert.assertFalse(loginPage.isMainPageDisplayed(),
                "При неверном пароле перехода на главную быть не должно");
    }

    @AfterClass
    public void tearDown() {
        if (driver != null) driver.quit();
        if (wireMock != null) wireMock.stop();
    }
}