package org.ru.handler;

import com.fasterxml.jackson.annotation.JsonInclude;
import org.slf4j.MDC;

import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorResponseInfo(String message, List<DetailsInfo> details, String traceId) {

    public ErrorResponseInfo(String message, List<DetailsInfo> details) {
        this(message, details, MDC.get("traceId"));
    }
}
