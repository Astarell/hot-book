package org.ru.handler;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.ru.filter.TraceWebFilter;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.server.ServerAuthenticationEntryPoint;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;

@Component
@RequiredArgsConstructor
public class RestAuthenticationEntryPoint implements ServerAuthenticationEntryPoint {

    private final ObjectMapper objectMapper;

    @Override
    public Mono<Void> commence(ServerWebExchange exchange, AuthenticationException exception) {
        return ErrorResponseWriter.write(exchange, objectMapper,
                HttpStatus.UNAUTHORIZED, "Требуется аутентификация");
    }

    static final class ErrorResponseWriter {

        private ErrorResponseWriter() {
        }

        static Mono<Void> write(ServerWebExchange exchange,
                                ObjectMapper objectMapper,
                                HttpStatus status,
                                String message) {
            ServerHttpResponse response = exchange.getResponse();
            response.setStatusCode(status);
            response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
            String traceId = response.getHeaders().getFirst(TraceWebFilter.HEADER);
            byte[] body;
            try {
                body = objectMapper.writeValueAsBytes(new GatewayError(message, traceId));
            } catch (JsonProcessingException e) {
                body = ("{\"message\":\"" + message + "\"}").getBytes(StandardCharsets.UTF_8);
            }
            return response.writeWith(Mono.just(response.bufferFactory().wrap(body)));
        }
    }
}
