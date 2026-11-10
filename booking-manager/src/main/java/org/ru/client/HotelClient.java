package org.ru.client;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.ru.config.HotelClientProperties;
import org.ru.filter.TraceIdFilter;
import org.ru.handler.exception.HotelCallException;
import org.ru.model.dto.AvailableRoomDto;
import org.ru.model.dto.ConfirmAvailabilityRequest;
import org.ru.model.dto.ReleaseRoomRequest;
import org.ru.model.dto.RoomAvailabilityDto;
import org.ru.security.JwtService;
import org.slf4j.MDC;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

@Slf4j
@Component
@RequiredArgsConstructor
public class HotelClient {

    private static final String SERVICE_NAME = "booking-manager";
    private static final String CIRCUIT_BREAKER_NAME = "hotelService";

    private final RestClient hotelRestClient;
    private final JwtService jwtService;
    private final HotelClientProperties properties;
    private final CircuitBreakerRegistry circuitBreakerRegistry;

    public RoomAvailabilityDto confirm(Long roomId, ConfirmAvailabilityRequest request) {
        return execute("confirm", () -> hotelRestClient.post()
                .uri("/api/rooms/{id}/confirm-availability", roomId)
                .header(HttpHeaders.AUTHORIZATION, bearer())
                .header("X-Request-Id", request.requestId())
                .headers(traceHeaders())
                .contentType(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .body(RoomAvailabilityDto.class));
    }

    public List<AvailableRoomDto> findAvailableRooms(OffsetDateTime startDate, OffsetDateTime endDate) {
        return execute("findAvailableRooms", () -> hotelRestClient.get()
                .uri(uriBuilder -> uriBuilder.path("/api/rooms/available")
                        .queryParam("startDate", startDate)
                        .queryParam("endDate", endDate)
                        .build())
                .header(HttpHeaders.AUTHORIZATION, bearer())
                .headers(traceHeaders())
                .retrieve()
                .body(new ParameterizedTypeReference<List<AvailableRoomDto>>() {
                }));
    }

    public void release(Long roomId, ReleaseRoomRequest request) {
        try {
            execute("release", () -> {
                hotelRestClient.post()
                        .uri("/api/rooms/{id}/release", roomId)
                        .header(HttpHeaders.AUTHORIZATION, bearer())
                        .header("X-Request-Id", request.requestId())
                        .headers(traceHeaders())
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(request)
                        .retrieve()
                        .toBodilessEntity();
                return null;
            });
        } catch (HotelCallException e) {
            if (e.getStatus() != null && e.getStatus().value() == 404) {
                log.info("release: nothing to release (404), bookingId={}", request.bookingId());
                return;
            }
            throw e;
        }
    }

    private String bearer() {
        return "Bearer " + jwtService.generateServiceToken(SERVICE_NAME);
    }

    private Consumer<HttpHeaders> traceHeaders() {
        return headers -> {
            String traceId = MDC.get(TraceIdFilter.MDC_KEY);
            if (traceId != null) {
                headers.set(TraceIdFilter.HEADER, traceId);
            }
        };
    }

    private <T> T execute(String operation, Supplier<T> call) {
        CircuitBreaker circuitBreaker = circuitBreakerRegistry.circuitBreaker(CIRCUIT_BREAKER_NAME);
        try {
            return circuitBreaker.executeSupplier(() -> withRetry(operation, call));
        } catch (CallNotPermittedException e) {
            log.warn("{} rejected: circuit breaker is OPEN", operation);
            throw new HotelCallException(operation, null, "circuit breaker is open", e);
        }
    }

    private <T> T withRetry(String operation, Supplier<T> call) {
        int attempt = 0;
        while (true) {
            attempt++;
            try {
                return call.get();
            } catch (RestClientResponseException e) {
                if (!isRetryable(e.getStatusCode()) || attempt >= properties.maxAttempts()) {
                    throw new HotelCallException(operation, e.getStatusCode(),
                            e.getResponseBodyAsString(), e);
                }
                log.warn("{} attempt {}/{} failed: HTTP {}, retrying",
                        operation, attempt, properties.maxAttempts(), e.getStatusCode().value());
            } catch (ResourceAccessException e) {
                if (attempt >= properties.maxAttempts()) {
                    throw new HotelCallException(operation, null, e.getMessage(), e);
                }
                log.warn("{} attempt {}/{} failed: {}, retrying",
                        operation, attempt, properties.maxAttempts(), e.getMessage());
            }
            sleep(backoff(attempt));
        }
    }

    private boolean isRetryable(HttpStatusCode status) {
        return status.is5xxServerError() || status.value() == 429;
    }

    private Duration backoff(int attempt) {
        long base = properties.initialBackoff().toMillis();
        long max = properties.maxBackoff().toMillis();
        long delay = Math.min(base * (1L << (attempt - 1)), max);
        return Duration.ofMillis(delay);
    }

    private void sleep(Duration duration) {
        try {
            Thread.sleep(duration.toMillis());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new HotelCallException("sleep", null, "interrupted", e);
        }
    }
}
