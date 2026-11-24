package pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;
import org.openqa.selenium.support.PageFactory;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;

public class RegisterPage {

    private final WebDriver driver;
    private final WebDriverWait wait;

    // Поля ввода
    @FindBy(id = "email")
    private WebElement emailInput;

    @FindBy(id = "username")
    private WebElement usernameInput;

    @FindBy(id = "password")
    private WebElement passwordInput;

    @FindBy(id = "password-confirm")
    private WebElement confirmPasswordInput;

    @FindBy(id = "register-submit")
    private WebElement registerButton;

    // Блоки ошибок под каждым полем
    @FindBy(id = "error-email")
    private WebElement emailError;

    @FindBy(id = "error-username")
    private WebElement usernameError;

    @FindBy(id = "error-password")
    private WebElement passwordError;

    @FindBy(id = "error-password-confirm")
    private WebElement confirmPasswordError;

    // Ссылка "Уже есть аккаунт? Войти"
    @FindBy(xpath = "//*[contains(text(), 'Уже есть аккаунт')]")
    private WebElement loginLink;

    public RegisterPage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(10));
        PageFactory.initElements(driver, this);
    }

    public RegisterPage enterEmail(String email) {
        wait.until(ExpectedConditions.visibilityOf(emailInput));
        emailInput.clear();
        emailInput.sendKeys(email);
        return this;
    }

    public RegisterPage enterUsername(String username) {
        wait.until(ExpectedConditions.visibilityOf(usernameInput));
        usernameInput.clear();
        usernameInput.sendKeys(username);
        return this;
    }

    public RegisterPage enterPassword(String password) {
        wait.until(ExpectedConditions.visibilityOf(passwordInput));
        passwordInput.clear();
        passwordInput.sendKeys(password);
        return this;
    }

    public RegisterPage enterConfirmPassword(String password) {
        wait.until(ExpectedConditions.visibilityOf(confirmPasswordInput));
        confirmPasswordInput.clear();
        confirmPasswordInput.sendKeys(password);
        return this;
    }

    public void clickRegister() {
        wait.until(ExpectedConditions.elementToBeClickable(registerButton)).click();
    }

    public void clickLoginLink() {
        wait.until(ExpectedConditions.elementToBeClickable(loginLink)).click();
    }

    public boolean isErrorDisplayed(WebElement errorElement) {
        try {
            wait.until(ExpectedConditions.visibilityOf(errorElement));
            return errorElement.isDisplayed();
        } catch (Exception e) {
            return false;
        }
    }

    public WebElement getEmailError() { return emailError; }
    public WebElement getUsernameError() { return usernameError; }
    public WebElement getPasswordError() { return passwordError; }
    public WebElement getConfirmPasswordError() { return confirmPasswordError; }

    public String getPasswordFieldType() {
        return passwordInput.getAttribute("type");
    }

    public String getConfirmPasswordFieldType() {
        return confirmPasswordInput.getAttribute("type");
    }
}