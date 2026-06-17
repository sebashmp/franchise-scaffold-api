package co.com.bancolombia.model.product.gateways;

import co.com.bancolombia.model.product.Product;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface ProductRepository {

    Mono<Product> save(Product product);

    Mono<Product> findById(String id);

    Mono<Product> findByIdAndBranchId(String id, String branchId);

    Flux<Product> findByBranchId(String branchId);

    Mono<Void> deleteByIdAndBranchId(String id, String branchId);

    Mono<Product> update(Product product);
}
