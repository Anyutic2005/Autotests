package pages;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.List;

public class AddRecipePage {
    private static final By TITLE = By.id("recipe-title");
    private static final By DESCRIPTION = By.id("recipe-description");
    private static final By SAVE = By.cssSelector(".recipe-editor-actions button[type='submit']");
    private static final By ROW = By.cssSelector(".ingf__row");
    private static final By ADD = By.cssSelector(".ingf__add");
    private static final By PRODUCT = By.cssSelector(".ingf__picker");
    private static final By UNIT = By.cssSelector("select.ingf__field, input[id$='-unit']");
    private static final By AMOUNT = By.cssSelector("input.ingf__field:not([id$='-unit'])");
    private static final By PHOTO = By.cssSelector("input[type='file'][aria-label='Фото блюда']");
    private static final By NOTICE = By.cssSelector(".recipe-editor-notice");
    private final WebDriver driver;
    private final WebDriverWait wait;

    public AddRecipePage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(15));
    }

    public void waitUntilLoaded() {
        wait.until(ExpectedConditions.visibilityOfElementLocated(TITLE));
    }

    private void type(By locator, String value) {
        WebElement input = wait.until(ExpectedConditions.visibilityOfElementLocated(locator));
        input.clear();
        input.sendKeys(value);
    }

    public AddRecipePage enterTitle(String title) {
        type(TITLE, title);
        return this;
    }

    public AddRecipePage enterDescription(String description) {
        type(DESCRIPTION, description);
        return this;
    }

    public AddRecipePage attachImage(String path) {
        wait.until(ExpectedConditions.presenceOfElementLocated(PHOTO)).sendKeys(path);
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector(".recipe-photo-preview")));
        return this;
    }

    public AddRecipePage addEmptyIngredient() {
        int count = driver.findElements(ROW).size();
        wait.until(ExpectedConditions.elementToBeClickable(ADD)).click();
        wait.until(ExpectedConditions.numberOfElementsToBe(ROW, count + 1));
        return this;
    }

    public AddRecipePage addIngredient(String unit, String amount) {
        addEmptyIngredient();
        int index = driver.findElements(ROW).size() - 1;
        driver.findElements(ROW).get(index).findElement(PRODUCT).click();
        // Выбираем существующий продукт из каталога, не привязываясь к наполнению БД.
        wait.until(ExpectedConditions.elementToBeClickable(
                By.cssSelector("[role='dialog'] .product-option"))).click();
        wait.until(ExpectedConditions.invisibilityOfElementLocated(By.cssSelector("[role='dialog']")));
        WebElement row = driver.findElements(ROW).get(index);
        row.findElement(AMOUNT).sendKeys(amount);
        WebElement unitField = row.findElement(UNIT);
        if ("select".equals(unitField.getTagName())) {
            new Select(unitField).selectByVisibleText(unit);
        } else {
            unitField.sendKeys(unit);
        }
        return this;
    }

    public String getIngredientProduct() {
        return driver.findElement(ROW).findElement(PRODUCT).getText();
    }

    public String getIngredientAmount() {
        return driver.findElement(ROW).findElement(AMOUNT).getDomProperty("value");
    }

    public String getIngredientUnit() {
        WebElement field = driver.findElement(ROW).findElement(UNIT);
        if ("select".equals(field.getTagName())) {
            return new Select(field).getFirstSelectedOption().getText();
        }
        return field.getDomProperty("value");
    }

    public void clickSave() {
        wait.until(ExpectedConditions.elementToBeClickable(SAVE)).click();
    }

    public void waitUntilSaveFinished() {
        wait.until(ExpectedConditions.elementToBeClickable(SAVE));
    }

    public String getTitleValue() {
        return driver.findElement(TITLE).getDomProperty("value");
    }

    public String getTitleError() { return fieldError(driver.findElement(TITLE)); }
    public String getDescriptionError() { return fieldError(driver.findElement(DESCRIPTION)); }
    public String getProductError() { return ingredientError(PRODUCT); }
    public String getUnitError() { return ingredientError(UNIT); }
    public String getAmountError() { return ingredientError(AMOUNT); }

    private String ingredientError(By locator) {
        List<WebElement> rows = driver.findElements(ROW);
        return rows.isEmpty() ? "" : fieldError(rows.get(0).findElement(locator));
    }

    private String fieldError(WebElement field) {
        if (!"true".equals(field.getDomAttribute("aria-invalid"))) return "";
        String id = field.getDomAttribute("aria-describedby");
        if (id == null) return "";
        return driver.findElements(By.id(id)).stream()
                .filter(WebElement::isDisplayed).map(WebElement::getText).findFirst().orElse("");
    }

    public String getServerNotice() {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(NOTICE)).getText();
    }

    public boolean isOpen() {
        return driver.getCurrentUrl().endsWith("/recipes/new") && !driver.findElements(TITLE).isEmpty();
    }

    // Изолированная имитация ответа API только в данном браузере. GET-запросы,
    // Keycloak и Docker продолжают работать без изменений.
    public void interceptSaveRequests() {
        ((JavascriptExecutor) driver).executeScript("""
                const original = window.fetch.bind(window);
                window.recipeSaveAttempts = 0;
                window.fetch = function(input, init) {
                    const url = new URL(input instanceof Request ? input.url : input, location.href);
                    const method = (init?.method || (input instanceof Request ? input.method : 'GET')).toUpperCase();
                    if (method === 'POST' && url.pathname === '/api/v1/recipes') {
                        window.recipeSaveAttempts++;
                        return Promise.resolve(new Response('{}', {status: 500,
                            headers: {'Content-Type': 'application/json'}}));
                    }
                    return original(input, init);
                };
                """);
    }

    public long getSaveAttempts() {
        return ((Number) ((JavascriptExecutor) driver).executeScript("return window.recipeSaveAttempts;")).longValue();
    }
}
