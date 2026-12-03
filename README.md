## AutoTests
### Description
...
Настройка PROJECT_PATH для Docker Compose
Для запуска RecipeTest укажи в PROJECT_PATH абсолютный путь к папке проекта «Солянка», в которой лежит docker-compose.yml. Это не папка автотестов и не путь к самому файлу YAML: тест использует PROJECT_PATH как рабочую папку для команд Docker Compose.

В IntelliJ IDEA: открой Run → Edit Configurations…, выбери конфигурацию TestNG, из которой запускаешь RecipeTest или весь набор тестов, и в Environment variables добавь переменную:
PROJECT_PATH=C:\Users\Nout\Downloads\tp_ivt_team4_2026-master (реальный путь к docker-compose.yml)

При запуске из PowerShell: выполни команды в одном окне терминала, находясь в папке автотестов (там, где pom.xml):
$env:PROJECT_PATH = 'C:\Users\Nout\Downloads\tp_ivt_team4_2026-master'
Test-Path -LiteralPath (Join-Path $env:PROJECT_PATH 'docker-compose.yml') -PathType Leaf
mvn -Dtest=RecipeTest test
Test-Path должен вернуть True. Перед запуском убедись, что Docker запущен и сервисы «Солянки» подняты командой docker compose up -d --build из папки с docker-compose.yml.