package tests;

import base.BaseTest;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;
import pages.AddRecipePage;
import pages.DeleteIngredientPage;
import pages.LoginPage;

import java.time.Duration;
import java.util.UUID;

public class DeleteIngredientTest extends BaseTest {
    private static final By RECIPE_TITLE = By.cssSelector("h1.recipe-title");
    private static final String CONFIRMATION = "Подтвердите удаление ингредиента";
    private DeleteIngredientPage page;
    private WebDriverWait wait;
    private String recipeUrl;
    private String product;

    @BeforeMethod(alwaysRun = true)
    public void createRecipeAndOpenEditor() {
        recipeUrl = null;
        wait = new WebDriverWait(driver, Duration.ofSeconds(20));
        String baseUrl = System.getenv().getOrDefault("BASE_URL", "http://localhost:3000")
                .replaceAll("/+$", "");
        driver.get(baseUrl + "/recipes/new");
        By loginForm = By.id("kc-form-login");
        By signIn = By.xpath("//button[normalize-space(.)='Войти']");
        wait.until(ExpectedConditions.or(ExpectedConditions.visibilityOfElementLocated(loginForm),
                ExpectedConditions.elementToBeClickable(signIn)));
        if (driver.findElements(loginForm).isEmpty()) {
            for (WebElement button : driver.findElements(signIn)) {
                if (button.isDisplayed()) {
                    button.click();
                    break;
                }
            }
        }
        new LoginPage(driver).login(
                System.getenv().getOrDefault("RECIPE_TEST_USERNAME", "test4"),
                System.getenv().getOrDefault("RECIPE_TEST_PASSWORD", "test1234"));

        AddRecipePage createPage = new AddRecipePage(driver);
        createPage.waitUntilLoaded();
        String title = "Автотест удаления ингредиента " + UUID.randomUUID();
        createPage.enterTitle(title).enterDescription("Рецепт для проверки удаления ингредиента")
                .addIngredient("г", "250");
        product = createPage.getIngredientProduct();
        createPage.clickSave();
        wait.until(ExpectedConditions.urlMatches(".*/recipes/[0-9]+$"));
        wait.until(ExpectedConditions.textToBe(RECIPE_TITLE, title));
        recipeUrl = driver.getCurrentUrl();
        wait.until(ExpectedConditions.elementToBeClickable(By.cssSelector(".top-actions .btn-edit"))).click();
        page = new DeleteIngredientPage(driver);
        Assert.assertEquals(page.waitForIngredient(), product, "В редакторе должен быть сохранённый ингредиент");
    }

    @Test(description = "TC_DI_001: Успешное удаление ингредиента")
    public void deletesIngredientAfterConfirmation() {
        Assert.assertEquals(page.openConfirmation(), CONFIRMATION);
        page.confirm();

        Assert.assertEquals(page.waitForSuccess(), "Ингредиент удалён");
        page.waitForRemoval();
        driver.navigate().refresh();
        page.waitForRemoval();
    }

    @Test(description = "TC_DI_002: Отмена удаления ингредиента")
    public void keepsIngredientWhenDeletionIsCancelled() {
        page.failDeleteRequests(recipeId());
        Assert.assertEquals(page.openConfirmation(), CONFIRMATION);
        page.cancel();

        Assert.assertEquals(page.waitForIngredient(), product);
        Assert.assertEquals(page.getDeleteAttempts(), 0L, "При отмене запрос DELETE не должен отправляться");
    }

    @Test(description = "TC_DI_003: Ошибка удаления ингредиента на сервере")
    public void keepsIngredientWhenServerReturns500() {
        page.failDeleteRequests(recipeId());
        Assert.assertEquals(page.openConfirmation(), CONFIRMATION);
        page.confirm();

        Assert.assertEquals(page.waitForError(), "Не удалось выполнить запрос (HTTP 500)");
        Assert.assertEquals(page.getDeleteAttempts(), 1L, "Ожидался один запрос DELETE");
        Assert.assertEquals(page.waitForIngredient(), product);
    }

    @Test(description = "TC_DI_004: Запрет сохранения рецепта без ингредиентов")
    public void rejectsSavingRecipeWithoutIngredients() {
        String editorUrl = driver.getCurrentUrl();
        Assert.assertEquals(page.openConfirmation(), CONFIRMATION);
        page.confirm();
        page.waitForRemoval();

        new AddRecipePage(driver).clickSave();

        By ingredientError = By.cssSelector(".ingf--editable [role='alert']");
        String expectedMessage = "Добавьте хотя бы один ингредиент";
        wait.until(ExpectedConditions.or(
                ExpectedConditions.not(ExpectedConditions.urlToBe(editorUrl)),
                ExpectedConditions.textToBe(ingredientError, expectedMessage)));
        Assert.assertEquals(driver.getCurrentUrl(), editorUrl,
                "Рецепт без ингредиентов сохранился, редактор закрылся");
        Assert.assertEquals(wait.until(ExpectedConditions.visibilityOfElementLocated(ingredientError)).getText(),
                expectedMessage, "Редактор должен сообщить, что нужен хотя бы один ингредиент");
    }

    private String recipeId() {
        return recipeUrl.substring(recipeUrl.lastIndexOf('/') + 1);
    }

    @AfterMethod(alwaysRun = true)
    public void removeTestRecipe() {
        if (recipeUrl == null) {
            return;
        }
        driver.get(recipeUrl);
        wait.until(ExpectedConditions.elementToBeClickable(By.cssSelector(".top-actions .btn-delete"))).click();
        wait.until(ExpectedConditions.elementToBeClickable(
                By.xpath("//dialog[@open]//button[normalize-space(.)='Удалить']"))).click();
        wait.until(ExpectedConditions.urlMatches(".*/recipes/?$"));
    }
}
