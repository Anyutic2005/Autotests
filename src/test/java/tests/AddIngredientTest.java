package tests;

import base.BaseTest;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;
import pages.AddRecipePage;
import pages.LoginPage;

import java.time.Duration;
import java.util.UUID;

public class AddIngredientTest extends BaseTest {
    private static final By SIGN_IN = By.xpath("//button[normalize-space(.)='Войти']");
    private static final By KEYCLOAK_FORM = By.id("kc-form-login");
    private AddRecipePage page;

    @BeforeMethod(alwaysRun = true)
    public void openRecipeForm() {
        String baseUrl = System.getenv().getOrDefault("BASE_URL", "http://localhost:3000")
                .replaceAll("/+$", "");
        driver.get(baseUrl + "/recipes/new");
        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(20));
        wait.until(ExpectedConditions.or(
                ExpectedConditions.visibilityOfElementLocated(KEYCLOAK_FORM),
                ExpectedConditions.elementToBeClickable(SIGN_IN)));
        for (WebElement button : driver.findElements(SIGN_IN)) {
            if (button.isDisplayed() && driver.findElements(KEYCLOAK_FORM).isEmpty()) {
                button.click();
                break;
            }
        }
        new LoginPage(driver).login(
                System.getenv().getOrDefault("RECIPE_TEST_USERNAME", "test4"),
                System.getenv().getOrDefault("RECIPE_TEST_PASSWORD", "test1234"));
        page = new AddRecipePage(driver);
        page.waitUntilLoaded();
        page.enterTitle("Автотест ингредиента " + UUID.randomUUID())
                .enterDescription("Рецепт для проверки формы ингредиента");
    }

    @Test(description = "TC_IA_002: Успешное добавление ингредиента в форму")
    public void displaysValidIngredient() {
        page.addIngredient("г", "250");

        Assert.assertFalse(page.getIngredientProduct().isBlank(), "В строке должно быть название продукта");
        Assert.assertNotEquals(page.getIngredientProduct(), "Выбрать из списка…");
        Assert.assertEquals(page.getIngredientAmount(), "250");
        Assert.assertEquals(page.getIngredientUnit(), "г");
        Assert.assertEquals(page.getProductError(), "");
        Assert.assertEquals(page.getAmountError(), "");
        Assert.assertEquals(page.getUnitError(), "");
    }

    @DataProvider
    public Object[][] invalidAmounts() {
        return new Object[][] {
                {"TC_IA_003", "-10", "Введите число, например 250 или 0,5"},
                {"TC_IA_004", "0", "Количество должно быть больше нуля"},
                {"TC_IA_005", "abc", "Введите число, например 250 или 0,5"}
        };
    }

    @Test(dataProvider = "invalidAmounts", description = "TC_IA_003–005: Валидация количества")
    public void rejectsInvalidAmount(String caseId, String amount, String expectedError) {
        page.addIngredient("г", amount);
        submitForValidation();

        Assert.assertEquals(page.getAmountError(), expectedError, caseId + ": ошибка поля «Количество»");
        Assert.assertEquals(page.getSaveAttempts(), 0L, caseId + ": запрос сохранения не должен отправляться");
    }

    @Test(description = "TC_IA_006: Ввод единицы измерения ограничен 50 символами")
    public void limitsUnitInputTo50Characters() {
        String allowedValue = "а".repeat(50);
        page.addIngredient(allowedValue + "б", "250");

        Assert.assertEquals(page.getIngredientUnit(), allowedValue,
                "Поле «Единица измерения» должно сохранить первые 50 символов");
    }

    private void submitForValidation() {
        page.interceptSaveRequests();
        page.clickSave();
        page.waitUntilSaveFinished();
    }
}
