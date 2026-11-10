package org.ru.controller;

import java.net.URI;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * Корень шлюза перенаправляет в агрегированный Swagger UI,
 * чтобы при открытии gateway сразу был виден список доступных запросов.
 */
@RestController
public class IndexController {

    private static final URI SWAGGER_UI = URI.create("/swagger-ui.html");

    @GetMapping("/")
    public Mono<Void> index(ServerWebExchange exchange) {
        exchange.getResponse().setStatusCode(HttpStatus.FOUND);
        exchange.getResponse().getHeaders().setLocation(SWAGGER_UI);
        return exchange.getResponse().setComplete();
    }
}
