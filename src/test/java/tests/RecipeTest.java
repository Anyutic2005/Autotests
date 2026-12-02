package tests;

import base.BaseTest;
import com.github.tomakehurst.wiremock.WireMockServer;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;
import pages.LoginPage;
import pages.RecipePage;

import java.io.File;
import java.time.Duration;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;

public class RecipeTest extends BaseTest {

    private RecipePage recipePage;
    private WireMockServer wireMockServer;

    private final String projectPath = System.getenv("PROJECT_PATH");

    @BeforeMethod(alwaysRun = true)
    public void initPage() {
        driver.get("http://localhost:3000");

        LoginPage loginPage = new LoginPage(driver);
        loginPage.enterUsername("test4");
        loginPage.enterPassword("test1234");
        loginPage.clickLogin();

        new WebDriverWait(driver, Duration.ofSeconds(10))
                .until(ExpectedConditions.urlContains("localhost:3000"));

        recipePage = new RecipePage(driver);
    }

    @AfterMethod(alwaysRun = true)
    public void cleanUp() {
        // 1. Останавливаем WireMock, если он был запущен
        if (wireMockServer != null && wireMockServer.isRunning()) {
            try {
                wireMockServer.stop();
            } catch (Exception ignored) {}
        }

        // 2. Гарантированно включаем бэкенд обратно (с защитой от падения)
        try {
            runDockerCommand("start", "server");
        } catch (Exception e) {
            System.err.println("Не удалось запустить бэкенд обратно: " + e.getMessage());
        }
    }

    private void runDockerCommand(String action, String service) {
        try {
            if (projectPath == null || projectPath.isBlank()) {
                throw new IllegalStateException(
                        "Не задана переменная окружения PROJECT_PATH"
                );
            }
            ProcessBuilder builder = new ProcessBuilder(
                    "docker", "compose", action, service
            );
            builder.directory(new File(projectPath));
            builder.redirectErrorStream(true);
            Process process = builder.start();
            process.waitFor();
        } catch (Exception e) {
            System.err.println(
                    "Ошибка при выполнении Docker команды: " + e.getMessage()
            );
        }
    }
    // --- TC_RV_001: Успешное отображение списка рецептов ---
    @Test(description = "TC_RV_001: Успешное отображение списка рецептов")
    public void testRecipeListDisplayed() {
        driver.get("http://localhost:3000/recipes");

        // 1. Ждем, пока данные прогрузятся
        Assert.assertTrue(recipePage.isRecipeListDisplayed(),
                "Список карточек не загрузился за отведенное время");

        // 2. Теперь, когда мы знаем, что они есть, считаем их
        int count = recipePage.getRecipeCount();
        System.out.println("Найдено карточек: " + count);

        Assert.assertTrue(count > 0,
                "Количество рецептов на странице должно быть больше 0");
    }

    // --- TC_RV_002: Работа пагинации ---
    @Test(description = "TC_RV_002: Работа пагинации")
    public void testPagination() {
        driver.get("http://localhost:3000/recipes");

        // Проверяем, существует ли вообще кнопка "Далее".
        // Если фронтендеры ее не сделали, тест упадет с понятным сообщением.
        boolean hasPagination = recipePage.isPaginationVisible();
        Assert.assertTrue(hasPagination,
                "БАГ: Кнопка пагинации (Далее) отсутствует на странице рецептов");

        // Запоминаем текущую страницу (должна быть 1)
        String initialPage = recipePage.getActivePageNumber();

        // Нажимаем "Следующая"
        recipePage.clickNextPage();

        // Проверяем, что страница сменилась (стала 2)
        String newPage = recipePage.getActivePageNumber();

        Assert.assertNotEquals(newPage, initialPage,
                "Активная страница пагинации должна измениться после клика по кнопке 'Далее'");
        Assert.assertEquals(newPage, "2", "Номер активной страницы должен стать '2'");
    }

    // --- TC_RV_003: Отображение пустого списка ---
    @Test(description = "TC_RV_003: Отображение пустого списка")
    public void testEmptyRecipeList() {
        // ВНИМАНИЕ: Этот тест пройдет, только если в базе данных нет рецептов!
        // Если рецепты есть, тест упадет, так как не найдет сообщение "Рецепты не найдены".
        driver.get("http://localhost:3000/recipes");

        Assert.assertTrue(recipePage.isEmptyMessageDisplayed(),
                "БАГ/УСЛОВИЕ: Сообщение 'Рецепты не найдены' не появилось. " +
                        "Убедитесь, что база данных пуста, либо фронтенд не отображает заглушку при пустом списке.");
    }

