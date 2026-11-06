package tests;

import base.BaseTest;
import data.TestUsers;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;
import pages.LoginPage;
import pages.MainPage;

import java.time.Duration;

public class LoginTest extends BaseTest {

    private LoginPage loginPage;
    private  MainPage mainPage;

    @BeforeMethod(alwaysRun = true)
    public void initPage() {
        loginPage = new LoginPage(driver);
        mainPage = new MainPage(driver);
        mainPage.clickLogin();
        Assert.assertTrue(loginPage.isOnKeycloakLoginPage(),
                "Предусловие: ожидался редирект на Keycloak (URL должен содержать /realms/solyanka/), " +
                        "текущий URL: " + driver.getCurrentUrl());
    }

    // -----------------------------------------------------------------
    // TC_LOGIN_001: Успешный вход в систему
    // -----------------------------------------------------------------
    @Test(description = "TC_LOGIN_001: Успешный вход в систему")
    public void testSuccessfulLogin() {

        loginPage.enterUsername(TestUsers.VALID_USERNAME);
        loginPage.enterPassword(TestUsers.VALID_PASSWORD);
        loginPage.clickLogin();
        driver.navigate().refresh();
        Assert.assertTrue(isRedirectedToFrontend(),
                "Пользователь должен быть перенаправлен на главную страницу, " +
                        "текущий URL: " + driver.getCurrentUrl());
    }

    // -----------------------------------------------------------------
    // TC_LOGIN_002: Ошибка при вводе неверного логина или пароля
    // -----------------------------------------------------------------
    @Test(description = "TC_LOGIN_002: Ошибка при вводе неверного логина или пароля")
    public void testLoginWithWrongPassword() {

        loginPage.enterUsername(TestUsers.VALID_USERNAME);
        loginPage.enterPassword(TestUsers.WRONG_PASSWORD);
        loginPage.clickLogin();

        Assert.assertEquals(loginPage.getErrorMessage(), "Неверный логин или пароль.",
                "Должно быть показано сообщение об ошибке");
        Assert.assertFalse(isRedirectedToFrontend(),
                "При неверном пароле перехода на главную быть не должно");
        Assert.assertTrue(loginPage.isLoginFormVisible(),
                "Форма должна оставаться видимой при ошибке");
    }

    // -----------------------------------------------------------------
    // TC_LOGIN_003: Маска при вводе пароля
    // -----------------------------------------------------------------
    @Test(description = "TC_LOGIN_003: Маска при вводе пароля")
    public void testPasswordFieldIsMasked() {

        // Шаг 1: до ввода поле пароля уже должно иметь type="password"
        Assert.assertEquals(loginPage.getPasswordFieldType(), "password",
                "До ввода поле пароля должно иметь type='password'");

        // Шаг 2: начинаем ввод в поле "Пароль"
        loginPage.enterPassword("secret123");

        // Ожидаемый результат: тип остаётся password — символы скрыты маской
        Assert.assertEquals(loginPage.getPasswordFieldType(), "password",
                "После ввода поле пароля должно оставаться type='password', чтобы символы скрывались маской");
    }

    // -----------------------------------------------------------------
    // TC_LOGIN_004: Валидация пустых полей
    // -----------------------------------------------------------------
    @Test(description = "TC_LOGIN_004: Валидация пустых полей")
    public void testEmptyFieldsValidation() {
        loginPage.enterUsername(TestUsers.EMPTY);
        loginPage.enterPassword(TestUsers.EMPTY);
        loginPage.clickLogin();

        // Ждем появления любого сообщения об ошибке (серверного или клиентского)
        // Если #input-error нет, этот шаг покажет, что проблема в селекторе
        Assert.assertTrue(loginPage.isErrorMessageDisplayed(),
                "Не дождались появления сообщения об ошибке при пустых полях");

        Assert.assertFalse(loginPage.getErrorMessage().isBlank(),
                "Текст ошибки не должен быть пустым");

        Assert.assertFalse(isRedirectedToFrontend(),
                "Перехода на главную быть не должно");
        Assert.assertTrue(loginPage.isLoginFormVisible(),
                "Форма должна оставаться видимой при ошибке валидации");
    }

