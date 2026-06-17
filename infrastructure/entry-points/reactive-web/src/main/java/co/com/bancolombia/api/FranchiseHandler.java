package co.com.bancolombia.api;

import co.com.bancolombia.api.dto.CreateFranchiseRequest;
import co.com.bancolombia.api.dto.TopStockResponse;
import co.com.bancolombia.api.dto.UpdateNameRequest;
import co.com.bancolombia.usecase.franchise.FranchiseUseCase;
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
public class FranchiseHandler {

    private final FranchiseUseCase franchiseUseCase;
    private final RestMapper restMapper;

    public Mono<ServerResponse> createFranchise(ServerRequest request) {
        log.info("POST /api/v1/franchises");
        return request.bodyToMono(CreateFranchiseRequest.class)
                .flatMap(body -> franchiseUseCase.createFranchise(body.getName()))
                .doOnNext(f -> log.info("Franchise created", kv("id", f.getId()), kv("name", f.getName())))
                .map(restMapper::toResponse)
                .flatMap(response -> ServerResponse.status(HttpStatus.CREATED)
                        .contentType(MediaType.APPLICATION_JSON)
                        .bodyValue(response));
    }

    public Mono<ServerResponse> updateFranchiseName(ServerRequest request) {
        String franchiseId = request.pathVariable("franchiseId");
        log.info("PATCH /api/v1/franchises/{franchiseId}", kv("franchiseId", franchiseId));
        return request.bodyToMono(UpdateNameRequest.class)
                .flatMap(body -> franchiseUseCase.updateFranchiseName(franchiseId, body.getName()))
                .doOnNext(f -> log.info("Franchise updated", kv("id", f.getId()), kv("name", f.getName())))
                .map(restMapper::toResponse)
                .flatMap(response -> ServerResponse.ok()
                        .contentType(MediaType.APPLICATION_JSON)
                        .bodyValue(response));
    }

    public Mono<ServerResponse> getTopStockProducts(ServerRequest request) {
        String franchiseId = request.pathVariable("franchiseId");
        log.info("GET /api/v1/franchises/{franchiseId}/top-products", kv("franchiseId", franchiseId));
        return franchiseUseCase.getTopStockProductPerBranch(franchiseId)
                .map(restMapper::toResponse)
                .collectList()
                .flatMap(results -> ServerResponse.ok()
                        .contentType(MediaType.APPLICATION_JSON)
                        .bodyValue(results));
    }
}
