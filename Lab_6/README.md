# Лабораторна робота №6: Планування періодичних завдань за допомогою Quartz Scheduler

Проєкт демонструє реалізацію відмовостійкої системи фонового планування завдань у **Spring Boot** із використанням **Quartz Scheduler**, персистентного сховища в базі даних (**JDBC JobStore**) та міграцій схеми через **Liquibase**.

---

## 🛠 Технологічний стек

* **Java 17** та **Spring Boot 4.2.0**
* **Quartz Scheduler 2.5.2** (`LocalDataSourceJobStore`)
* **Liquibase** (управління схемою таблиць `QRTZ_*` та бізнес-таблицею `orders`)
* **Spring Data JPA / Hibernate**
* **H2 Database** (у режимі сумісності з PostgreSQL)
* **JUnit 5 + AssertJ + Mockito** (10 автоматизованих тестів під усі сценарії `GIVEN-WHEN-THEN`)

---

## 📂 Структура проєкту

```text
src/main/java/org/example/lab_6/
├── config/
│   └── QuartzConfig.java              # Централізоване оголошення JobDetail та Trigger
├── entity/
│   ├── OrderEntity.java               # Сутність замовлення в БД
│   └── OrderStatus.java               # Статуси замовлення (PENDING_PAYMENT, PAID, CANCELLED, FAILED)
├── job/
│   ├── OrderReminderJob.java          # Quartz Job для відправки нагадувань про оплату
│   └── OrderCleanupJob.java           # Quartz Job для архівації старих скасованих замовлень
├── repository/
│   └── OrderRepository.java           # JPA-репозиторій вибірки замовлень для фонових задач
├── service/
│   ├── OrderMaintenanceService.java   # Транзакційна бізнес-логіка (ідемпотентність, ліміт спроб)
│   └── NotificationGateway.java       # Імітація шлюзу відправки сповіщень (Email / Push)
└── Lab6Application.java               # Точка входу та ініціалізація демонстраційних даних

src/main/resources/
├── application.yaml                   # Конфігурація БД, Liquibase та Quartz JDBC JobStore
└── db/changelog/
    ├── db.changelog-master.yaml       # Головний файл міграцій Liquibase
    ├── 001-quartz-tables.sql          # SQL-скрипт створення системних таблиць QRTZ_*
    └── 002-orders-table.yaml          # Міграція для створення таблиці orders