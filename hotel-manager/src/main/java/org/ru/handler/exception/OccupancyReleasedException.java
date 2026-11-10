package org.ru.handler.exception;

import org.springframework.http.HttpStatus;

public class OccupancyReleasedException extends HotelManagerServiceException {

    public OccupancyReleasedException(Long bookingId) {
        super("Блокировка для бронирования %d уже снята".formatted(bookingId),
                null, HttpStatus.CONFLICT);
    }
}