    // --- TC_RV_004: Ошибка загрузки данных ---
    @Test(description = "TC_RV_004: Ошибка загрузки данных")
    public void testServerError() {
        // 1. Освобождаем порт 8080 (останавливаем настоящий бэкенд)
        System.out.println("Останавливаем бэкенд...");
        runDockerCommand("stop", "server");

        // 2. Ждем, пока порт 8080 реально освободится (до 10 секунд)
        System.out.println("Ждем освобождения порта 8080...");
        boolean isPortFree = false;
        for (int i = 0; i < 10; i++) {
            try (java.net.ServerSocket serverSocket = new java.net.ServerSocket(8080)) {
                isPortFree = true;
                break;
            } catch (java.io.IOException e) {
                try { Thread.sleep(1000); } catch (InterruptedException ignored) {}
            }
        }

        if (!isPortFree) {
            Assert.fail("Порт 8080 не освободился за 10 секунд. Закройте Docker Desktop и перезапустите тест.");
        }

        try {
            // 3. Запускаем WireMock на порту 8080
            System.out.println("Запускаем WireMock...");
            wireMockServer = new WireMockServer(options().port(8080));
            wireMockServer.start();

            // CORS: разрешаем предварительный запрос браузера с Authorization.
            wireMockServer.stubFor(
                    com.github.tomakehurst.wiremock.client.WireMock
                            .options(urlPathMatching("/api/.*"))
                            .willReturn(aResponse()
                                    .withStatus(204)
                                    .withHeader("Access-Control-Allow-Origin", "http://localhost:3000")
                                    .withHeader("Access-Control-Allow-Methods", "GET, OPTIONS")
                                    .withHeader("Access-Control-Allow-Headers", "Authorization, Content-Type")));

            // 4. Настраиваем WireMock: отдаем ошибку 500
            wireMockServer.stubFor(get(urlEqualTo("/api/v1/recipes"))
                    .willReturn(aResponse()
                            .withStatus(500)
                            .withHeader("Access-Control-Allow-Origin", "http://localhost:3000")
                            .withHeader("Content-Type", "application/json")
                            .withBody("{\"message\": \"Internal Server Error\"}")));

            // 5. Проверяем ошибку
            System.out.println("Открываем страницу рецептов...");
            driver.get("http://localhost:3000/recipes");

            // Ждем появления блока ошибки из RecipesListPageContent.
            Assert.assertTrue(recipePage.isErrorMessageDisplayed(),
                    "При ошибке 500 от сервера должно отображаться сообщение об ошибке");

            wireMockServer.verify(getRequestedFor(urlEqualTo("/api/v1/recipes")));

        } catch (Exception | AssertionError e) {
            System.err.println("Текущий URL: " + driver.getCurrentUrl());
            if (wireMockServer != null && wireMockServer.isRunning()) {
                wireMockServer.getAllServeEvents().forEach(event ->
                        System.err.println(event.getRequest().getMethod() + " "
                                + event.getRequest().getUrl() + " -> "
                                + event.getResponse().getStatus()));
            }
            System.err.println("Содержимое страницы: " + driver.findElement(
                    org.openqa.selenium.By.tagName("body")).getText());
            System.err.println("Ошибка в тесте 4: " + e.getMessage());
            Assert.fail("Тест упал из-за исключения: " + e.getMessage());
        }
    }

    // --- TC_RV_005: Попытка зайти неавторизованным пользователем ---
    @Test(description = "TC_RV_005: Попытка зайти неавторизованным пользователем")
    public void testUnauthorizedAccess() {
        // 1. Жесткий разлогин: чистим куки и локальное хранилище (localStorage)
        driver.manage().deleteAllCookies();
        ((org.openqa.selenium.JavascriptExecutor) driver).executeScript("window.localStorage.clear(); window.sessionStorage.clear();");

        // 2. Открываем страницу рецептов
        driver.get("http://localhost:3000/recipes");

        // 3. ПРИНУДИТЕЛЬНО ОБНОВЛЯЕМ СТРАНИЦУ!
        // Это заставит React-приложение перезагрузиться и заново проверить наличие токенов
        driver.navigate().refresh();

        // 4. Ждем редиректа на форму входа (Keycloak)
        try {
            new WebDriverWait(driver, Duration.ofSeconds(10))
                    .until(ExpectedConditions.or(
                            ExpectedConditions.urlContains("/realms/"), // Редирект на Keycloak
                            ExpectedConditions.urlContains("/login")     // Или на локальную форму логина
                    ));
        } catch (Exception e) {
            Assert.fail("Не дождались перенаправления на форму входа. Текущий URL: " + driver.getCurrentUrl());
        }

        // 5. Финальная проверка
        String currentUrl = driver.getCurrentUrl();
        Assert.assertTrue(currentUrl.contains("login") || currentUrl.contains("realms"),
                "Неавторизованного пользователя должно перекинуть на форму входа. Текущий URL: " + currentUrl);
    }
}
