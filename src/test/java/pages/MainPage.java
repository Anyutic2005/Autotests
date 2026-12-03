package pages;

import org.openqa.selenium.By;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;
import org.openqa.selenium.support.PageFactory;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;

public class MainPage {

    private final WebDriver driver;
    private final WebDriverWait wait;

    @FindBy(id = "root")
    private WebElement rootElement;

    // Точный локатор кнопки выхода
    @FindBy(css = "button.site-header__logout")
    private WebElement logoutButton;

    @FindBy(id = "login-btn")
    private WebElement loginButton;

    @FindBy(id = "status")
    private WebElement statusMessage;

    public MainPage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(15));
        PageFactory.initElements(driver, this);
    }

    /**
     * Проверяет, что мы находимся на главной странице.
     * Отличным признаком загрузки главной является наличие кнопки выхода.
     */
    public boolean isDisplayed() {
        try {
            wait.until(ExpectedConditions.visibilityOf(logoutButton));
            return logoutButton.isDisplayed();
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Нажимает кнопку выхода.
     */
    public void clickLogout() {
        try {
            wait.until(ExpectedConditions.elementToBeClickable(logoutButton)).click();
        } catch (TimeoutException e) {
            throw new RuntimeException("Кнопка выхода не найдена или недоступна для клика. " +
                    "Текущий URL: " + driver.getCurrentUrl(), e);
        }

        // Ждем, пока произойдет редирект обратно на Keycloak (форма входа)
        try {
            wait.until(ExpectedConditions.or(
                    ExpectedConditions.urlContains("/realms/solyanka/"),
                    ExpectedConditions.urlContains("/login")
            ));
        } catch (Exception ignored) {
            // Продолжаем, если за 15 секунд не редиректнуло (проверим в тесте)
        }
    }

    /**
     * Нажимает кнопку входа на фронтенде и ждет инициации редиректа на Keycloak.
     */
    public void clickLogin() {
        try {
            // Ждем, пока кнопка станет видимой и кликабельной
            wait.until(ExpectedConditions.visibilityOf(loginButton));
            wait.until(ExpectedConditions.elementToBeClickable(loginButton)).click();
        } catch (TimeoutException e) {
            throw new RuntimeException("Кнопка входа (login-btn) не найдена или недоступна для клика. " +
                    "Текущий URL: " + driver.getCurrentUrl(), e);
        }

        // Так как это SPA, после клика JS начнет редирект на Keycloak.
        // Ждем, пока URL изменится на Keycloak (появится /realms/solyanka/).
        try {
            wait.until(ExpectedConditions.urlContains("/realms/solyanka/"));
        } catch (Exception ignored) {
            // Если за 15 секунд редирект не произошел, тест продолжит работу,
            // и следующий шаг (например, ввод логина в Keycloak) упадет с понятной ошибкой.
        }
    }

    public boolean isStatusVisible(){
        return statusMessage.isDisplayed();
    }

    public boolean isLoginButtonVisible() {
        return loginButton.isDisplayed();
    }


}