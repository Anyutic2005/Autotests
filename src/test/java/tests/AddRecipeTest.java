package tests;

import base.BaseTest;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;
import pages.AddRecipePage;
import pages.LoginPage;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.UUID;

public class AddRecipeTest extends BaseTest {
    private static final String BASE_URL = System.getenv().getOrDefault("BASE_URL", "http://localhost:3000").replaceAll("/$", "");
    private static final String DESCRIPTION = "Описание тестового рецепта";
    private static final String DUPLICATE_TITLE = "Борщ домашний";
    private static final By CARD = By.cssSelector("article.recipe-card-list:not(.recipe-card-list--skeleton)");
    private static final By CARD_TITLE = By.cssSelector(".recipe-card-list-title");
    private AddRecipePage page;
    private WebDriverWait wait;

    @BeforeMethod(alwaysRun = true)
    public void initPage() {
        wait = new WebDriverWait(driver, Duration.ofSeconds(20));
        new LoginPage(driver).login(
                System.getenv().getOrDefault("RECIPE_TEST_USERNAME", "test4"),
                System.getenv().getOrDefault("RECIPE_TEST_PASSWORD", "test1234"));
        wait.until(ExpectedConditions.urlContains(BASE_URL));
        openForm();
    }

    private void openForm() {
        driver.get(BASE_URL + "/recipes/new");
        page = new AddRecipePage(driver);
        page.waitUntilLoaded();
    }

    private String uniqueTitle() {
        return "Автотест рецепт " + UUID.randomUUID();
    }

    private void fillForm(String title, String description) {
        page.enterTitle(title).enterDescription(description).addIngredient("г", "100");
    }

    private void submitInvalidForm() {
        page.interceptSaveRequests();
        page.clickSave();
        page.waitUntilSaveFinished();
    }

    private void assertNotSubmitted(SoftAssert checks) {
        checks.assertTrue(page.isOpen(), "Форма не должна закрываться");
        checks.assertEquals(page.getSaveAttempts(), 0L, "POST создания рецепта не должен выполняться");
    }

    // Ищем рецепт по всем страницам каталога, а не только среди первых шести.
    private WebElement findRecipeInCatalog(String title) {
        driver.get(BASE_URL + "/recipes");
        wait.until(ExpectedConditions.or(
                ExpectedConditions.presenceOfElementLocated(CARD),
                ExpectedConditions.visibilityOfElementLocated(By.cssSelector(".recipes-not-found"))));
        int currentPage = 1;
        while (true) {
            for (WebElement card : driver.findElements(CARD)) {
                if (title.equals(card.findElement(CARD_TITLE).getText().trim())) return card;
            }
            By next = By.xpath("//button[contains(@class,'pagination-item') and normalize-space(.)='" + (currentPage + 1) + "']");
            if (driver.findElements(next).isEmpty()) return null;
            driver.findElement(next).click();
            currentPage++;
            wait.until(ExpectedConditions.textToBe(By.cssSelector(".pagination-item.is-active"), String.valueOf(currentPage)));
        }
    }

    private void waitForSavedRecipe(String title) {
        wait.until(ExpectedConditions.urlMatches(".*/recipes/\\d+/?$"));
        wait.until(ExpectedConditions.textToBe(By.cssSelector("h1.recipe-title"), title));
    }

    private void assertSaved(String title, boolean withImage) {
        waitForSavedRecipe(title);
        boolean successNotice = driver.findElements(By.cssSelector("[role='status'], [role='alert'], .recipe-editor-notice"))
                .stream().anyMatch(element -> element.isDisplayed() && element.getText().toLowerCase().contains("рецепт создан"));
        WebElement card = findRecipeInCatalog(title);
        Assert.assertNotNull(card, "Новый рецепт отсутствует в каталоге: " + title);
        SoftAssert checks = new SoftAssert();
        List<WebElement> images = card.findElements(By.cssSelector("img.recipe-image"));
        if (withImage) {
            checks.assertFalse(images.isEmpty(),
                    "Рецепт создан, но прикреплённое изображение отсутствует в каталоге: " + title);
            if (!images.isEmpty()) {
                WebElement image = images.get(0);
                ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView({block:'center'});", image);
                try {
                    wait.until(d -> Boolean.TRUE.equals(((JavascriptExecutor) d).executeScript(
                            "return arguments[0].complete && arguments[0].naturalWidth > 0;", image)));
                } catch (TimeoutException e) {
                    checks.fail("Изображение присутствует в карточке, но не загружается: " + title);
                }
            }
        } else {
            checks.assertTrue(images.isEmpty(),
                    "Рецепт без изображения не должен иметь прикреплённое фото");
        }
        checks.assertTrue(successNotice, "Нет уведомления об успешном сохранении рецепта");
        checks.assertAll();
    }

