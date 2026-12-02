# Лабораторна робота №9: Міжсервісна взаємодія (REST vs gRPC) у Spring Boot

Проєкт демонструє побудову мікросервісної взаємодії між двома сервісами на базі **Spring Boot 4.2.0** із використанням архітектурного підходу **Ports & Adapters (Hexagonal Architecture)**. Бізнес-логіка споживача повністю ізольована від деталей мережевого транспорту, що дозволяє перемикати протокол обміну даними між **REST (HTTP/JSON)** та **gRPC (HTTP/2 + Protobuf)** виключно через конфігурацію без зміни Java-коду.

---

## 1. Структура проєкту

Проєкт організовано як багатомодульний Maven-агрегатор (`Lab_9`):

```text
Lab_9/
├── pom.xml                  # Кореневий POM (управління версіями Spring Boot, gRPC, Protobuf)
├── contracts/               # Спільні контракти даних (Java DTO records та .proto-схеми)
├── catalog-service/         # Сервіс B (постачальник даних: REST API + gRPC Server)
└── order-service/           # Сервіс A (споживач даних: бізнес-логіка + HTTP/gRPC адаптери)
Опис модулів:
contracts

Містить незмінні DTO (ProductPriceDto, StockAvailabilityDto, CustomerDiscountDto) для REST-взаємодії.

Містить файл src/main/proto/catalog.proto, з якого під час Maven-фази generate-sources за допомогою protobuf-maven-plugin автоматично генеруються Java-повідомлення та gRPC-стаби (CatalogGrpcServiceGrpc).

catalog-service (Порти: HTTP 8082, gRPC 9090)

Зберігає довідкові дані про ціни товарів, залишки на складі та персональні знижки клієнтів (CatalogDataService).

Надає однаковий набір операцій через два інтерфейси:

REST (CatalogRestController): /api/catalog/prices/{id}, /api/catalog/stocks/{id}, /api/catalog/discounts/{id}.

gRPC (CatalogGrpcServiceImpl): методи GetProductPrice, GetStockAvailability, GetCustomerDiscount.

Життєвим циклом Netty gRPC-сервера керує компонент GrpcServerLifecycle (SmartLifecycle), який вмикається лише за властивості catalog.grpc.server.enabled=true.

order-service (Порт: HTTP 8081)

Реалізує розрахунок вартості замовлення (OrderQuoteService) з урахуванням наявності товару на складі та знижки клієнта.

Залежить виключно від трьох власних інтерфейсів-портів (ProductPriceLookup, StockAvailabilityLookup, CustomerDiscountLookup).

Залежно від параметра catalog.client.transport (http або grpc) Spring активує відповідний адаптер:

HttpCatalogAdapter: використовує декларативний клієнт @HttpExchange поверх RestClient із налаштованими тайм-аутами (connect-timeout, read-timeout).

GrpcCatalogAdapter: використовує ManagedChannel (Netty) та блокуючий stub із встановленням дедлайну (.withDeadlineAfter(...)) на кожен виклик.

2. Обробка помилок та стійкість
Валідація при старті: CatalogClientProperties перевіряє значення catalog.client.transport у методі @PostConstruct. Якщо вказано значення, відмінне від http або grpc, додаток негайно завершує запуск із помилкою.

Ізоляція транспортних винятків: специфічні помилки клієнтів (HttpClientErrorException, RestClientException, StatusRuntimeException) перехоплюються всередині адаптерів і перетворюються на єдині винятки предметної області:

CatalogResourceNotFoundException — якщо запис відсутній у каталозі (обробляється в GlobalExceptionHandler як HTTP 404 Not Found).

CatalogServiceUnavailableException — якщо сервіс каталогу недоступний або перевищено тайм-аут/дедлайн (повертає HTTP 503 Service Unavailable).

3. Тестові дані в catalog-service
Сутність	Ідентифікатор	Значення
Товар	PROD-1	Ціна: 1299.99 UAH, На складі: 15 шт. (в наявності)
Товар	PROD-2	Ціна: 499.50 UAH, На складі: 0 шт. (немає в наявності)
Товар	PROD-3	Ціна: 2500.00 UAH, На складі: 42 шт. (в наявності)
Клієнт	CUST-1	Знижка: 10% (рівень SILVER)
Клієнт	CUST-2	Знижка: 20% (рівень GOLD)
Клієнт	CUST-3	Знижка: 0% (рівень STANDARD)
4. Інструкція із запуску та перевірки
Крок 1. Збірка проєкту та генерація Protobuf-класів
З кореневої директорії Lab_9 виконайте:

PowerShell
.\mvnw.cmd clean compile
Крок 2. Запуск у режимі REST (за замовчуванням)
У базовій конфігурації gRPC-сервер вимкнено (catalog.grpc.server.enabled: false), а order-service використовує HTTP (catalog.client.transport: http).

Запустіть CatalogServiceApplication (порт 8082).

Запустіть OrderServiceApplication (порт 8081).

Виконайте тестовий запит:

PowerShell
Invoke-RestMethod -Uri "http://localhost:8081/api/orders/quote?productId=PROD-1&customerId=CUST-2&quantity=2"
Очікуваний результат: totalPrice: 2079.98 (1299.99 * 2 зі знижкою 20%).

Перевірте обробку неіснуючого товару (404 Not Found):

PowerShell
curl.exe -i "http://localhost:8081/api/orders/quote?productId=UNKNOWN&customerId=CUST-1&quantity=1"
Крок 3. Перемикання на режим gRPC
Зупиніть обидва сервіси.

У catalog-service/src/main/resources/application.yaml встановіть:

YAML
catalog:
  grpc:
    server:
      enabled: true
      port: 9090
У order-service/src/main/resources/application.yaml встановіть:

YAML
catalog:
  client:
    transport: grpc
Запустіть обидва сервіси знову (у логах catalog-service з'явиться повідомлення gRPC server started on port 9090) та повторіть запити з Кроку 2 — відповіді будуть ідентичними, але передаватимуться бінарним протоколом gRPC.

5. Автоматичне тестування
Для запуску всіх модульних та інтеграційних тестів (перевірка завантаження бінів для http і grpc, валідація невірного транспорту, інтеграційний gRPC-тест із реальним Netty-сервером та перевірка статусів 404/503) виконайте:

PowerShell
.\mvnw.cmd test