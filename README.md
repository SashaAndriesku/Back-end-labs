# Лабораторна робота №12. Формування PDF та CSV звітів у Spring Boot

## Опис проєкту
Вебзастосунок на базі Spring Boot 3.4.4 (Java 17), що реалізує серверне формування PDF-документів із HTML/CSS-шаблонів (FreeMarker + OpenHTMLToPDF), потоковий експорт великих наборів даних у форматі CSV, валідацію ресурсів під час старту, контрольовану обробку помилок та ідемпотентне збереження офіційних документів на диск.

## Стек технологій
* **Java 17**
* **Spring Boot 3.4.4** (`spring-boot-starter-web`, `spring-boot-starter-freemarker`, `spring-boot-starter-validation`)
* **OpenHTMLToPDF 1.1.127** (`openhtmltopdf-pdfbox`) — рендеринг XHTML/CSS у PDF/A-сумісний формат із підтримкою TrueType-шрифтів
* **Maven** — збірка та управління залежностями

## Структура проєкту
```text
src/main/
├── java/org/example/lab_12/
│   ├── Lab12Application.java                 # Точка входу Spring Boot застосунку
│   ├── config/
│   │   ├── ReportProperties.java             # Типізована конфігурація з application.yml (ліміти, шляхи, часовий пояс)
│   │   └── ReportFontStartupValidator.java   # Перевірка наявності .ttf шрифтів та ініціалізація директорії збереження при старті
│   ├── domain/
│   │   ├── OrderEntity.java                  # Доменна модель замовлення
│   │   └── OrderItem.java                    # Позиція замовлення (товар, кількість, ціна)
│   ├── dto/
│   │   ├── InvoiceTemplateModel.java         # Модель даних для шаблону рахунку-фактури
│   │   ├── OrdersListTemplateModel.java      # Модель даних для адміністративного реєстру замовлень
│   │   └── StatementTemplateModel.java       # Модель даних для акту підтвердження розрахунків
│   ├── exception/
│   │   ├── ReportGenerationException.java    # Виняток при помилці рендерингу шаблону або PDF
│   │   ├── ReportLimitExceededException.java # Виняток при перевищенні ліміту записів для PDF
│   │   └── GlobalExceptionHandler.java       # Глобальний перехоплювач винятків (повертає RFC 7807 ProblemDetail)
│   ├── service/
│   │   ├── OrderRepository.java              # Демонстраційне сховище даних (120 замовлень, включно зі спецсимволами)
│   │   ├── PdfRendererService.java           # Рендеринг FreeMarker-шаблонів у XHTML та конвертація у PDF через OpenHTMLToPDF
│   │   └── ReportingService.java             # Бізнес-логіка формування PDF, потокового CSV та ідемпотентного кешування
│   └── web/
│       └── ReportController.java             # REST-контролер з ендпоїнтами для PDF, CSV та керування даними
└── resources/
    ├── application.yml                       # Конфігурація сервера, FreeMarker та параметрів звітності
    └── reports/
        ├── invoice.ftlh                      # HTML/CSS-шаблон клієнтського рахунку
        ├── orders-list.ftlh                  # HTML/CSS-шаблон багатосторінкового реєстру замовлень
        ├── statement.ftlh                    # HTML/CSS-шаблон ідемпотентного акту підтвердження
        └── fonts/
            ├── DejaVuSans.ttf                # Основний шрифт із підтримкою кирилиці
            └── DejaVuSans-Bold.ttf           # Напівжирний шрифт для заголовків та підсумків
Як влаштована система
Конфігурація та валідація шрифтів (ReportProperties, ReportFontStartupValidator)

Усі налаштування винесені в application.yml під префіксом app.reports: шляхи до шрифтів, директорія зберігання документів (./data/reports), максимальна кількість рядків у PDF (pdf-max-rows: 50), розмір пакета для CSV (csv-batch-size: 500), валюта (UAH) та часовий пояс (Europe/Kyiv).

Під час запуску застосунку ReportFontStartupValidator перевіряє існування файлів DejaVuSans.ttf та DejaVuSans-Bold.ttf у classpath і створює папку для збереження звітів. Якщо шрифт відсутній, сервер зупиняється з інформативним повідомленням.

Генерація PDF (PdfRendererService)

Шаблони мають розширення .ftlh, що вмикає автоматичне HTML/XML-екранування у FreeMarker. Символи &, <, >, " у даних користувача безпечно перетворюються на сутності та не порушують валідність XHTML.

Отриманий XHTML передається у PdfRendererBuilder (OpenHTMLToPDF), де реєструються TrueType-шрифти DejaVu Sans для коректного відображення кирилиці.

Стилізація @page забезпечує поля сторінки, повторення шапки таблиці (display: table-header-group) при переносі на нову сторінку та нумерацію сторінок (counter(page) / counter(pages)).

Потоковий експорт CSV (ReportingService.streamOrdersCsv)

Використовується StreamingResponseBody для запису даних безпосередньо у вихідний потік HTTP-відповіді без формування всього файлу в оперативній пам'яті.

На початку потоку записується маркер UTF-8 BOM (\uFEFF), завдяки чому Microsoft Excel автоматично розпізнає кодування UTF-8 і коректно відкриває кирилицю.

Дані вичитуються та записуються пакетами (чанками) по 500 записів, а поля з комами, лапками чи переносами рядків екрануються за стандартом RFC 4180.

Контроль навантаження та обробка помилок (GlobalExceptionHandler)

Перед побудовою реєстру замовлень у PDF перевіряється кількість записів. Якщо вона перевищує ліміт (50), викидається ReportLimitExceededException (HTTP 400 Bad Request) із рекомендацією використати CSV-експорт.

Якщо під час обробки шаблону виникає виняток, формування PDF переривається до відправки байтів клієнту. GlobalExceptionHandler повертає структуровану JSON-відповідь (ProblemDetail, HTTP 500 Internal Server Error) замість пошкодженого PDF-файлу.

Ідемпотентне збереження документів (ReportingService.getOrCreateIdempotentStatementPdf)

Офіційні акти зберігаються у локальній файловій системі (./data/reports/statement-order-{id}.pdf).

При першому зверненні документ генерується, атомарно записується на диск (через тимчасовий .tmp файл) і повертається із заголовком X-Document-Source: NEWLY_GENERATED.

При повторних зверненнях (навіть після зміни даних замовлення чи перезапуску сервера) повертається незмінний файл із диска із заголовком X-Document-Source: DISK_CACHE.

Запуск та перевірка
Запуск застосунку
Bash
./mvnw spring-boot:run
Сервер запускається на порту 8080.

Ендпоїнти для перевірки
Клієнтський PDF-рахунок (кирилиця, знижки, підсумки, часовий пояс):GET http://localhost:8080/api/reports/orders/1/invoice.pdf

Перевірка екранування спецсимволів (&, <, >):GET http://localhost:8080/api/reports/orders/2/invoice.pdf

Перевірка ліміту рядків для PDF (повертає HTTP 400 JSON):GET http://localhost:8080/api/reports/orders/list.pdf

Багатосторінковий PDF-реєстр із повторенням шапки таблиці:GET http://localhost:8080/api/reports/orders/list.pdf?maxRows=150

Потоковий CSV-експорт (завантажує orders-export.csv):GET http://localhost:8080/api/reports/orders/export.csv

Демонстрація обробки помилки шаблону (повертає HTTP 500 JSON):GET http://localhost:8080/api/reports/broken-demo.pdf

Ідемпотентний PDF-акт (зберігається на диск):GET http://localhost:8080/api/reports/orders/1/statement.pdf

Тестова зміна імені клієнта для перевірки незмінності збереженого акта:PATCH http://localhost:8080/api/reports/orders/1/customer?name=Updated%20Client