package org.ru.client;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.junit.jupiter.api.Test;
import org.ru.config.HotelClientProperties;
import org.ru.handler.exception.HotelCallException;
import org.ru.model.dto.ConfirmAvailabilityRequest;
import org.ru.security.JwtService;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.time.OffsetDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class HotelClientTest {

    private static final OffsetDateTime START = OffsetDateTime.parse("2030-01-10T14:00:00+03:00");
    private static final OffsetDateTime END = OffsetDateTime.parse("2030-01-12T12:00:00+03:00");

    @Test
    void opensCircuitBreakerWhenHotelServiceIsUnavailable() {
        CircuitBreakerRegistry registry = CircuitBreakerRegistry.of(CircuitBreakerConfig.custom()
                .slidingWindowSize(2)
                .minimumNumberOfCalls(1)
                .failureRateThreshold(50)
                .waitDurationInOpenState(Duration.ofSeconds(30))
                .build());
        HotelClient client = new HotelClient(restClient(), jwtService(), properties(), registry);
        ConfirmAvailabilityRequest request = new ConfirmAvailabilityRequest(1L, "req-cb", START, END);

        assertThrows(HotelCallException.class, () -> client.confirm(1L, request));
        assertEquals(CircuitBreaker.State.OPEN, registry.circuitBreaker("hotelService").getState());

        HotelCallException rejected = assertThrows(HotelCallException.class,
                () -> client.confirm(1L, request));
        assertTrue(rejected.getMessage().contains("circuit breaker is open"));
    }

    private RestClient restClient() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(200);
        factory.setReadTimeout(200);
        return RestClient.builder()
                .baseUrl("http://localhost:1")
                .requestFactory(factory)
                .build();
    }

    private JwtService jwtService() {
        JwtService jwtService = mock(JwtService.class);
        when(jwtService.generateServiceToken(anyString())).thenReturn("service-token");
        return jwtService;
    }

    private HotelClientProperties properties() {
        return new HotelClientProperties("http://localhost:1",
                Duration.ofMillis(200), Duration.ofMillis(200),
                1, Duration.ofMillis(10), Duration.ofMillis(10));
    }
}
