-- Демонстрационные данные booking-manager.
-- Пользователи: admin@hotel.local / password (ADMIN), user@hotel.local / password (USER).

INSERT INTO users (email, username, password, created_at, updated_at) VALUES
    ('admin@hotel.local', 'Demo Admin', '$2a$10$BrlI.LTa6MIwScxDt8VBIem3ANDI44ZWUHT9H82.CoRgSyYCLjPpS',
     CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('user@hotel.local', 'Demo User', '$2a$10$BrlI.LTa6MIwScxDt8VBIem3ANDI44ZWUHT9H82.CoRgSyYCLjPpS',
     CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

INSERT INTO user_roles (user_id, role) VALUES
    (1, 'ROLE_ADMIN'),
    (2, 'ROLE_USER');

-- Бронь согласована с предзаполненной блокировкой room_occupancies(booking_id = 1) в hotel-manager.
INSERT INTO bookings (user_id, room_id, start_date, end_date, status, request_id, created_at) VALUES
    (2, 1, TIMESTAMP WITH TIME ZONE '2030-02-10 14:00:00+03:00',
     TIMESTAMP WITH TIME ZONE '2030-02-12 12:00:00+03:00', 'CONFIRMED', 'seed-booking-1',
     CURRENT_TIMESTAMP);
