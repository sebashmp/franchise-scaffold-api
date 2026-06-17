package co.com.bancolombia.api;

import co.com.bancolombia.api.dto.AddProductRequest;
import co.com.bancolombia.api.dto.UpdateNameRequest;
import co.com.bancolombia.api.dto.UpdateStockRequest;
import co.com.bancolombia.usecase.product.ProductUseCase;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;
import reactor.core.publisher.Mono;

import static net.logstash.logback.argument.StructuredArguments.kv;

@Slf4j
@Component
@RequiredArgsConstructor
public class ProductHandler {

    private final ProductUseCase productUseCase;
    private final RestMapper restMapper;

    public Mono<ServerResponse> addProduct(ServerRequest request) {
        String branchId = request.pathVariable("branchId");
        log.info("POST /api/v1/branches/{branchId}/products", kv("branchId", branchId));
        return request.bodyToMono(AddProductRequest.class)
                .flatMap(body -> productUseCase.addProduct(branchId, body.getName(), body.getStock()))
                .doOnNext(p -> log.info("Product created", kv("id", p.getId()), kv("branchId", p.getBranchId())))
                .map(restMapper::toResponse)
                .flatMap(response -> ServerResponse.status(HttpStatus.CREATED)
                        .contentType(MediaType.APPLICATION_JSON)
                        .bodyValue(response));
    }

    public Mono<ServerResponse> removeProduct(ServerRequest request) {
        String branchId = request.pathVariable("branchId");
        String productId = request.pathVariable("productId");
        log.info("DELETE /api/v1/branches/{branchId}/products/{productId}",
                kv("branchId", branchId), kv("productId", productId));
        return productUseCase.removeProduct(branchId, productId)
                .doOnSuccess(v -> log.info("Product removed", kv("productId", productId), kv("branchId", branchId)))
                .then(ServerResponse.noContent().build());
    }

    public Mono<ServerResponse> updateProductStock(ServerRequest request) {
        String productId = request.pathVariable("productId");
        log.info("PATCH /api/v1/products/{productId}/stock", kv("productId", productId));
        return request.bodyToMono(UpdateStockRequest.class)
                .flatMap(body -> productUseCase.updateProductStock(productId, body.getStock()))
                .doOnNext(p -> log.info("Product stock updated", kv("id", p.getId()), kv("stock", p.getStock())))
                .map(restMapper::toResponse)
                .flatMap(response -> ServerResponse.ok()
                        .contentType(MediaType.APPLICATION_JSON)
                        .bodyValue(response));
    }

    public Mono<ServerResponse> updateProductName(ServerRequest request) {
        String productId = request.pathVariable("productId");
        log.info("PATCH /api/v1/products/{productId}", kv("productId", productId));
        return request.bodyToMono(UpdateNameRequest.class)
                .flatMap(body -> productUseCase.updateProductName(productId, body.getName()))
                .doOnNext(p -> log.info("Product name updated", kv("id", p.getId()), kv("name", p.getName())))
                .map(restMapper::toResponse)
                .flatMap(response -> ServerResponse.ok()
                        .contentType(MediaType.APPLICATION_JSON)
                        .bodyValue(response));
    }
}
