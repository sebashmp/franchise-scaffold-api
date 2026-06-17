package co.com.bancolombia.usecase.product;

import co.com.bancolombia.model.branch.gateways.BranchRepository;
import co.com.bancolombia.model.exception.BranchNotFoundException;
import co.com.bancolombia.model.exception.InvalidNameException;
import co.com.bancolombia.model.exception.InvalidStockException;
import co.com.bancolombia.model.exception.ProductNotFoundException;
import co.com.bancolombia.model.product.Product;
import co.com.bancolombia.model.product.gateways.ProductRepository;
import lombok.RequiredArgsConstructor;
import reactor.core.publisher.Mono;

import java.util.UUID;

@RequiredArgsConstructor
public class ProductUseCase {

    private final BranchRepository branchRepository;
    private final ProductRepository productRepository;

    public Mono<Product> addProduct(String branchId, String name, int stock) {
        return Mono.justOrEmpty(name)
                .filter(n -> !n.isBlank())
                .switchIfEmpty(Mono.error(new InvalidNameException("Product name must not be blank.")))
                .flatMap(n -> Mono.just(stock)
                        .filter(s -> s >= 0)
                        .switchIfEmpty(Mono.error(new InvalidStockException("Stock must be equal to or greater than 0.")))
                        .flatMap(s -> branchRepository.findById(branchId)
                                .switchIfEmpty(Mono.error(new BranchNotFoundException(branchId)))
                                .map(branch -> Product.builder()
                                        .id(UUID.randomUUID().toString())
                                        .branchId(branchId)
                                        .name(n)
                                        .stock(s)
                                        .build())))
                .flatMap(productRepository::save);
    }

    public Mono<Void> removeProduct(String branchId, String productId) {
        return productRepository.findByIdAndBranchId(productId, branchId)
                .switchIfEmpty(Mono.error(new ProductNotFoundException(productId)))
                .flatMap(product -> productRepository.deleteByIdAndBranchId(productId, branchId));
    }

    public Mono<Product> updateProductStock(String productId, int newStock) {
        return Mono.just(newStock)
                .filter(s -> s >= 0)
                .switchIfEmpty(Mono.error(new InvalidStockException("Stock must be equal to or greater than 0.")))
                .flatMap(s -> productRepository.findById(productId)
                        .switchIfEmpty(Mono.error(new ProductNotFoundException(productId)))
                        .map(product -> product.toBuilder().stock(s).build()))
                .flatMap(productRepository::update);
    }

    public Mono<Product> updateProductName(String productId, String newName) {
        return Mono.justOrEmpty(newName)
                .filter(n -> !n.isBlank())
                .switchIfEmpty(Mono.error(new InvalidNameException("Product name must not be blank.")))
                .flatMap(n -> productRepository.findById(productId)
                        .switchIfEmpty(Mono.error(new ProductNotFoundException(productId)))
                        .map(product -> product.toBuilder().name(n).build()))
                .flatMap(productRepository::update);
    }
}
