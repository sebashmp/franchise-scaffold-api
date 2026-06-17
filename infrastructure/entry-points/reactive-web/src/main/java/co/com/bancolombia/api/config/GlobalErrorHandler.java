package co.com.bancolombia.api.config;

import co.com.bancolombia.api.dto.ErrorResponse;
import co.com.bancolombia.model.exception.BusinessException;
import co.com.bancolombia.model.exception.TechnicalException;
import com.fasterxml.jackson.core.JsonProcessingException;
import java.nio.charset.StandardCharsets;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebExceptionHandler;
import reactor.core.publisher.Mono;

import static net.logstash.logback.argument.StructuredArguments.kv;

@Slf4j
@Component
@Order(-2)
@RequiredArgsConstructor
public class GlobalErrorHandler implements WebExceptionHandler {

    private final ObjectMapper objectMapper;

    @Override
    public Mono<Void> handle(ServerWebExchange exchange, Throwable ex) {
        HttpStatus status;
        ErrorResponse body;

        if (ex instanceof BusinessException be) {
            String code = be.getTechnicalMessage().getCode();
            status = resolveBusinessStatus(code);
            body = new ErrorResponse(code, be.getMessage());
            log.warn("Business error", kv("errorCode", code), kv("status", status.value()));
        } else if (ex instanceof TechnicalException te) {
            String code = te.getTechnicalMessage().getCode();
            status = resolveTechnicalStatus(code);
            body = new ErrorResponse(code, te.getTechnicalMessage().getMessage());
            log.error("Technical error", kv("errorCode", code), kv("status", status.value()));
        } else {
            status = HttpStatus.INTERNAL_SERVER_ERROR;
            body = new ErrorResponse("INTERNAL_ERROR", "An unexpected error occurred.");
            log.error("Unexpected error", kv("exception", ex.getClass().getName()), kv("message", ex.getMessage()));
        }

        exchange.getResponse().setStatusCode(status);
        exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);

        byte[] bytes;
        try {
            bytes = objectMapper.writeValueAsBytes(body);
        } catch (JsonProcessingException e) {
            bytes = "{\"errorCode\":\"INTERNAL_ERROR\",\"message\":\"An unexpected error occurred.\"}".getBytes(StandardCharsets.UTF_8);
        }

        var buffer = exchange.getResponse().bufferFactory().wrap(bytes);
        return exchange.getResponse().writeWith(Mono.just(buffer));
    }

    private HttpStatus resolveBusinessStatus(String code) {
        return switch (code) {
            case "FRANCHISE_NOT_FOUND", "BRANCH_NOT_FOUND", "PRODUCT_NOT_FOUND" -> HttpStatus.NOT_FOUND;
            case "INVALID_NAME", "INVALID_STOCK" -> HttpStatus.BAD_REQUEST;
            default -> HttpStatus.INTERNAL_SERVER_ERROR;
        };
    }

    private HttpStatus resolveTechnicalStatus(String code) {
        return "DATABASE_UNAVAILABLE".equals(code) ? HttpStatus.SERVICE_UNAVAILABLE : HttpStatus.INTERNAL_SERVER_ERROR;
    }
}
