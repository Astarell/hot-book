package org.ru.handler.exception;

import org.springframework.http.HttpStatus;

public class RoomNotFoundException extends BookingManagerServiceException {

    public RoomNotFoundException(Long id) {
        super("Номер с идентификатором %d не найден".formatted(id), null, HttpStatus.NOT_FOUND);
    }
}
