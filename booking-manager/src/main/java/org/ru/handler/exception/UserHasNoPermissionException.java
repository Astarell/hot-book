package org.ru.handler.exception;

import org.ru.handler.DetailsInfo;
import org.springframework.http.HttpStatus;

import java.util.List;

public class UserHasNoPermissionException extends BookingManagerServiceException {

    public UserHasNoPermissionException(String message, List<DetailsInfo> details) {
        super(message, details, HttpStatus.FORBIDDEN);
    }

    public UserHasNoPermissionException() {
        this("У пользователя недостаточно полномочий для выполнения операции", null);
    }
}
