package org.ru.handler.exception;

import org.springframework.http.HttpStatus;

public class RoomNotAvailableException extends HotelManagerServiceException {

    public RoomNotAvailableException(Long id) {
        super("Номер %d выведен из эксплуатации".formatted(id), null, HttpStatus.CONFLICT);
    }
}
