package co.com.bancolombia.api.config;

import co.com.bancolombia.model.enums.TechnicalMessage;
import co.com.bancolombia.model.exception.BranchNotFoundException;
import co.com.bancolombia.model.exception.BusinessException;
import co.com.bancolombia.model.exception.FranchiseNotFoundException;
import co.com.bancolombia.model.exception.InvalidNameException;
import co.com.bancolombia.model.exception.InvalidStockException;
import co.com.bancolombia.model.exception.ProductNotFoundException;
import co.com.bancolombia.model.exception.TechnicalException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import reactor.test.StepVerifier;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalErrorHandlerTest {

    private final GlobalErrorHandler handler = new GlobalErrorHandler(new ObjectMapper());

    private MockServerWebExchange newExchange() {
        return MockServerWebExchange.from(MockServerHttpRequest.get("/api/v1/franchises/x").build());
    }

    private void assertHandled(Throwable ex, HttpStatus expectedStatus, String expectedCode) {
        MockServerWebExchange exchange = newExchange();
        StepVerifier.create(handler.handle(exchange, ex)).verifyComplete();

        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(expectedStatus);
        assertThat(exchange.getResponse().getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_JSON);
        StepVerifier.create(exchange.getResponse().getBodyAsString())
                .assertNext(body -> assertThat(body).contains(expectedCode))
                .verifyComplete();
    }

    @Test
    void franchiseNotFound_maps404() {
        assertHandled(new FranchiseNotFoundException("f-1"), HttpStatus.NOT_FOUND, "FRANCHISE_NOT_FOUND");
    }

    @Test
    void branchNotFound_maps404() {
        assertHandled(new BranchNotFoundException("b-1"), HttpStatus.NOT_FOUND, "BRANCH_NOT_FOUND");
    }

    @Test
    void productNotFound_maps404() {
        assertHandled(new ProductNotFoundException("p-1"), HttpStatus.NOT_FOUND, "PRODUCT_NOT_FOUND");
    }

    @Test
    void invalidName_maps400() {
        assertHandled(new InvalidNameException("blank"), HttpStatus.BAD_REQUEST, "INVALID_NAME");
    }

    @Test
    void invalidStock_maps400() {
        assertHandled(new InvalidStockException("negative"), HttpStatus.BAD_REQUEST, "INVALID_STOCK");
    }

    @Test
    void businessWithUnmappedCode_defaultsTo500() {
        assertHandled(new BusinessException(TechnicalMessage.INTERNAL_ERROR), HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR");
    }

    @Test
    void technicalDatabaseUnavailable_maps503() {
        assertHandled(new TechnicalException(new RuntimeException("down"), TechnicalMessage.DATABASE_UNAVAILABLE),
                HttpStatus.SERVICE_UNAVAILABLE, "DATABASE_UNAVAILABLE");
    }

    @Test
    void technicalInternalError_maps500() {
        assertHandled(new TechnicalException(new RuntimeException("boom"), TechnicalMessage.INTERNAL_ERROR),
                HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR");
    }

    @Test
    void unexpectedException_maps500InternalError() {
        assertHandled(new IllegalStateException("unexpected"), HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR");
    }
}
