package org.ru.handler.exception;

import lombok.Getter;
import org.ru.handler.DetailsInfo;
import org.springframework.http.HttpStatus;

import java.util.List;

@Getter
public class BookingManagerServiceException extends RuntimeException {

    private final List<DetailsInfo> details;
    private final HttpStatus status;

    public BookingManagerServiceException(String message, List<DetailsInfo> details, HttpStatus status) {
        super(message);
        this.details = details;
        this.status = status;
    }
}
