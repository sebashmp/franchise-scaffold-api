package co.com.bancolombia.api;

import co.com.bancolombia.api.dto.AddBranchRequest;
import co.com.bancolombia.api.dto.UpdateNameRequest;
import co.com.bancolombia.usecase.branch.BranchUseCase;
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
public class BranchHandler {

    private final BranchUseCase branchUseCase;
    private final RestMapper restMapper;

    public Mono<ServerResponse> addBranch(ServerRequest request) {
        String franchiseId = request.pathVariable("franchiseId");
        log.info("POST /api/v1/franchises/{franchiseId}/branches", kv("franchiseId", franchiseId));
        return request.bodyToMono(AddBranchRequest.class)
                .flatMap(body -> branchUseCase.addBranch(franchiseId, body.getName()))
                .doOnNext(b -> log.info("Branch created", kv("id", b.getId()), kv("franchiseId", b.getFranchiseId())))
                .map(restMapper::toResponse)
                .flatMap(response -> ServerResponse.status(HttpStatus.CREATED)
                        .contentType(MediaType.APPLICATION_JSON)
                        .bodyValue(response));
    }

    public Mono<ServerResponse> updateBranchName(ServerRequest request) {
        String branchId = request.pathVariable("branchId");
        log.info("PATCH /api/v1/branches/{branchId}", kv("branchId", branchId));
        return request.bodyToMono(UpdateNameRequest.class)
                .flatMap(body -> branchUseCase.updateBranchName(branchId, body.getName()))
                .doOnNext(b -> log.info("Branch updated", kv("id", b.getId()), kv("name", b.getName())))
                .map(restMapper::toResponse)
                .flatMap(response -> ServerResponse.ok()
                        .contentType(MediaType.APPLICATION_JSON)
                        .bodyValue(response));
    }
}
