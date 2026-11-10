package org.ru.handler.exception;

import org.ru.handler.DetailsInfo;
import org.springframework.http.HttpStatus;

import java.util.List;

public class UserNotFoundException extends BookingManagerServiceException {

    public UserNotFoundException(String message, List<DetailsInfo> details) {
        super(message, details, HttpStatus.NOT_FOUND);
    }

    public UserNotFoundException(Long id) {
        this("Пользователь с идентификатором %d не найден".formatted(id), null);
    }
}
