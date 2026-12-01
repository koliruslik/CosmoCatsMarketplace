# Лабораторна робота №3 — Інтеграція PostgreSQL

## Запуск

Потрібні JDK 17+, Docker із Linux containers та Maven Wrapper.

```shell
docker compose up -d --wait
SPRING_PROFILES_ACTIVE=no-auth ./mvnw spring-boot:run
```

Після додавання №4 приклад вище явно вмикає локальний `no-auth`. Для захищеного
запуску див. [лабораторну №4](lab4.md). У Windows встановіть
`$env:SPRING_PROFILES_ACTIVE="no-auth"` і використовуйте `mvnw.cmd`. Змінні `DB_URL`, `DB_USER`, `DB_PASSWORD`
перевизначають локальні налаштування. `docker compose down` зупиняє БД,
зберігаючи дані в іменованому томі. Liquibase застосовує міграції під час
запуску, Hibernate лише перевіряє відповідність схеми (`ddl-auto=validate`).

## Схема та третя нормальна форма

```mermaid
erDiagram
    CATEGORY ||--o{ PRODUCT : contains
    PRODUCT ||--o{ ORDER_ITEM : references
    CUSTOMER_ORDER ||--|{ ORDER_ITEM : contains
    CATEGORY {
        bigint id PK
        varchar category_name UK
    }
    PRODUCT {
        bigint id PK
        varchar product_name
        numeric price
        bigint category_id FK
    }
    CUSTOMER_ORDER {
        bigint id PK
        varchar status
        timestamptz created_at
    }
    ORDER_ITEM {
        bigint id PK
        bigint order_id FK
        bigint product_id FK
        varchar product_name
        numeric unit_price
        int quantity
    }
```

Кожна сутність має сурогатний ключ із власної sequence. Категорія відокремлена
від товару, позиції замовлення — від його заголовка. Неключові атрибути залежать
від ключа своєї таблиці. `order_item.product_name` та `unit_price` є знімком
умов конкретної покупки, а не копією актуальних атрибутів товару: різні покупки
одного товару можуть мати різні назви та ціни. Загальна сума обчислюється зі
знімків позицій та не зберігається як надлишковий атрибут.

- `001-schema.sql`: таблиці, sequences, зовнішні ключі та CHECK для ціни,
  кількості й статусу.
- `002-constraints-and-indexes.sql`: унікальна назва категорії, унікальна пара
  `(category_id, product_name)`, індекс `product_name` та індекси зовнішніх ключів.
- `003-categories.sql`: початкові Food, Toys, Spaceships; ID отримуються із sequence.

Зовнішні ключі блокують видалення категорії з товарами й товару з історією
замовлень. Видалення замовлення видаляє його позиції. Конфлікти обмежень БД
повертають HTTP 409 без деталей SQL.

## CRUD

Товари: попередній контракт `/api/v1/products` збережено. Категорії:
`GET/POST /api/v1/categories`, `GET/PUT/DELETE /api/v1/categories/{id}`.
Замовлення: `GET/POST /api/v1/orders`, `GET/PUT/DELETE /api/v1/orders/{id}`.

```shell
curl -X POST http://localhost:8080/api/v1/categories -H "Content-Type: application/json" -d '{"name":"Equipment"}'
curl -X POST http://localhost:8080/api/v1/products -H "Content-Type: application/json" -d '{"name":"Helmet","price":5.25,"categoryId":1}'
curl -X POST http://localhost:8080/api/v1/orders -H "Content-Type: application/json" -d '{"items":[{"productId":1,"quantity":2}]}'
curl -X PUT http://localhost:8080/api/v1/orders/1 -H "Content-Type: application/json" -d '{"status":"PAID"}'
```

У прикладах підставте ID із відповідей. Статус змінюється лише з `CREATED`
на `PAID` або `CANCELLED`; повторна оплата чи скасування повертає 409.
Транзакції визначені на сервісах; читання виконується з `readOnly=true`.
Відповіді формуються всередині транзакції, `open-in-view` вимкнено.

## Перевірка вимог

```shell
./mvnw clean verify
```

Testcontainers запускає справжній PostgreSQL 17. `DatabaseIntegrationTest`
використовує частковий Spring-контекст `@DataJpaTest`: CRUD усіх трьох сутностей,
flush/clear, знімки покупки, статуси та обмеження БД. Повний контекст перевіряє
HTTP-відповіді та конфлікти. Немає заміни PostgreSQL на H2 чи автоматичного
пропуску тестів без Docker. JaCoCo вимагає 80% рядків і гілок без виключень.

Реалізовано додаткову унікальність назви товару в категорії. Необов'язкові
Natural ID та звіт популярності не реалізовані. Виконання коду й створення PR
не означають здачу або захист лабораторної.

Довідка: [Spring Boot database initialization](https://docs.spring.io/spring-boot/how-to/data-initialization.html).
