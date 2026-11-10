package org.ru.handler.exception;

import org.springframework.http.HttpStatus;

public class HotelServiceUnavailableException extends BookingManagerServiceException {

    public HotelServiceUnavailableException(String message) {
        super(message, null, HttpStatus.SERVICE_UNAVAILABLE);
    }
}
