-- Демонстрационные данные hotel-manager.
-- Блокировка booking_id = 1 согласована с предзаполненной бронью в booking-manager.

INSERT INTO hotels (name, address) VALUES
    ('Гранд Будапешт', 'г. Москва, ул. Малая Калужская, д. 12'),
    ('Приморский', 'г. Сочи, ул. Морская, д. 5');

INSERT INTO rooms (hotel_id, number, available, times_booked) VALUES
    (1, 101, TRUE, 1),
    (1, 102, TRUE, 0),
    (1, 103, TRUE, 0),
    (2, 201, TRUE, 0),
    (2, 202, TRUE, 0);

INSERT INTO room_occupancies (room_id, booking_id, request_id, start_date, end_date,
                              status, created_at, updated_at) VALUES
    (1, 1, 'seed-booking-1', TIMESTAMP WITH TIME ZONE '2030-02-10 14:00:00+03:00',
     TIMESTAMP WITH TIME ZONE '2030-02-12 12:00:00+03:00', 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);
