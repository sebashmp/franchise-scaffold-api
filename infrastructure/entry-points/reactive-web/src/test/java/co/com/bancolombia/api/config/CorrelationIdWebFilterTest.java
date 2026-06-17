package co.com.bancolombia.api.config;

import org.junit.jupiter.api.Test;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import static org.assertj.core.api.Assertions.assertThat;

class CorrelationIdWebFilterTest {

    private final CorrelationIdWebFilter filter = new CorrelationIdWebFilter();

    @Test
    void generatesMessageId_whenAbsent_publishesToContextAndResponseHeader() {
        MockServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/x").build());

        WebFilterChain chain = e -> Mono.deferContextual(ctx -> {
            assertThat(ctx.hasKey(CorrelationIdWebFilter.MESSAGE_ID_KEY)).isTrue();
            assertThat((String) ctx.get(CorrelationIdWebFilter.MESSAGE_ID_KEY)).isNotBlank();
            return Mono.empty();
        });

        StepVerifier.create(filter.filter(exchange, chain)).verifyComplete();

        assertThat(exchange.getResponse().getHeaders().getFirst(CorrelationIdWebFilter.MESSAGE_ID_HEADER)).isNotBlank();
    }

    @Test
    void reusesInboundMessageId() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/x")
                        .header(CorrelationIdWebFilter.MESSAGE_ID_HEADER, "abc-123")
                        .build());

        WebFilterChain chain = e -> Mono.deferContextual(ctx -> {
            assertThat((String) ctx.get(CorrelationIdWebFilter.MESSAGE_ID_KEY)).isEqualTo("abc-123");
            return Mono.empty();
        });

        StepVerifier.create(filter.filter(exchange, chain)).verifyComplete();

        assertThat(exchange.getResponse().getHeaders().getFirst(CorrelationIdWebFilter.MESSAGE_ID_HEADER))
                .isEqualTo("abc-123");
    }
}
