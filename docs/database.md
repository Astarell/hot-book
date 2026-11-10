# Схема баз данных

Проект использует две независимые H2-базы. Схема создается
`src/main/resources/db/setup-schema.sql`, демонстрационные данные - `db/data.sql`.
Hibernate работает с `ddl-auto: none`.

## booking-manager

### `users`

| Колонка | Тип | Ограничения | Назначение |
|---|---|---|---|
| `id` | `BIGINT` | PK | Идентификатор |
| `email` | `VARCHAR(255)` | `UNIQUE NOT NULL` | Логин |
| `username` | `VARCHAR(255)` | `NOT NULL` | Отображаемое имя |
| `password` | `VARCHAR(255)` | `NOT NULL` | BCrypt-хеш |
| `created_at` | `TIMESTAMP WITH TIME ZONE` | `NOT NULL` | Создание |
| `updated_at` | `TIMESTAMP WITH TIME ZONE` | `NOT NULL` | Обновление |

### `user_roles`

| Колонка | Тип | Ограничения | Назначение |
|---|---|---|---|
| `user_id` | `BIGINT` | FK → `users(id) ON DELETE CASCADE` | Пользователь |
| `role` | `VARCHAR(50)` | `NOT NULL` | `ROLE_ADMIN`, `ROLE_USER`, `ROLE_SERVICE` |

Допускаются несколько ролей на пользователя.

### `bookings`

| Колонка | Тип | Ограничения | Назначение                          |
|---|---|---|-------------------------------------|
| `id` | `BIGINT` | PK | Идентификатор брони                 |
| `user_id` | `BIGINT` | `NOT NULL`, FK → `users(id) ON DELETE CASCADE` | Пользователь                        |
| `room_id` | `BIGINT` | `NOT NULL` | Номер в hotel-manager               |
| `start_date` | `TIMESTAMP WITH TIME ZONE` | `NOT NULL` | Заселение                           |
| `end_date` | `TIMESTAMP WITH TIME ZONE` | `NOT NULL` | Выселение                           |
| `status` | `VARCHAR(50)` | `NOT NULL` | `PENDING`, `CONFIRMED`, `CANCELLED` |
| `request_id` | `VARCHAR(64)` | `UNIQUE NOT NULL` | Идемпотентный ключ                  |
| `created_at` | `TIMESTAMP WITH TIME ZONE` | `NOT NULL` | Создание                            |

Индексы и ограничения:

- `uq_bookings_request UNIQUE (request_id)` - повторная доставка не создает вторую бронь;
- `idx_bookings_user_id` - пагинация "только свои брони";
- `idx_bookings_room_id` - диагностика по номеру.

## hotel-manager

### `hotels`

| Колонка | Тип | Ограничения | Назначение |
|---|---|---|---|
| `id` | `BIGINT` | PK | Идентификатор |
| `name` | `VARCHAR(255)` | `NOT NULL` | Название |
| `address` | `VARCHAR(500)` | `NOT NULL` | Адрес |

### `rooms`

| Колонка | Тип | Ограничения | Назначение |
|---|---|---|---|
| `id` | `BIGINT` | PK | Идентификатор |
| `hotel_id` | `BIGINT` | `NOT NULL`, FK → `hotels(id) ON DELETE CASCADE` | Отель |
| `number` | `INT` | `NOT NULL` | Номер комнаты |
| `available` | `BOOLEAN` | `NOT NULL DEFAULT TRUE` | Разрешен ли к бронированию |
| `times_booked` | `INT` | `NOT NULL DEFAULT 0`, `CHECK >= 0` | Счетчик для равномерного распределения |

Ограничения и индексы:

- `uq_rooms_hotel_number UNIQUE (hotel_id, number)` - номер уникален внутри отеля;
- `idx_rooms_hotel_id` - фильтр по отелю;
- `idx_rooms_times_booked (times_booked, id)` - порядок автоподбора и `/recommended`.

### `room_occupancies`

| Колонка | Тип | Ограничения | Назначение |
|---|---|---|---|
| `id` | `BIGINT` | PK | Идентификатор блокировки |
| `room_id` | `BIGINT` | `NOT NULL`, FK → `rooms(id) ON DELETE CASCADE` | Номер |
| `booking_id` | `BIGINT` | `UNIQUE NOT NULL` | Бронь в booking-manager |
| `request_id` | `VARCHAR(64)` | `UNIQUE NOT NULL` | Идемпотентный ключ |
| `start_date` | `TIMESTAMP WITH TIME ZONE` | `NOT NULL` | Начало |
| `end_date` | `TIMESTAMP WITH TIME ZONE` | `NOT NULL` | Конец |
| `status` | `VARCHAR(20)` | `NOT NULL` | `ACTIVE`, `RELEASED` |
| `created_at` | `TIMESTAMP WITH TIME ZONE` | `NOT NULL` | Создание |
| `updated_at` | `TIMESTAMP WITH TIME ZONE` | `NOT NULL` | Обновление |

Ограничения и индексы:

- `uq_room_occupancies_request UNIQUE (request_id)` и `uq_room_occupancies_booking UNIQUE (booking_id)`
-  повторный `confirm` идемпотентен;
- `chk_room_occupancies_dates CHECK (start_date < end_date)`;
- `idx_room_occupancies_room_dates (room_id, status, start_date, end_date)` - проверка пересечений
  и статистика.

## Инварианты

1. Пересечение дат: `existing.start < new.end AND existing.end > new.start` при `status = ACTIVE`.
2. Конкурентные `confirm` сериализуются `PESSIMISTIC_WRITE` на строке `rooms`.
3. `ACTIVE -> RELEASED` - единственный допустимый переход блокировки; обратно нельзя.
4. `PENDING -> CONFIRMED` и `PENDING -> CANCELLED` выполняются условным `UPDATE ... WHERE status = 'PENDING'`.
5. `request_id` - ключ идемпотентности в обеих базах; `booking_id` связывает блокировку и бронь.
