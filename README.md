# Hot Book

Итоговое сессионное задание-проект для бронирования гостиничных номеров.

## Стек

- Java 21, Spring Boot 3.5, Spring Cloud 2025.0
- Spring Web, Spring Data JPA, H2
- Spring Security + OAuth2 Resource Server
- Spring Cloud Gateway (WebFlux) + Netflix Eureka
- Resilience4j CircuitBreaker, MapStruct, Lombok, springdoc-openapi
- JUnit 5, MockMvc, Mockito
- Maven, Checkstyle
- Docker / Docker Compose

## Архитектура

```mermaid
flowchart LR
    Client[Client] -->|:8080| Gateway[api-gateway]
    Gateway -->|lb://booking-manager| Booking[booking-manager :8082]
    Gateway -->|lb://hotel-manager| Hotel[hotel-manager :8081]
    Gateway -. discovery .-> Eureka[eureka-server :8761]
    Booking -. discovery .-> Eureka
    Hotel -. discovery .-> Eureka
    Booking -->|REST + ROLE_SERVICE JWT + X-Trace-Id| Hotel
    Booking --> BookingDb[(H2 booking-manager)]
    Hotel --> HotelDb[(H2 hotel-manager)]
```

| Модуль | Порт | Ответственность |
|---|---|---|
| `eureka-server` | 8761 | Service discovery |
| `booking-manager` | 8082 | Пользователи, JWT-эмиссия, бронирования, сага |
| `hotel-manager` | 8081 | Отели, номера, блокировки дат, статистика |
| `api-gateway` | 8080 | Маршрутизация, проверка JWT, traceId, скрытие internal API |

Схемы БД и индексы: [docs/database.md](docs/database.md).

## Запуск через Docker Compose

Самый простой способ - поднять весь проект одной командой:

```bash
docker compose up --build
```

| Сервис | Адрес |
|---|---|
| API Gateway - точка входа | <http://localhost:8080> |
| Swagger UI (все сервисы) | <http://localhost:8080/swagger-ui.html> |
| OpenAPI hotel-manager | <http://localhost:8080/v3/api-docs/hotel> |
| OpenAPI booking-manager | <http://localhost:8080/v3/api-docs/booking> |
| Eureka | <http://localhost:8761> |
| hotel-manager | только внутри сети: `http://hotel-manager:8081` |
| booking-manager | только внутри сети: `http://booking-manager:8082` |

Наружу публикуются только Gateway (`8080`) и Eureka (`8761`); остальные сервисы доступны
по именам внутри сети и вызываются через шлюз.

