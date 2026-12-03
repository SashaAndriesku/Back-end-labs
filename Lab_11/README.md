# Lab 11 — Spring Batch CSV Import, Domain & Audit

## Загальний опис

Проєкт реалізує імпорт товарів каталогу з CSV-файлів за допомогою **Spring Batch** поверх **Spring Boot** та **H2** (in-memory база даних у режимі сумісності з PostgreSQL). Додатково в застосунку реалізовано CRUD-роботу з доменними сутностями каталогу, автентифікацію (HTTP Basic) та аудит змін.

## Архітектура та основні компоненти

### 1. Конфігурація бази даних і міграції (`src/main/resources/application.yml`, Flyway)
- Використовується in-memory база даних H2 (`jdbc:h2:mem:lab11db;DB_CLOSE_DELAY=-1;MODE=PostgreSQL`) з увімкненою H2 Console за адресою `/h2-console`.
- Під час старту автоматично виконуються міграції **Flyway** з `classpath:db/migration`:
    - створення доменних таблиць і таблиць аудиту;
    - створення службових таблиць Spring Batch (`BATCH_JOB_INSTANCE`, `BATCH_JOB_EXECUTION`, `BATCH_STEP_EXECUTION` тощо);
    - створення тригерів аудиту на рівні бази даних.
- Автоматичний запуск batch-задач під час старту застосунку вимкнено (`spring.batch.job.enabled=false`) — імпорт запускається через REST API.

### 2. Пакетна обробка CSV (`org.example.lab_11.batch.CatalogBatchConfig`)
- **Асинхронний запуск (`asyncJobLauncher`)**: `TaskExecutorJobLauncher` працює з `SimpleAsyncTaskExecutor`, тому запит на запуск імпорту повертає відповідь `202 Accepted` із `executionId`, а сама обробка файлу виконується у фоновому потоці.
- **Читання CSV (`catalogCsvReader`)**: `FlatFileItemReader` із `@StepScope` зчитує CSV-файл із каталогу імпорту (`app.batch.import-dir`, за замовчуванням `./imports`), пропускає рядок заголовка (`linesToSkip(1)`) і мапить поля `sku,name,categoryCode,supplierCode,price,stock` у модель `CatalogCsvRow`.
- **Крок і джоба (`catalogImportStep` / `catalogImportJob`)**: обробка виконується чанками (`chunk-size`) з увімкненим `faultTolerant()` (`skip-limit`). Помилкові рядки (`FlatFileParseException`, `InvalidCatalogRowException`, `DataIntegrityViolationException`) пропускаються з фіксацією у лічильниках, а валідні товари (`Product`) зберігаються через `RepositoryItemWriter`.

### 3. Бізнес-логіка та безпека файлового шляху (`org.example.lab_11.service.CatalogImportService`)
- `resolveSafeImportPath` перевіряє `fileName` на порожнє значення, спроби path traversal (`..`, `/`, `\`) і вихід за межі дозволеної директорії імпорту.
- Перевіряє існування CSV-файлу на диску та повертає `404 Not Found`, якщо файл відсутній.
- Контролює повторні запуски імпорту для файлу (`409 Conflict`, якщо параметр `rerun` не передано або він `false`, а файл уже імпортувався).
- Формує `JobParameters` для запуску `catalogImportJob` і повертає агреговані метрики виконання (`readCount`, `writeCount`, `filterCount`, `skipCount`, `rollbackCount`) та статус (`STARTED`, `COMPLETED`, `FAILED`) за `executionId`.

### 4. REST API та обробка винятків (`org.example.lab_11.web`)
- **`BatchImportController` (`/api/imports`)**:
    - `POST /api/imports?fileName=...&rerun=false` — запускає імпорт CSV та повертає `ACCEPTED`, `executionId`, `fileName` і `rerun`.
    - `GET /api/imports/{executionId}` — повертає стан і метрики конкретного запуску задачі.
- **Контролери доменних сутностей** (`/api/categories`, `/api/suppliers` тощо) — забезпечують керування довідниками каталогу, необхідними для валідації та зв'язування товарів під час імпорту.
- **`GlobalExceptionHandler`** — централізовано обробляє винятки та конфлікти батч-виконання і повертає структуровані відповіді `ProblemDetail` (`400`, `404`, `409`).

### 5. Безпека та аудит
- Доступ до API захищено через **Spring Security** (HTTP Basic).
- Зміни сутностей фіксуються через **Hibernate Envers** (таблиці з суфіксом `_aud` і полями `rev`, `revtype`) та тригери в базі даних.

## Запуск та основні запити

Запуск застосунку з кореня проєкту:

```powershell
.\mvnw.cmd spring-boot:run
Основні точки входу (http://localhost:8080):

POST /api/categories — створення категорії

POST /api/suppliers — створення постачальника

POST /api/imports?fileName=catalog_batch_1.csv — запуск імпорту з ./imports/catalog_batch_1.csv

GET /api/imports/{executionId} — отримання статусу та лічильників виконання

/h2-console — вебконсоль H2 (jdbc:h2:mem:lab11db, користувач sa, пароль порожній)