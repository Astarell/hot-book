package org.ru.handler.exception;

import org.springframework.http.HttpStatus;

public class UserAlreadyExistsException extends BookingManagerServiceException {

    public UserAlreadyExistsException(String email) {
        super("Пользователь с email %s уже существует".formatted(email), null, HttpStatus.CONFLICT);
    }
}
