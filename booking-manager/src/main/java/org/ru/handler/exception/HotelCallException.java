package org.ru.handler.exception;

import lombok.Getter;
import org.springframework.http.HttpStatusCode;

@Getter
public class HotelCallException extends RuntimeException {

    private final String operation;
    private final HttpStatusCode status;

    public HotelCallException(String operation, HttpStatusCode status, String message, Throwable cause) {
        super("%s failed: status=%s, %s".formatted(operation, status, message), cause);
        this.operation = operation;
        this.status = status;
    }

    public boolean mayHaveCreatedHold() {
        return status == null || status.is5xxServerError();
    }
}
