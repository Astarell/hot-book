package org.ru.handler.exception;

import org.springframework.http.HttpStatus;

public class RoomUnavailableException extends BookingManagerServiceException {

    public RoomUnavailableException(String message) {
        super(message, null, HttpStatus.CONFLICT);
    }
}
