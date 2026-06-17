package co.com.bancolombia.usecase.branch;

import co.com.bancolombia.model.branch.Branch;
import co.com.bancolombia.model.branch.gateways.BranchRepository;
import co.com.bancolombia.model.exception.BranchNotFoundException;
import co.com.bancolombia.model.exception.FranchiseNotFoundException;
import co.com.bancolombia.model.exception.InvalidNameException;
import co.com.bancolombia.model.franchise.gateways.FranchiseRepository;
import lombok.RequiredArgsConstructor;
import reactor.core.publisher.Mono;

import java.util.UUID;

@RequiredArgsConstructor
public class BranchUseCase {

    private final FranchiseRepository franchiseRepository;
    private final BranchRepository branchRepository;

    public Mono<Branch> addBranch(String franchiseId, String name) {
        return Mono.justOrEmpty(name)
                .filter(n -> !n.isBlank())
                .switchIfEmpty(Mono.error(new InvalidNameException("Branch name must not be blank.")))
                .flatMap(n -> franchiseRepository.findById(franchiseId)
                        .switchIfEmpty(Mono.error(new FranchiseNotFoundException(franchiseId)))
                        .map(franchise -> Branch.builder()
                                .id(UUID.randomUUID().toString())
                                .franchiseId(franchiseId)
                                .name(n)
                                .build()))
                .flatMap(branchRepository::save);
    }

    public Mono<Branch> updateBranchName(String branchId, String newName) {
        return Mono.justOrEmpty(newName)
                .filter(n -> !n.isBlank())
                .switchIfEmpty(Mono.error(new InvalidNameException("Branch name must not be blank.")))
                .flatMap(n -> branchRepository.findById(branchId)
                        .switchIfEmpty(Mono.error(new BranchNotFoundException(branchId)))
                        .map(branch -> branch.toBuilder().name(n).build()))
                .flatMap(branchRepository::update);
    }
}