Корень шлюза (<http://localhost:8080>) перенаправляет в Swagger UI, где в выпадающем списке
можно переключиться между схемами `hotel-manager` и `booking-manager`. 

Шлюз проксирует их
OpenAPI-схемы через свои маршруты и подставляет себя в `servers`, поэтому кнопка **Try it out**
отправляет запросы через `http://localhost:8080`, а не напрямую в сервис. Для защищенных ручек
нажмите **Authorize** и вставьте JWT, полученный в `POST /user/auth`.

Данные H2 хранятся в памяти контейнера и пересоздаются при рестарте; демо-набор из
`db/data.sql` доступен сразу после старта.

## Демонстрационные данные

Оба сервиса при старте выполняют `db/setup-schema.sql` и `db/data.sql`.

| Email | Пароль | Роль |
|---|---|---|
| `admin@hotel.local` | `password` | `ROLE_ADMIN` |
| `user@hotel.local` | `password` | `ROLE_USER` |

Предзаполнены два отеля, пять номеров и одна согласованная бронь (`booking_id = 1`,
`request_id = seed-booking-1`) с активной блокировкой дат в `hotel-manager`.

## API через Gateway

| Метод и путь | Доступ | Описание |
|---|---|---|
| `POST /user/register`, `POST /user/auth` | public | Регистрация и логин |
| `GET /user/**`, `DELETE /user/{id}` | `ROLE_ADMIN` | Управление пользователями |
| `POST /api/bookings` | `ROLE_USER` | Создать бронь (идемпотентно по `requestId`) |
| `GET /api/bookings?page=&size=&status=` | `ROLE_USER` | Свои брони с пагинацией и фильтром |
| `GET /api/bookings/{id}`, `DELETE /api/bookings/{id}` | `ROLE_USER` | Своя бронь; удаление отменяет и освобождает номер |
| `GET /api/hotels?name=` | `ROLE_USER`, `ROLE_ADMIN` | Список отелей с фильтром по названию |
| `GET /api/hotels/{id}` | `ROLE_USER`, `ROLE_ADMIN` | Отель по id |
| `POST/PUT/DELETE /api/hotels/**` | `ROLE_ADMIN` | CRUD отелей |
| `GET /api/rooms?hotelId=&available=&sortBy=&sortDir=` | `ROLE_USER`, `ROLE_ADMIN` | Список номеров с фильтрами и сортировкой |
| `GET /api/rooms/recommended` | `ROLE_USER`, `ROLE_ADMIN` | Номера по возрастанию `times_booked`, затем `id` |
| `GET /api/rooms/{id}` | `ROLE_USER`, `ROLE_ADMIN` | Номер по id |
| `POST/PUT/DELETE /api/rooms/**` | `ROLE_ADMIN` | CRUD номеров |
| `GET /api/rooms/statistics?hotelId=&from=&to=` | `ROLE_ADMIN` | Загруженность: holds, номеро-дни, utilization % |

Internal-эндпоинты `hotel-manager` (`/api/rooms/available`, `confirm-availability`, `release`)
через Gateway недоступны и требуют `ROLE_SERVICE` при прямом вызове.

## Сага подтверждения брони

- Каждый сервис использует только локальные транзакции; удаленный вызов выполняется вне транзакции.
- `hotel-manager` создает `ACTIVE`- блокировку под `PESSIMISTIC_WRITE` на строке номера и проверяет
  пересечение по правилу `existing.start < new.end AND existing.end > new.start`.
- Идемпотентность: уникальные `request_id` и `booking_id` в обеих БД. Повторный `confirm`
  возвращает существующую блокировку, повторный `create` - существующую бронь.
- Компенсация вызывается только если блокировка могла быть создана (timeout, connection error, 5xx).
- `ACTIVE -> RELEASED` необратим: повторная активация той же блокировки запрещена.

## Безопасность

- `booking-manager` - единственный эмитент JWT (RS256, issuer `booking-manager`).
- `hotel-manager`, `booking-manager` и `api-gateway` валидируют подпись и issuer как Resource Server.
- Gateway требует JWT для всех маршрутов, кроме регистрации/логина; роли проверяются и на gateway
  (`/user/**`), и в сервисах через `@PreAuthorize`.
- Внутренние вызовы выполняются сервисным токеном с `ROLE_SERVICE`.
- Ошибки 401/403 возвращаются в едином JSON-формате с `traceId`.

## Наблюдаемость

- Gateway принимает или генерирует `X-Trace-Id`, возвращает его клиенту и передает в сервисы.
- Сервисы кладут traceId в MDC, формат логов содержит `[traceId]`.
- `booking-manager` передает `X-Trace-Id` в `hotel-manager`, поэтому сага видна одной цепочкой.
- Ключевые события логируются структурно: `bookingId=`, `requestId=`, `occupancyId=`,
  переходы `PENDING -> CONFIRMED`, `ACTIVE -> RELEASED`, результат компенсации.
- Ошибки API содержат `message`, `details`, `traceId`.

## Тесты и качество

```bash
mvn test
mvn checkstyle:check
```

Покрыты:

- `RoomServiceImplTest` - идемпотентность, пересечение дат, release, доступность,
  параллельные `confirm`, статистика;
- `BookingServiceTest` - успех, конфликт без компенсации, timeout с компенсацией,
  повторная доставка, автоподбор и отсутствие свободных номеров;
- `BookingControllerTest` - MockMvc: 401 без токена, 403 для неверной роли, 400 на даты,
  201 на успех, 409 на конфликт, пагинация и фильтр статуса;
- `HotelControllerTest` - MockMvc: 401/403, создание отеля и номера, статистика только для ADMIN,
  400 на internal-вызове с некорректными датами;
- `HotelClientTest` - открытие CircuitBreaker при недоступном `hotel-manager`.

## Architectural Decision Records

### ADR-1. Database per service

Каждый сервис владеет своей H2-БД; общих таблиц нет. Согласованность - через сагу, а не
распределенные транзакции.

### ADR-2. Сага orchestration вместо 2PC

`booking-manager` - оркестратор: создает `PENDING`, вызывает `hotel-manager`, фиксирует
`CONFIRMED` или откатывает в `CANCELLED` с компенсацией.

### ADR-3. Блокировки дат в hotel-manager

`hotel-manager` - единственный владелец факта занятости номера. Для конкурентных `confirm`
используется `PESSIMISTIC_WRITE` на `rooms` плюс проверка пересечения.

### ADR-4. Идемпотентность через уникальные ключи

`request_id` уникален в `bookings` и `room_occupancies`, `booking_id` - в `room_occupancies`.
Повторная доставка возвращает существующий результат; конфликт параметров при том же ключе - `409`.

### ADR-5. Автоподбор номера

Свободные номера сортируются по `times_booked`, затем `id`. Выравнивает нагрузку и
предотвращает простой популярных номеров. Выбор происходит до создания `PENDING`.

### ADR-6. RS256 со статическими ключами

`booking-manager` подписывает токены приватным ключом, остальные проверяют публичным.

### ADR-7. Gateway проверяет JWT, сервисы - тоже

Gateway отсекает неаутентифицированные запросы и проверяет роль для `/user/**`, но не заменяет
защиту сервисов: каждый сервис остается Resource Server.

### ADR-8. CircuitBreaker без AOP

Resilience4j используется через `CircuitBreakerRegistry` и явную обертку в `HotelClient`.

### ADR-9. Единый traceId

`X-Trace-Id` проходит через gateway и оба сервиса, попадает в MDC и в `ErrorResponseInfo`.
