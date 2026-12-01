# Лабораторна робота №4 — Spring Security

Обрано варіант Spring Security. Kafka не входить до цього варіанта.

## Локальна демонстрація

Потрібні JDK 17+ та Docker. Команди виконуються з кореня проєкту.

```powershell
java scripts/DevJwt.java
docker compose --profile security up -d --wait
$env:MARKETPLACE_API_KEY = Get-Content .local-security/api-key.txt
.\mvnw.cmd spring-boot:run
```

Генератор створює RSA-ключ, публічний JWKS, випадковий API key та RS256 JWT
на 15 хвилин у `.local-security`, яка виключена з Git. Повторний запуск оновлює
токен, зберігаючи ключі. WireMock у Docker читає лише публічний JWK і віддає його
за адресою `http://localhost:8081/.well-known/jwks.json`. Приватний ключ у контейнер
не передається. Це локальний приклад; він не є сервером авторизації.

В іншому PowerShell:

```powershell
$headers = @{
    'X-API-Key' = Get-Content .local-security/api-key.txt
    Authorization = 'Bearer ' + (Get-Content .local-security/token.txt)
}
Invoke-RestMethod http://localhost:8080/api/v1/categories -Headers $headers
Invoke-RestMethod http://localhost:8080/api/v1/products -Headers $headers
```

За потреби створіть товар чи замовлення за прикладами №3, додавши обидва
заголовки. Для зупинки контейнерів: `docker compose --profile security down`.
Дані PostgreSQL залишаються в іменованому томі.

## Механізми захисту

`SecurityFilterChain` працює без HTTP-сесій. Кожен запит проходить перевірку
`X-API-Key` та OAuth 2.0 Resource Server Bearer JWT. Відсутній або неправильний
API key повертає 401 із Problem Details. Без Bearer-токена або з недійсним
підписом, простроченим `exp`, неправильним `iss` чи `aud` повертається 401.
Недостатній scope повертає 403.

| Операція | Scope JWT |
| --- | --- |
| `GET /api/**` | `marketplace:read` |
| `POST`, `PUT`, `DELETE /api/**` | `marketplace:write` |
| Інші шляхи та методи | Доступ заборонений |

Для читання і запису токен має містити обидва scope через пробіл. Spring
перетворює їх на authorities із префіксом `SCOPE_`. Зміни в усіх трьох сервісах
додатково захищені `@PreAuthorize`, зокрема за виклику поза контролером.
CSRF вимкнено для цього API, оскільки автентифікація використовує заголовки,
а не автоматично надіслані браузером session cookies.

Параметри зовнішнього провайдера:

| Змінна | Значення |
| --- | --- |
| `MARKETPLACE_API_KEY` | Обов'язковий непорожній API key; спільний для клієнтів прикладу |
| `JWT_ISSUER` | Очікуваний issuer; локально `http://localhost:8081` |
| `JWK_SET_URI` | Адреса публічного JWK Set; локально WireMock |
| `aud` у токені | Має містити `cosmocats-marketplace` |

У звичайному профілі порожній API key зупиняє запуск. Додатковий API key
не замінює JWT і не визначає особу користувача. Production підключення
використовує HTTPS і зовнішнього провайдера ключів.

## Профіль no-auth

Для локального показу №3 без облікових даних:

```powershell
$env:SPRING_PROFILES_ACTIVE = 'no-auth'
docker compose up -d --wait
.\mvnw.cmd spring-boot:run
```

Цей профіль явно дозволяє запити без JWT/API key та не вмикає method security.
Він не активується за замовчуванням. Для повернення до захищеного режиму
видаліть змінну: `Remove-Item Env:SPRING_PROFILES_ACTIVE`.

## Перевірка

```powershell
.\mvnw.cmd clean verify
```

- `SecurityMvcTest`: mock JWT і `@WithMockUser`, API key, права читання/запису,
  відмова до виклику сервісу, відсутність session cookie.
- `JwtIntegrationTest`: справжній HTTP JWKS із випадковим RSA-ключем та Spring
  JWT decoder; правильна й підроблена підписи, прострочення, issuer, audience,
  HTTP CRUD та прямий виклик сервісу з method security. БД — PostgreSQL Testcontainers.
- `ApiKeyFilterTest`: відмова створювати захист із порожнім ключем.
- Попередні HTTP CRUD тести запускаються в явному `no-auth`, перевіряючи також
  сумісність демонстраційного профілю. JPA slice залишається частковим контекстом.
- JaCoCo зберігає пороги 80% рядків і гілок без виключень класів.

Реалізовані додаткові пункти: JWK через Docker/WireMock, method security та
профіль `no-auth`. Виконання коду й PR не означають здачу або захист.

Джерела: [Spring Security Resource Server JWT](https://docs.spring.io/spring-security/reference/servlet/oauth2/resource-server/jwt.html),
[Spring Boot test starters](https://docs.spring.io/spring-boot/4.1/reference/using/build-systems.html).
