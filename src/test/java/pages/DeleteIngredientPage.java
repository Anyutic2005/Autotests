package pages;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;

public class DeleteIngredientPage {
    private static final By ROW = By.cssSelector(".ingf--editable .ingf__row");
    private static final By REMOVE = By.cssSelector(".ingf__remove");
    private static final By DIALOG = By.cssSelector("dialog.delete-dialog[open]");
    private static final By DIALOG_TITLE = By.cssSelector("dialog.delete-dialog[open] h2");
    private static final By SUCCESS = By.cssSelector("[role='status'].ingredient-notice");
    private static final By ERROR = By.cssSelector(".recipe-editor-notice[role='alert']");
    private final WebDriver driver;
    private final WebDriverWait wait;

    public DeleteIngredientPage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(20));
    }

    public String openConfirmation() {
        wait.until(ExpectedConditions.elementToBeClickable(
                By.cssSelector(".ingf--editable .ingf__row .ingf__remove"))).click();
        return wait.until(ExpectedConditions.visibilityOfElementLocated(DIALOG_TITLE)).getText();
    }

    public void confirm() {
        closeConfirmation("Удалить");
    }

    public void cancel() {
        closeConfirmation("Отмена");
    }

    private void closeConfirmation(String action) {
        By button = By.xpath("//dialog[@open and contains(@class,'delete-dialog')]"
                + "//button[normalize-space(.)='" + action + "']");
        wait.until(ExpectedConditions.elementToBeClickable(button)).click();
        wait.until(ExpectedConditions.invisibilityOfElementLocated(DIALOG));
    }

    public String waitForSuccess() {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(SUCCESS)).getText();
    }

    public String waitForError() {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(ERROR)).getText();
    }

    public void waitForRemoval() {
        wait.until(ExpectedConditions.numberOfElementsToBe(ROW, 0));
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector(".ingf--editable .ingf__empty")));
    }

    public String waitForIngredient() {
        wait.until(ExpectedConditions.numberOfElementsToBe(ROW, 1));
        WebElement row = wait.until(ExpectedConditions.visibilityOfElementLocated(ROW));
        wait.until(ExpectedConditions.elementToBeClickable(row.findElement(REMOVE)));
        return row.findElement(By.cssSelector(".ingf__picker")).getText();
    }

    public void failDeleteRequests(String recipeId) {
        ((JavascriptExecutor) driver).executeScript("""
                const recipeId = arguments[0];
                const endpoint = new RegExp('^/api/v1/recipes/' + recipeId + '/ingredients/[0-9]+$');
                const original = window.fetch.bind(window);
                window.ingredientDeleteAttempts = 0;
                window.fetch = function(input, init) {
                    const url = new URL(input instanceof Request ? input.url : input, location.href);
                    const method = (init?.method || (input instanceof Request ? input.method : 'GET')).toUpperCase();
                    if (method === 'DELETE' && endpoint.test(url.pathname)) {
                        window.ingredientDeleteAttempts++;
                        return Promise.resolve(new Response(null, {status: 500}));
                    }
                    return original(input, init);
                };
                """, recipeId);
    }

    public long getDeleteAttempts() {
        return ((Number) ((JavascriptExecutor) driver)
                .executeScript("return window.ingredientDeleteAttempts;")).longValue();
    }
}
