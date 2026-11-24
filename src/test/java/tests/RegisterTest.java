package tests;

import base.BaseTest;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;
import pages.MainPage;
import pages.RegisterPage;

import java.time.Duration;
import java.util.UUID;

public class RegisterTest extends BaseTest {

    private RegisterPage registerPage;

    @BeforeMethod(alwaysRun = true)
    public void initPage() {
        // 1. Просто открываем главную. Фронтенд сам перекинет нас на Keycloak.
        driver.get("http://localhost:3000");

        // 2. Ждем, пока мы не окажемся на Keycloak (URL содержит /realms/)
        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(10));
        wait.until(ExpectedConditions.urlContains("/realms/"));

        // 3. Теперь мы на странице входа Keycloak. Ищем ссылку "Зарегистрироваться".
        By registerLinkLocator = By.linkText("Зарегистрироваться");

        try {
            wait.until(ExpectedConditions.elementToBeClickable(registerLinkLocator)).click();
        } catch (Exception e) {
            throw new RuntimeException("Не удалось найти ссылку 'Зарегистрироваться' на странице входа Keycloak. " +
                    "Проверьте URL: " + driver.getCurrentUrl(), e);
        }

        // 4. Теперь мы на форме регистрации. Инициализируем Page Object.
        registerPage = new RegisterPage(driver);
    }

    private String uniqueUser() {
        return "user_" + UUID.randomUUID().toString().substring(0, 8);
    }
    private String uniqueEmail() {
        return uniqueUser() + "@test.com";
    }
    private String validPassword() {
        return "ValidPass123";
    }

    // --- TC_REG_001: Успешная регистрация ---
    @Test(description = "TC_REG_001: Успешная регистрация пользователя в системе")
    public void testSuccessfulRegistration() {
        registerPage.enterEmail(uniqueEmail())
                .enterUsername(uniqueUser())
                .enterPassword(validPassword())
                .enterConfirmPassword(validPassword())
                .clickRegister();

        // Ждем редиректа на фронтенд (уходим с Keycloak)
        new WebDriverWait(driver, Duration.ofSeconds(10))
                .until(ExpectedConditions.urlContains("localhost:3000"));

        Assert.assertTrue(driver.getCurrentUrl().contains("localhost:3000"),
                "Пользователь должен быть перенаправлен на главную");
    }

    // --- TC_REG_002: Маска пароля ---
    @Test(description = "TC_REG_002: Отображение маски при вводе пароля")
    public void testPasswordFieldIsMasked() {
        registerPage.enterPassword("secret123");
        registerPage.enterConfirmPassword("secret123");

        Assert.assertEquals(registerPage.getPasswordFieldType(), "password");
        Assert.assertEquals(registerPage.getConfirmPasswordFieldType(), "password");
    }

    // --- TC_REG_003: Пустые поля ---
    @Test(description = "TC_REG_003: Регистрация с пустыми полями")
    public void testEmptyFields() {
        registerPage.clickRegister();

        Assert.assertTrue(registerPage.isErrorDisplayed(registerPage.getEmailError()),
                "Должна быть ошибка под полем Email");
    }

    // --- TC_REG_004: Короткий пароль ---
    @Test(description = "TC_REG_004: Валидация пароля - минимальная длина")
    public void testPasswordTooShort() {
        registerPage.enterEmail(uniqueEmail())
                .enterUsername(uniqueUser())
                .enterPassword("short")
                .enterConfirmPassword("short")
                .clickRegister();

        Assert.assertTrue(registerPage.isErrorDisplayed(registerPage.getPasswordError()),
                "Должна быть ошибка под полем Пароль (слишком короткий)");
    }

    // --- TC_REG_005: Только цифры ---
    @Test(description = "TC_REG_005: Валидация пароля - наличие букв")
    public void testPasswordOnlyDigits() {
        registerPage.enterEmail(uniqueEmail())
                .enterUsername(uniqueUser())
                .enterPassword("123456789")
                .enterConfirmPassword("123456789")
                .clickRegister();

        Assert.assertTrue(registerPage.isErrorDisplayed(registerPage.getPasswordError()),
                "Должна быть ошибка под полем Пароль (нет букв)");
    }

    // --- TC_REG_006: Только буквы ---
    @Test(description = "TC_REG_006: Валидация пароля - наличие цифр")
    public void testPasswordOnlyLetters() {
        registerPage.enterEmail(uniqueEmail())
                .enterUsername(uniqueUser())
                .enterPassword("OnlyLetters")
                .enterConfirmPassword("OnlyLetters")
                .clickRegister();

        Assert.assertTrue(registerPage.isErrorDisplayed(registerPage.getPasswordError()),
                "Должна быть ошибка под полем Пароль (нет цифр)");
    }

    // --- TC_REG_007: Неверный Email ---
    @Test(description = "TC_REG_007: Валидация формата Email")
    public void testInvalidEmailFormat() {
        registerPage.enterEmail("invalid-email")
                .enterUsername(uniqueUser())
                .enterPassword(validPassword())
                .enterConfirmPassword(validPassword())
                .clickRegister();

        Assert.assertTrue(registerPage.isErrorDisplayed(registerPage.getEmailError()),
                "Должна быть ошибка под полем Email (неверный формат)");
    }

    // --- TC_REG_008: Существующий логин ---
    @Test(description = "TC_REG_008: Регистрация с уже существующим логином")
    public void testExistingUsername() {
        registerPage.enterEmail(uniqueEmail())
                .enterUsername("test_user") // Убедитесь, что этот логин есть в БД
                .enterPassword(validPassword())
                .enterConfirmPassword(validPassword())
                .clickRegister();

        Assert.assertTrue(registerPage.isErrorDisplayed(registerPage.getUsernameError()),
                "Должна быть ошибка под полем Логин (уже занят)");
    }

    // --- TC_REG_009: Существующий Email ---
    @Test(description = "TC_REG_009: Регистрация с уже существующим Email")
    public void testExistingEmail() {
        registerPage.enterEmail("test_user@gmail.com") // Убедитесь, что этот email есть в БД
                .enterUsername(uniqueUser())
                .enterPassword(validPassword())
                .enterConfirmPassword(validPassword())
                .clickRegister();

        Assert.assertTrue(registerPage.isErrorDisplayed(registerPage.getEmailError()),
                "Должна быть ошибка под полем Email (уже занят)");
    }

    // --- TC_REG_010: Переход на форму входа ---
    @Test(description = "TC_REG_010: Переход на форму входа")
    public void testNavigateToLogin() {
        registerPage.clickLoginLink();

        try {
            new WebDriverWait(driver, Duration.ofSeconds(5))
                    .until(ExpectedConditions.not(ExpectedConditions.urlContains("registration")));
        } catch (Exception e) {
            Assert.fail("Не дождались перехода на страницу входа. Текущий URL: " + driver.getCurrentUrl());
        }

        String currentUrl = driver.getCurrentUrl();
        Assert.assertTrue(currentUrl.contains("/login-actions/authenticate") || currentUrl.contains("/realms/"),
                "Должен произойти переход на страницу входа. Текущий URL: " + currentUrl);
    }

    // --- TC_REG_012: Логин совпадает с Email ---
    @Test(description = "TC_REG_012: Совпадение логина и email")
    public void testUsernameEqualsEmail() {
        String sameValue = uniqueEmail();
        registerPage.enterEmail(sameValue)
                .enterUsername(sameValue)
                .enterPassword(validPassword())
                .enterConfirmPassword(validPassword())
                .clickRegister();

        // Ошибка может появиться под любым из этих полей
        Assert.assertTrue(registerPage.isErrorDisplayed(registerPage.getUsernameError())
                        || registerPage.isErrorDisplayed(registerPage.getEmailError()),
                "Должна быть ошибка о совпадении логина и email");
    }

    // --- TC_REG_013: Пароли не совпадают ---
    @Test(description = "TC_REG_013: Несовпадение пароля и подтверждения")
    public void testPasswordsDoNotMatch() {
        registerPage.enterEmail(uniqueEmail())
                .enterUsername(uniqueUser())
                .enterPassword("Password123")
                .enterConfirmPassword("Different123")
                .clickRegister();

        Assert.assertTrue(registerPage.isErrorDisplayed(registerPage.getConfirmPasswordError()),
                "Должна быть ошибка под полем Подтверждения пароля");
    }
}