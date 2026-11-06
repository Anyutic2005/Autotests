package tests;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import io.github.bonigarcia.wdm.WebDriverManager;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.testng.Assert;
import org.testng.annotations.*;
import pages.LoginPage;
import org.openqa.selenium.remote.RemoteWebDriver;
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

        // Мок-ловушка: если фронт всё-таки отправит пустые поля, вернём 400
        wireMock.stubFor(post(urlEqualTo("/api/login"))
                .withRequestBody(matchingJsonPath(
                        "$[?(@.username == '' || @.password == '')]"))
                .willReturn(aResponse()
                        .withStatus(400)
                        .withHeader("Access-Control-Allow-Origin", "*")
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"error\":\"Поля не должны быть пустыми\"}")));

        // Выход из системы
        wireMock.stubFor(post(urlEqualTo("/api/logout"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Access-Control-Allow-Origin", "*")
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"message\":\"Logged out\"}")));

        try {
            driver = new RemoteWebDriver(
                    new URL("http://localhost:4444/wd/hub"),
                    new org.openqa.selenium.chrome.ChromeOptions()
            );
        } catch (Exception e) {
            throw new RuntimeException("Не удалось подключиться к Docker. Проверьте, запущен ли контейнер selenium/standalone-chrome", e);
        }
        driver.manage().window().maximize();
    }

    @BeforeMethod
    public void openPage() {
        driver.get("http://keycloak:9090/realms/solyanka/protocol/openid-connect/auth?client_id=solyanka-frontend&redirect_uri=http%3A%2F%2Flocalhost%3A3000%2Flogin%2F%23error%3Dlogin_required%26state%3Dc9877f84-0922-4d86-ba01-f041244c7ff5%26iss%3Dhttp%253A%252F%252Fkeycloak%253A9090%252Frealms%252Fsolyanka&state=8f2e3b6a-720d-4d88-83d7-8455f4a6308b&response_mode=fragment&response_type=code&scope=openid&nonce=f37d9029-1bdf-4682-8ca0-5548d5ba5bb9&code_challenge=_jZ26UnYj1Yi5fPLQNFGTRkpMgcL5JQUAWd0bWxgMqQ&code_challenge_method=S256");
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

    @Test(description = "TC_LOGIN_002: Ошибка при вводе неверного логина или пароля")
    public void testLoginWithWrongPassword() {
        loginPage.enterUsername("testuser");
        loginPage.enterPassword("wrong");
        loginPage.clickLogin();

        Assert.assertEquals(loginPage.getErrorMessage(), "Неверный логин или пароль",
                "Должно быть показано сообщение об ошибке");
        Assert.assertFalse(loginPage.isMainPageDisplayed(),
                "При неверном пароле перехода на главную быть не должно");
    }

    @Test(description = "TC_LOGIN_003: Маска при вводе пароля")
    public void testPasswordFieldIsMasked() {
        // Шаг 1: начинаем ввод в поле "Пароль"
        loginPage.enterPassword("secret123");

        // Ожидаемый результат: поле имеет тип password — символы скрыты маской
        Assert.assertEquals(loginPage.getPasswordFieldType(), "password",
                "Поле пароля должно иметь type='password', чтобы символы скрывались маской");
    }

    @Test(description = "TC_LOGIN_004: Валидация пустых полей")
    public void testEmptyFieldsValidation() {

        loginPage.enterUsername("");
        loginPage.enterPassword("");


        loginPage.clickLogin();

        // Ожидаемый результат: форма не отправляется, показано предупреждение
        Assert.assertEquals(loginPage.getErrorMessage(), "Пожалуйста, заполните все поля",
                "Должно быть показано предупреждение об обязательности полей");
        Assert.assertFalse(loginPage.isMainPageDisplayed(),
                "Перехода на главную быть не должно");
        Assert.assertTrue(loginPage.isFormVisible(),
                "Форма должна оставаться видимой при ошибке валидации");
    }

    @Test(description = "TC_LOGIN_006: Завершение сессии при нажатии кнопки 'Выйти'")
    public void testLogout() {
        // Предусловие: пользователь аутентифицирован и на главной
        loginPage.enterUsername("testuser");
        loginPage.enterPassword("correct123");
        loginPage.clickLogin();
        Assert.assertTrue(loginPage.isMainPageDisplayed(),
                "Предусловие: пользователь должен войти в систему");

        // Шаг: нажать кнопку "Выйти"
        loginPage.clickLogout();

        // Ожидаемый результат: сессия завершена, показывается форма входа
        Assert.assertTrue(loginPage.isLoginFormVisible(),
                "После выхода должна отображаться форма входа");
        Assert.assertFalse(loginPage.isMainPageDisplayed(),
                "После выхода главная страница не должна быть видна");
    }

    @AfterClass
    public void tearDown() {
        if (driver != null) driver.quit();
        if (wireMock != null) wireMock.stop();
    }
}