# Лабораторна робота №7: Багатомодульна мікросервісна архітектура (Spring Boot + Maven)

Проєкт демонструє побудову багатомодульної системи на базі **Maven Multi-Module Architecture** та **Spring Boot 4.2.0** (Java 17) із поділом на незалежні мікросервіси та спільну бібліотеку контрактів (DTO).

---

## Архітектура проєкту

Кореневий проєкт `Lab_7` виступає агрегатором (`<packaging>pom</packaging>`) і об'єднує три дочірні модулі:

```text
Lab_7/
├── pom.xml                        # Батьківський агрегатор (Spring Boot 4.2.0, Java 17, Lombok)
├── common/                        # Спільна бібліотека DTO-контрактів (без бізнес-логіки та main-класу)
│   └── src/main/java/org/example/common/dto/
│       ├── NotificationRequest.java
│       └── NotificationResponse.java
├── order-service/                 # Мікросервіс замовлень (порт 8081)
│   ├── Dockerfile
│   └── src/main/java/org/example/orderservice/
│       ├── OrderServiceApplication.java
│       ├── config/RestClientConfig.java
│       ├── controller/OrderController.java
│       └── service/OrderService.java
└── notification-service/          # Мікросервіс сповіщень (порт 8082)
    ├── Dockerfile
    └── src/main/java/org/example/notificationservice/
        ├── NotificationServiceApplication.java
        └── controller/NotificationController.java
Ключові архітектурні принципи
Ізоляція залежностей: order-service та notification-service не залежать один від одного на рівні коду чи Maven-залежностей — обидва підключають лише спільний артефакт org.example:common.

Зовнішня конфігурація: адреса notification-service (http://localhost:8082) винесена в order-service/src/main/resources/application.yaml (notification.service.url) і інжектується через @Value.

Синхронна REST-взаємодія: для HTTP-викликів між сервісами використовується сучасний типізований клієнт RestClient.

Ізольоване тестування: тест OrderServiceApplicationTests використовує MockRestServiceServer, тому збірка та перевірка тестів (verify) проходять успішно без запущеного notification-service.

Готовність до контейнеризації: кожен мікросервіс містить власний Dockerfile на базі eclipse-temurin:17-jre із запуском від непривілейованого користувача spring.

Як працює система
Клієнт надсилає POST-запит до Order Service (http://localhost:8081/api/orders) із параметрами orderNumber та customerEmail.

OrderController передає дані в OrderService, який формує об'єкт NotificationRequest (із модуля common).

Через налаштований бін RestClient сервіс замовлень виконує POST-запит на ендпоінт /api/notifications сервісу Notification Service (http://localhost:8082).

NotificationController приймає запит, логує відправлення сповіщення та повертає NotificationResponse зі статусом "SENT".

OrderService повертає отриманий результат клієнту.

Інструкція із запуску та перевірки
1. Збірка всього проєкту та запуск тестів
Із кореневої директорії Lab_7:

Bash
./mvnw clean verify
(Для Windows PowerShell: .\mvnw.cmd clean verify)

2. Перевірка графа залежностей між модулями
Bash
./mvnw dependency:tree -Dincludes=org.example:*
3. Локальний запуск мікросервісів
Запустіть NotificationServiceApplication (порт 8082).

Запустіть OrderServiceApplication (порт 8081).

4. Тестовий запит
PowerShell:

PowerShell
Invoke-RestMethod -Method Post -Uri "http://localhost:8081/api/orders?orderNumber=ORD-777&customerEmail=student@example.com"
curl / Bash:

Bash
curl -X POST "http://localhost:8081/api/orders?orderNumber=ORD-777&customerEmail=student@example.com"
Очікувана відповідь:

JSON
{
  "orderNumber": "ORD-777",
  "status": "SENT",
  "details": "Notification delivered to student@example.com"
}

---

### Етап 3. Перевірка `.gitignore` та пуш на нову гілку в Git

1. **Перевір `.gitignore` у корені `Lab_7`** — щоб у репозиторій не потрапили скомпільовані папки `target/` та службові файли `.idea/`. Переконайся, що в `.gitignore` є такі рядки:
   ```gitignore
   target/
   .idea/
   *.iml
   .DS_Store