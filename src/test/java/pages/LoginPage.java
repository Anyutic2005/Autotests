package pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;
import org.openqa.selenium.support.PageFactory;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;

/**
 * Page Object для страницы логина Keycloak (realm: solyanka).
 * Соответствует HTML, отдаваемому Keycloak по адресу
 * http://keycloak:9090/realms/solyanka/protocol/openid-connect/auth?...
 */
public class LoginPage {

    private final WebDriver driver;
    private final WebDriverWait wait;

    @FindBy(id = "username")
    private WebElement usernameInput;

    @FindBy(id = "password")
    private WebElement passwordInput;

    @FindBy(id = "kc-login")
    private WebElement loginButton;

    @FindBy(id = "kc-logout")
    private WebElement logoutButton;

    @FindBy(id = "kc-page-title")
    private WebElement pageTitle;

    @FindBy(id = "rememberMe")
    private WebElement rememberMeCheckbox;

    // Появляется в Keycloak при неудачном логине. В присланном HTML отсутствует
    // (страница открыта «с нуля»), но рендерится при ошибке — поэтому wait с try/catch.
    @FindBy(id = "input-error")
    private WebElement errorMessage;

    @FindBy(id = "kc-form-login")
    private WebElement loginForm;

    public LoginPage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(15));
        PageFactory.initElements(driver, this);
    }

    // ----- Действия -----

    public LoginPage enterUsername(String username) {
        wait.until(ExpectedConditions.visibilityOf(usernameInput));
        usernameInput.clear();
        usernameInput.sendKeys(username);
        return this;
    }

    public LoginPage enterPassword(String password) {
        wait.until(ExpectedConditions.visibilityOf(passwordInput));
        passwordInput.clear();
        passwordInput.sendKeys(password);
        return this;
    }

    public void clickLogin() {
        wait.until(ExpectedConditions.elementToBeClickable(loginButton));
        loginButton.click();
        // После submit Keycloak выполняет POST на keycloak:9090.
        // Ждём, пока форма исчезнет (успех → редирект на фронт, ошибка → форма с #input-error).
        wait.until(ExpectedConditions.or(
                // Успех: формы нет, ушли на фронт
                ExpectedConditions.invisibilityOfElementLocated(By.id("kc-form-login")),
                // Ошибка: форма есть, но появился #input-error
                ExpectedConditions.visibilityOfElementLocated(By.id("input-error"))
        ));
    }

    public void clickLogout(){
        wait.until(ExpectedConditions.elementToBeClickable(logoutButton));
        logoutButton.click();
        try{
            wait.until(ExpectedConditions.invisibilityOf(logoutButton));
        } catch (Exception ignored) {

        }
    }

    /**
     * Фасадный метод: логин + пароль + клик.
     */
    public void login(String username, String password) {
        enterUsername(username);
        enterPassword(password);
        clickLogin();
    }

    public void togglePasswordVisibility() {
        WebElement toggle = wait.until(ExpectedConditions.elementToBeClickable(
                By.cssSelector("[data-password-toggle]")));
        toggle.click();
    }

    public void setRememberMe(boolean checked) {
        wait.until(ExpectedConditions.visibilityOf(rememberMeCheckbox));
        if (rememberMeCheckbox.isSelected() != checked) {
            rememberMeCheckbox.click();
        }
    }

    // ----- Проверки состояния -----

    public String getPasswordFieldType() {
        wait.until(ExpectedConditions.visibilityOf(passwordInput));
        return passwordInput.getAttribute("type");
    }

    public String getPageTitleText() {
        wait.until(ExpectedConditions.visibilityOf(pageTitle));
        return pageTitle.getText().trim();
    }

    public boolean isLoginFormVisible() {
        try {
            wait.until(ExpectedConditions.visibilityOf(loginForm));
            return loginForm.isDisplayed();
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Возвращает текст ошибки, если она появилась.
     * В HTML ошибки нет изначально — Keycloak вставляет #input-error при неудаче.
     * Если ошибки нет — бросает TimeoutException (это ожидаемо для позитивных тестов).
     */
    public String getErrorMessage() {
        wait.until(ExpectedConditions.visibilityOf(errorMessage));
        return errorMessage.getText().trim();
    }

    /**
     * Не бросающее исключение ожидание ошибки — удобно для assertFalse/assertTrue.
     */
    public boolean isErrorMessageDisplayed() {
        try {
            wait.until(ExpectedConditions.visibilityOf(errorMessage));
            return errorMessage.isDisplayed();
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Проверка, что мы всё ещё на странице Keycloak (URL содержит /realms/solyanka/).
     */
    public boolean isOnKeycloakLoginPage() {
        try {
            wait.until(ExpectedConditions.urlContains("/realms/solyanka/"));
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}