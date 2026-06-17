package co.com.bancolombia.api.config;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;
import reactor.util.context.Context;

import java.util.UUID;

/**
 * Assigns a correlation id (messageId) to every request for traceability.
 * Reuses the inbound {@code X-Message-Id} header when present, otherwise generates one,
 * echoes it back in the response, and publishes it into the Reactor context so downstream
 * reactive operators can read it.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class CorrelationIdWebFilter implements WebFilter {

    public static final String MESSAGE_ID_HEADER = "X-Message-Id";
    public static final String MESSAGE_ID_KEY = "messageId";

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        String inbound = exchange.getRequest().getHeaders().getFirst(MESSAGE_ID_HEADER);
        String messageId = (inbound != null && !inbound.isBlank()) ? inbound : UUID.randomUUID().toString();

        exchange.getResponse().getHeaders().set(MESSAGE_ID_HEADER, messageId);

        return chain.filter(exchange)
                .contextWrite(Context.of(MESSAGE_ID_KEY, messageId));
    }
}
