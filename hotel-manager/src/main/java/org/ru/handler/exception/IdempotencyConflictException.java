package org.ru.handler.exception;

import org.springframework.http.HttpStatus;

public class IdempotencyConflictException extends HotelManagerServiceException {

    public IdempotencyConflictException(String requestId) {
        super("Запрос %s уже обработан с другими параметрами".formatted(requestId),
                null, HttpStatus.CONFLICT);
    }
}
