package pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;
import org.openqa.selenium.support.PageFactory;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.List;

public class RecipePage {

    private final WebDriver driver;
    private final WebDriverWait wait;

    // --- Элементы страницы ---

    // Контейнер, в котором лежат карточки (например, div.recipe-list или div.recipes-grid)
    @FindBy(css = ".recipe-list, .recipes-grid, #recipe-container")
    private WebElement recipeListContainer;

    // Сами карточки рецептов
    @FindBy(css = ".recipe-card, .recipe-item")
    private List<WebElement> recipeCards;

    // Сообщение "Рецепты не найдены"
    @FindBy(xpath = "//*[contains(text(), 'Рецепты не найдены') or contains(text(), 'Ничего не найдено')]")
    private WebElement emptyMessage;

    // Видимый текст сообщения об ошибке загрузки.
    private static final String ERROR_MESSAGE = "Что-то пошло не так";

    // Пагинация
    @FindBy(css = ".pagination__next, button.next-page, a[aria-label='Next']")
    private WebElement nextPageButton;

    @FindBy(css = ".pagination__active, .current-page, .page-item.active")
    private WebElement activePageElement;

    public RecipePage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(20)); // Увеличили до 20
        PageFactory.initElements(driver, this);
    }


    // --- Методы ---

    /**
     * Проверяет, что страница загрузилась и на ней есть карточки
     */

    public boolean isRecipeListDisplayed() {
        try {
            // Ждем появления хотя бы одной карточки
            wait.until(ExpectedConditions.presenceOfElementLocated(
                    org.openqa.selenium.By.cssSelector("article.recipe-card-list")));

            // Ждем, пока внутри появится текст (как мы обсуждали ранее)
            wait.until(d -> {
                try {
                    org.openqa.selenium.WebElement firstCard = d.findElement(
                            org.openqa.selenium.By.cssSelector("article.recipe-card-list"));
                    org.openqa.selenium.WebElement title = firstCard.findElement(
                            org.openqa.selenium.By.cssSelector(".recipe-card-list-title"));
                    return !title.getText().trim().isEmpty();
                } catch (Exception e) {
                    return false;
                }
            });
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public int getRecipeCount() {
        // Каждый раз ищем элементы заново через driver.findElements
        return driver.findElements(org.openqa.selenium.By.cssSelector("article.recipe-card-list")).size();
    }

    /**
     * Проверяет, что отображается сообщение о пустом списке
     */
    public boolean isEmptyMessageDisplayed() {
        try {
            wait.until(ExpectedConditions.visibilityOf(emptyMessage));
            return emptyMessage.isDisplayed();
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Проверяет, что отображается сообщение об ошибке
     */
    public boolean isErrorMessageDisplayed() {
        try {
            return wait.until(d -> d.findElement(By.tagName("body"))
                    .getText().contains(ERROR_MESSAGE));
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Нажимает кнопку "Следующая страница" в пагинации
     */
    public void clickNextPage() {
        wait.until(ExpectedConditions.elementToBeClickable(nextPageButton)).click();
        // Ждем, пока страница обновится (карточки перезагрузятся)
        try { Thread.sleep(1000); } catch (InterruptedException e) {}
    }

    public String getActivePageNumber() {
        wait.until(ExpectedConditions.visibilityOf(activePageElement));
        return activePageElement.getText().trim();
    }

    public boolean isRecipeListLoadedWithData() {
        try {
            // 1. Ждем, пока в DOM появятся элементы карточек
            wait.until(ExpectedConditions.presenceOfElementLocated(
                    org.openqa.selenium.By.cssSelector("article.recipe-card-list")));

            // 2. Ждем, пока заголовок (h2) внутри первой карточки не получит текст
            // Это гарантирует, что данные с API уже пришли и отрисовались
            wait.until(d -> {
                try {
                    org.openqa.selenium.WebElement firstCard = d.findElement(
                            org.openqa.selenium.By.cssSelector("article.recipe-card-list"));
                    org.openqa.selenium.WebElement title = firstCard.findElement(
                            org.openqa.selenium.By.cssSelector(".recipe-card-list-title"));
                    return !title.getText().trim().isEmpty();
                } catch (Exception e) {
                    return false; // Если элемента еще нет — продолжаем ждать
                }
            });

            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public boolean isPaginationVisible() {
        try {
            return nextPageButton.isDisplayed();
        } catch (Exception e) {
            return false; // Кнопки нет
        }
    }
}