    @Test(description = "TC_RA_001: Успешное добавление рецепта с изображением")
    public void testAddRecipeWithImage() throws Exception {
        String title = uniqueTitle();
        Path image = Files.createTempFile("recipe-photo-", ".png");
        try {
            ImageIO.write(new BufferedImage(64, 64, BufferedImage.TYPE_INT_RGB), "png", image.toFile());
            fillForm(title, DESCRIPTION);
            page.attachImage(image.toAbsolutePath().toString());
            page.clickSave();
            assertSaved(title, true);
        } finally {
            Files.deleteIfExists(image);
        }
    }

    @Test(description = "TC_RA_004: Успешное добавление рецепта без изображения")
    public void testAddRecipeWithoutImage() {
        String title = uniqueTitle();
        fillForm(title, DESCRIPTION);
        page.clickSave();
        assertSaved(title, false);
    }

    @Test(description = "TC_RA_005: Отправка формы с пустыми обязательными полями")
    public void testEmptyRequiredFields() {
        page.addEmptyIngredient();
        submitInvalidForm();
        SoftAssert checks = new SoftAssert();
        checks.assertEquals(page.getTitleError(), "Введите название рецепта");
        checks.assertEquals(page.getDescriptionError(), "Введите описание рецепта");
        checks.assertEquals(page.getProductError(), "Выберите продукт из списка");
        checks.assertEquals(page.getUnitError(), "Укажите единицу измерения");
        checks.assertEquals(page.getAmountError(), "Укажите количество");
        assertNotSubmitted(checks);
        checks.assertAll();
    }

    @Test(description = "TC_RA_006: Валидация названия — только пробелы")
    public void testTitleOnlySpaces() {
        fillForm("   ", DESCRIPTION);
        submitInvalidForm();
        SoftAssert checks = new SoftAssert();
        checks.assertEquals(page.getTitleError(), "Введите название рецепта");
        assertNotSubmitted(checks);
        checks.assertAll();
    }

    @Test(description = "TC_RA_007: Валидация названия — превышение длины")
    public void testTitleTooLong() {
        String prefix = uniqueTitle();
        String title = prefix + "А".repeat(101 - prefix.length());

        fillForm(title, DESCRIPTION);

        String actualTitle = page.getTitleValue();

        Assert.assertEquals(actualTitle.length(), 100,
                "Длина названия должна быть ограничена 100 символами");

        Assert.assertEquals(actualTitle, title.substring(0, 100),
                "Название должно обрезаться до 100 символов");

        page.clickSave();

        waitForSavedRecipe(actualTitle);

        Assert.assertNotNull(findRecipeInCatalog(actualTitle),
                "Рецепт с обрезанным названием должен появиться в каталоге");
    }

    @Test(description = "TC_RA_008: Валидация названия — неуникальное имя")
    public void testDuplicateTitle() {
        // Выполняем предусловие независимо от порядка запуска тестов.
        if (findRecipeInCatalog(DUPLICATE_TITLE) == null) {
            openForm();
            fillForm(DUPLICATE_TITLE, DESCRIPTION);
            page.clickSave();
            waitForSavedRecipe(DUPLICATE_TITLE);
        }
        openForm();
        fillForm(DUPLICATE_TITLE, DESCRIPTION);
        submitInvalidForm();
        SoftAssert checks = new SoftAssert();
        checks.assertEquals(page.getTitleError(), "Рецепт с таким названием уже существует");
        assertNotSubmitted(checks);
        checks.assertAll();
    }

    @Test(description = "TC_RA_009: Валидация описания — только пробелы")
    public void testDescriptionOnlySpaces() {
        fillForm(uniqueTitle(), "   ");
        submitInvalidForm();
        SoftAssert checks = new SoftAssert();
        checks.assertEquals(page.getDescriptionError(), "Введите описание рецепта");
        assertNotSubmitted(checks);
        checks.assertAll();
    }

    @Test(description = "TC_RA_010: Ошибка сохранения на сервере")
    public void testSaveServerError() {
        String title = uniqueTitle();
        fillForm(title, DESCRIPTION);
        page.interceptSaveRequests();
        page.clickSave();
        Assert.assertEquals(page.getServerNotice(), "Не удалось сохранить рецепт. Попробуйте ещё раз");
        Assert.assertEquals(page.getSaveAttempts(), 1L, "Ожидался один запрос на сохранение с ответом 500");
        Assert.assertTrue(page.isOpen(), "При ошибке сохранения форма должна остаться открытой");
        Assert.assertNull(findRecipeInCatalog(title), "Рецепт не должен появиться в каталоге после ошибки");
    }
}
