package org.ru.handler.exception;

import org.springframework.http.HttpStatus;

public class BookingNotFoundException extends BookingManagerServiceException {

    public BookingNotFoundException(Long id) {
        super("Бронирование с идентификатором %d не найдено".formatted(id), null, HttpStatus.NOT_FOUND);
    }
}