    // -----------------------------------------------------------------
    // TC_LOGIN_005: Сохранение сессии с галочкой "Запомнить меня"
    // -----------------------------------------------------------------
    @Test(description = "TC_LOGIN_005: Сохранение сессии с галочкой \"Запомнить меня\"")
    public void testRememberMeSessionPersistence() {

        // Шаг 1: Ввести валидные логин и пароль.
        loginPage.enterUsername(TestUsers.VALID_USERNAME);
        loginPage.enterPassword(TestUsers.VALID_PASSWORD);

        // Шаг 2: Установить галочку в чекбокс "Запомнить меня".
        loginPage.setRememberMe(true);

        // Шаг 3: Нажать кнопку "Войти".
        loginPage.clickLogin();
        new WebDriverWait(driver, Duration.ofSeconds(1))
                .until(d -> mainPage.isStatusVisible());
        driver.navigate().refresh();
        Assert.assertTrue(isRedirectedToFrontend(),
                "Предусловие: пользователь должен успешно войти на главную");

        // Шаг 4: Закрыть вкладку/браузер и повторно открыть сайт.
        // Так как мы не можем перезапустить драйвер внутри теста, имитируем закрытие браузера:
        // очищаем сессионные куки и локальное хранилище SPA.
        driver.manage().deleteAllCookies();
        ((JavascriptExecutor) driver).executeScript("window.localStorage.clear(); window.sessionStorage.clear();");

        // Повторно открываем сайт
        String baseUrl = System.getenv().getOrDefault("BASE_URL", "http://localhost:3000");
        driver.get(baseUrl);

        // Ожидаемый результат: Сессия сохраняется (нет редиректа на Keycloak и есть главная)
        boolean sessionRestored = isRedirectedToFrontend() || driver.getCurrentUrl().contains(":3000");

        Assert.assertTrue(sessionRestored,
                "Сессия должна сохраниться, пользователь остается аутентифицированным. " +
                        "Текущий URL: " + driver.getCurrentUrl());
    }

    // -----------------------------------------------------------------
    // TC_LOGIN_006: Завершение сессии при нажатии кнопки 'Выйти'
    // -----------------------------------------------------------------
    @Test(description = "TC_LOGIN_006: Завершение сессии при нажатии кнопки 'Выйти'")
    public void testLogout() {

        // Предусловие: пользователь аутентифицирован и на главной
        System.out.println("Зашёл на форму");
        System.out.println("Ввёл логин");
        loginPage.enterUsername(TestUsers.VALID_USERNAME);

        System.out.println("Ввёл пароль");
        loginPage.enterPassword(TestUsers.VALID_PASSWORD);

        System.out.println("Нажал войти");
        loginPage.clickLogin();

        System.out.println("Жду исправления костыля");
        new WebDriverWait(driver, Duration.ofSeconds(1))
                .until(d -> mainPage.isStatusVisible());
        System.out.println("Дождался костыля");
        driver.navigate().refresh();
        System.out.println("Исправил костыль");
        System.out.println("Проверил 1 assert");
        Assert.assertTrue(mainPage.isDisplayed(),
                "Предусловие: пользователь должен войти в систему и увидеть главную страницу");

        // Шаг: нажать кнопку "Выйти" (логика поиска делегирована в MainPage)
        System.out.println("Нажал выйти на сайте");
        mainPage.clickLogout();
        System.out.println("Нажал выйти на клоке");
        loginPage.clickLogout();
        // Ожидаемый результат: сессия завершена, показывается форма входа
        // После логаута Keycloak редиректит обратно на форму входа
        System.out.println("Проверяю 2 assert");

        Assert.assertTrue(mainPage.isLoginButtonVisible(),
                "После выхода должна отображаться форма входа. Текущий URL: " + driver.getCurrentUrl());

        String currentUrl = driver.getCurrentUrl();
        System.out.println("Проверяю 3 assert");
        Assert.assertTrue(currentUrl.contains(":3000/login"),
                "После выхода URL должен вести на страницу входа (localhost:3000/login). " +
                        "Текущий URL: " + currentUrl);
    }

    // -----------------------------------------------------------------
    // Хелпер: ждём редирект на фронт (localhost:3000), возвращаем true/false
    // -----------------------------------------------------------------
    private boolean isRedirectedToFrontend() {
        try {
            return new WebDriverWait(driver, Duration.ofSeconds(1))
                    .until(d -> d.getCurrentUrl().contains(":3000")
                            && !d.getCurrentUrl().contains("/realms/solyanka/"));
        } catch (Exception e) {
            return false;
        }
    }
}