package co.com.bancolombia.usecase.franchise;

import co.com.bancolombia.model.branch.gateways.BranchRepository;
import co.com.bancolombia.model.exception.FranchiseNotFoundException;
import co.com.bancolombia.model.exception.InvalidNameException;
import co.com.bancolombia.model.franchise.Franchise;
import co.com.bancolombia.model.franchise.TopStockResult;
import co.com.bancolombia.model.franchise.gateways.FranchiseRepository;
import co.com.bancolombia.model.product.gateways.ProductRepository;
import lombok.RequiredArgsConstructor;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

@RequiredArgsConstructor
public class FranchiseUseCase {

    private final FranchiseRepository franchiseRepository;
    private final BranchRepository branchRepository;
    private final ProductRepository productRepository;

    public Mono<Franchise> createFranchise(String name) {
        return Mono.justOrEmpty(name)
                .filter(n -> !n.isBlank())
                .switchIfEmpty(Mono.error(new InvalidNameException("Franchise name must not be blank.")))
                .map(n -> Franchise.builder()
                        .id(UUID.randomUUID().toString())
                        .name(n)
                        .build())
                .flatMap(franchiseRepository::save);
    }

    public Mono<Franchise> updateFranchiseName(String franchiseId, String newName) {
        return Mono.justOrEmpty(newName)
                .filter(n -> !n.isBlank())
                .switchIfEmpty(Mono.error(new InvalidNameException("Franchise name must not be blank.")))
                .flatMap(n -> franchiseRepository.findById(franchiseId)
                        .switchIfEmpty(Mono.error(new FranchiseNotFoundException(franchiseId)))
                        .map(franchise -> franchise.toBuilder().name(n).build()))
                .flatMap(franchiseRepository::update);
    }

    public Flux<TopStockResult> getTopStockProductPerBranch(String franchiseId) {
        return franchiseRepository.findById(franchiseId)
                .switchIfEmpty(Mono.error(new FranchiseNotFoundException(franchiseId)))
                .flatMapMany(franchise -> branchRepository.findByFranchiseId(franchiseId))
                .flatMap(branch -> productRepository.findByBranchId(branch.getId())
                        .reduce((p1, p2) -> p1.getStock() >= p2.getStock() ? p1 : p2)
                        .map(topProduct -> TopStockResult.builder()
                                .branchId(branch.getId())
                                .branchName(branch.getName())
                                .product(topProduct)
                                .build()));
    }
}
