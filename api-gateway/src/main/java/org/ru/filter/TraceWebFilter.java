package org.ru.filter;

import lombok.extern.slf4j.Slf4j;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

import java.util.UUID;
import java.util.regex.Pattern;

@Slf4j
@Component
public class TraceWebFilter implements WebFilter, Ordered {

    public static final String HEADER = "X-Trace-Id";

    private static final Pattern VALID_TRACE_ID = Pattern.compile("[A-Za-z0-9._-]{8,64}");

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        String incoming = exchange.getRequest().getHeaders().getFirst(HEADER);
        String traceId = incoming != null && VALID_TRACE_ID.matcher(incoming).matches()
                ? incoming
                : UUID.randomUUID().toString();

        ServerWebExchange traced = exchange.mutate()
                .request(request -> request.headers(headers -> headers.set(HEADER, traceId)))
                .build();
        traced.getResponse().getHeaders().set(HEADER, traceId);

        long startedAt = System.nanoTime();
        return chain.filter(traced)
                .doFinally(signal -> log.info("traceId={} {} {} -> {} ({} ms)",
                        traceId,
                        traced.getRequest().getMethod(),
                        traced.getRequest().getURI().getPath(),
                        traced.getResponse().getStatusCode(),
                        (System.nanoTime() - startedAt) / 1_000_000));
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }
}
