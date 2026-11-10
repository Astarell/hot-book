package org.ru.handler.exception;

import org.springframework.http.HttpStatus;

public class HotelNotFoundException extends HotelManagerServiceException {
    public HotelNotFoundException(String message) {
        super(message, null, HttpStatus.NOT_FOUND);
    }

    public HotelNotFoundException(Long id){
        this("Отель с указанным идентификатором не найден: %s".formatted(id));
    }
}
