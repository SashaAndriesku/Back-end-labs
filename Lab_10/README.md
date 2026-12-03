# Лабораторна робота №10: Відмовостійкість (Resilience4j), Ідемпотентність та Розподілені блокування (ShedLock)

Багатомодульний мікросервісний проєкт на базі **Spring Boot 3.5.0**, що реалізує патерни відмовостійкості при міжсервісній взаємодії (`order-service` $\rightarrow$ `catalog-service`), гарантовану ідемпотентність операцій створення замовлень через заголовок `Idempotency-Key` та координацію фонових завдань між кількома екземплярами сервісу за допомогою **ShedLock**.

---

## Архітектура проєкту

```text
Lab_10/
├── contracts/          # Спільні Protobuf-контракти та згенеровані gRPC-класи
├── catalog-service/    # Сервіс каталогу товарів (HTTP :8082 / gRPC :9090) з імітацією збоїв
└── order-service/      # Сервіс замовлень (HTTP :8081 та :8083) + H2 TCP Server (:9092)
Ключові технології та версії
Java: 17+

Spring Boot: 3.5.0 (Web, Data JPA, Actuator, Validation)

Міжсервісна взаємодія: REST (RestClient) та gRPC (grpc-netty-shaded, protobuf)

Відмовостійкість: Resilience4j 2.3.0 (resilience4j-spring-boot3 — @Retry, @CircuitBreaker, Fallback)

Розподілене блокування: ShedLock 6.3.0 (shedlock-spring, shedlock-provider-jdbc-template)

База даних: H2 Database у режимі TCP-сервера (jdbc:h2:tcp://localhost:9092/~/lab10db) для спільного доступу кількох інстансів

Реалізовані механізми
1. Відмовостійкість викликів (ResilientProductPriceLookup)
Виклики до catalog-service захищені комбінацією Retry (внутрішній аспект) та Circuit Breaker (зовнішній аспект):

Retry (catalogPrice):

Максимум спроб: 3 (початковий запит + 2 повторні спроби) із затримкою 500 ms.

Повторюються лише тимчасові збої (CatalogTemporaryException / HTTP 503 / gRPC UNAVAILABLE, DEADLINE_EXCEEDED).

Клієнтські помилки (ProductNotFoundException / HTTP 404 / gRPC NOT_FOUND) ігноруються.

Circuit Breaker (catalogPrice):

Ковзне вікно (COUNT_BASED): 4 виклики, поріг відмов: 50%.

Час у відкритому стані (OPEN): 10s, кількість тестових викликів у HALF_OPEN: 2.

Fallback: при розімкненому вимикачі миттєво повертає HTTP 503 Service Unavailable у форматі RFC 7807 (ProblemDetail) без навантаження на catalog-service.

2. Ідемпотентність створення замовлень (IdempotentOrderService)
Ендпоінт POST /api/orders підтримує HTTP-заголовок Idempotency-Key.

Унікальність ключа обмежується в межах конкретного клієнта: складений унікальний індекс (customer_id, idempotency_key) у таблиці idempotency_records.

При повторному запиті з тим самим ключем від того ж customerId повертається збережена раніше HTTP-відповідь (той самий orderId та createdAt) без повторного створення замовлення.

Якщо той самий ключ використовує інший customerId, створюється нове замовлення.

3. Розподілені блокування (OrderProcessingScheduler + ShedLock)
Періодичне завдання (@Scheduled(fixedRate = 10000)) переводить замовлення зі статусу CREATED у PROCESSED.

Анотація @SchedulerLock(name = "processCreatedOrdersTask", lockAtMostFor = "9s", lockAtLeastFor = "5s") та JdbcTemplateLockProvider гарантують, що при одночасній роботі кількох інстансів order-service завдання виконується лише одним вузлом за цикл.

Збірка та запуск
1. Попередня збірка модулів
Виконайте у корені проєкту:

PowerShell
.\mvnw.cmd clean install -DskipTests
2. Запуск сервісів у трьох окремих терміналах
Термінал 1 — catalog-service (HTTP 8082, gRPC 9090):

PowerShell
.\mvnw.cmd -pl catalog-service spring-boot:run
Термінал 2 — order-service Інстанс №1 (HTTP 8081 + запуск H2 TCP Server на порту 9092):

PowerShell
.\mvnw.cmd -pl order-service spring-boot:run
Термінал 3 — order-service Інстанс №2 (HTTP 8083, підключення до спільної БД на 9092):

PowerShell
.\mvnw.cmd -pl order-service spring-boot:run "-Dspring-boot.run.arguments=--server.port=8083 --h2.tcp.server.enabled=false"
Сценарії перевірки (PowerShell)
Сценарій 1: Тимчасовий збій та автоматичне відновлення (Retry)
Товар FLAKY-1 імітує помилку 503 на перших 2 спробах і повертає ціну на 3-й спробі:

PowerShell
Invoke-RestMethod -Uri "http://localhost:8081/api/orders/quote?productId=FLAKY-1&customerId=CUST-1&quantity=2"
Очікуваний результат: відповідь 200 OK (totalPrice: 1350.00), у логах order-service фіксуються 2 спроби attempt=#1 та attempt=#2.

Сценарій 2: Ігнорування клієнтської помилки 404
PowerShell
try {
    Invoke-RestMethod -Uri "http://localhost:8081/api/orders/quote?productId=UNKNOWN-999&customerId=CUST-1&quantity=1"
} catch {
    $stream =$_.Exception.Response.GetResponseStream()
    (New-Object System.IO.StreamReader($stream)).ReadToEnd()
}
Очікуваний результат: відповідь 404 Not Found (ProblemDetail), Circuit Breaker залишається у стані CLOSED.

Сценарій 3: Розмикання Circuit Breaker (CLOSED -> OPEN) та Fallback 503
PowerShell
1..5 | ForEach-Object {
    Write-Host "--- Request #$_ ---"
    try {
        Invoke-RestMethod -Uri "http://localhost:8081/api/orders/quote?productId=BROKEN-1&customerId=CUST-1&quantity=1"
    } catch {
        $stream =$_.Exception.Response.GetResponseStream()
        (New-Object System.IO.StreamReader($stream)).ReadToEnd()
    }
}
Очікуваний результат: після 4 невдалих викликів у логах з'являється перехід CLOSED -> OPEN, а 5-й запит миттєво повертає "title":"Circuit Breaker Open" (503). Через 10s після 2 успішних запитів на PROD-1 вимикач відновлюється (OPEN -> HALF_OPEN -> CLOSED).

Сценарій 4: Перевірка Idempotency-Key та ShedLock
PowerShell
# 1. Створення замовлення для CUST-1 з ключем key-100
$body1 = '{"productId":"PROD-1","customerId":"CUST-1","quantity":2}'
Invoke-RestMethod -Method Post -Uri "http://localhost:8081/api/orders" `
  -Headers @{ "Idempotency-Key" = "key-100"; "Content-Type" = "application/json" } `
  -Body $body1

# 2. Повторний запит від CUST-1 з тим самим ключем (поверне той самий orderId)
Invoke-RestMethod -Method Post -Uri "http://localhost:8081/api/orders" `
  -Headers @{ "Idempotency-Key" = "key-100"; "Content-Type" = "application/json" } `
  -Body $body1

# 3. Запит від іншого клієнта CUST-2 з тим самим ключем (створить нове замовлення)
$body2 = '{"productId":"PROD-1","customerId":"CUST-2","quantity":2}'
Invoke-RestMethod -Method Post -Uri "http://localhost:8081/api/orders" `
  -Headers @{ "Idempotency-Key" = "key-100"; "Content-Type" = "application/json" } `
  -Body $body2
Очікуваний результат:

Запити #1 і #2 повертають ідентичний orderId та createdAt (у логах [IDEMPOTENCY-HIT]).

Запит #3 створює окреме замовлення для CUST-2.

Фоновий планувальник ShedLock переводить створені замовлення у статус PROCESSED лише на одному з двох запущених інстансів без дублювання обробки.

Корисні Actuator-ендпоінти
Стан сервісу та Circuit Breaker: http://localhost:8081/actuator/health

Метрики вимикачів: http://localhost:8081/actuator/circuitbreakers

Події Circuit Breaker: http://localhost:8081/actuator/circuitbreakerevents

Події Retry: http://localhost:8081/actuator/retryevents