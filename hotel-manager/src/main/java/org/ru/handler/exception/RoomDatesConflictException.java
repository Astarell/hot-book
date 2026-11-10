package org.ru.handler.exception;

import org.springframework.http.HttpStatus;

import java.time.OffsetDateTime;

public class RoomDatesConflictException extends HotelManagerServiceException {

    public RoomDatesConflictException(Long roomId, OffsetDateTime start, OffsetDateTime end) {
        super("Номер %d уже занят на период %s - %s".formatted(roomId, start, end),
                null, HttpStatus.CONFLICT);
    }
}
