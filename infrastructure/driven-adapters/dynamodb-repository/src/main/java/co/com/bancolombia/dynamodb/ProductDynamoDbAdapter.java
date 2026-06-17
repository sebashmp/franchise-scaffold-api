package co.com.bancolombia.dynamodb;

import co.com.bancolombia.dynamodb.entity.ProductDocument;
import co.com.bancolombia.model.enums.TechnicalMessage;
import co.com.bancolombia.model.exception.TechnicalException;
import co.com.bancolombia.model.product.Product;
import co.com.bancolombia.model.product.gateways.ProductRepository;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbAsyncIndex;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbAsyncTable;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedAsyncClient;
import software.amazon.awssdk.enhanced.dynamodb.Key;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;
import software.amazon.awssdk.enhanced.dynamodb.model.QueryConditional;
import software.amazon.awssdk.enhanced.dynamodb.model.QueryEnhancedRequest;

import java.util.Objects;

import static net.logstash.logback.argument.StructuredArguments.kv;

@Slf4j
@Component
public class ProductDynamoDbAdapter implements ProductRepository {

    private final DynamoDbAsyncTable<ProductDocument> table;
    private final DynamoDbAsyncIndex<ProductDocument> branchIdIndex;
    private final DynamoDbMapper mapper;

    public ProductDynamoDbAdapter(DynamoDbEnhancedAsyncClient client, DynamoDbMapper mapper,
                                  DynamoDbProperties properties) {
        this.table = client.table(properties.getTables().getProducts(),
                TableSchema.fromBean(ProductDocument.class));
        this.branchIdIndex = this.table.index("branchId-index");
        this.mapper = mapper;
    }

    @Override
    @CircuitBreaker(name = "dynamodb", fallbackMethod = "saveFallback")
    public Mono<Product> save(Product product) {
        log.info("Saving product", kv("id", product.getId()), kv("branchId", product.getBranchId()));
        ProductDocument doc = mapper.toDocument(product);
        return Mono.fromFuture(table.putItem(doc)).thenReturn(product);
    }

    @Override
    @CircuitBreaker(name = "dynamodb", fallbackMethod = "findByIdFallback")
    public Mono<Product> findById(String id) {
        log.info("Finding product", kv("id", id));
        Key key = Key.builder().partitionValue(id).build();
        return Mono.fromFuture(table.getItem(key))
                .filter(Objects::nonNull)
                .map(mapper::toDomain);
    }

    @Override
    @CircuitBreaker(name = "dynamodb", fallbackMethod = "findByIdAndBranchIdFallback")
    public Mono<Product> findByIdAndBranchId(String productId, String branchId) {
        log.info("Finding product by id and branch", kv("productId", productId), kv("branchId", branchId));
        Key key = Key.builder().partitionValue(productId).build();
        return Mono.fromFuture(table.getItem(key))
                .filter(Objects::nonNull)
                .filter(doc -> branchId.equals(doc.getBranchId()))
                .map(mapper::toDomain);
    }

    @Override
    @CircuitBreaker(name = "dynamodb", fallbackMethod = "findByBranchIdFallback")
    public Flux<Product> findByBranchId(String branchId) {
        log.info("Listing products by branch", kv("branchId", branchId));
        QueryEnhancedRequest request = QueryEnhancedRequest.builder()
                .queryConditional(QueryConditional.keyEqualTo(
                        Key.builder().partitionValue(branchId).build()))
                .build();
        return Flux.from(branchIdIndex.query(request))
                .flatMap(page -> Flux.fromIterable(page.items()))
                .map(mapper::toDomain);
    }

    @Override
    @CircuitBreaker(name = "dynamodb", fallbackMethod = "deleteByIdAndBranchIdFallback")
    public Mono<Void> deleteByIdAndBranchId(String productId, String branchId) {
        log.info("Deleting product", kv("productId", productId), kv("branchId", branchId));
        Key key = Key.builder().partitionValue(productId).build();
        return Mono.fromFuture(table.deleteItem(key)).then();
    }

    @Override
    @CircuitBreaker(name = "dynamodb", fallbackMethod = "updateFallback")
    public Mono<Product> update(Product product) {
        log.info("Updating product", kv("id", product.getId()));
        ProductDocument doc = mapper.toDocument(product);
        return Mono.fromFuture(table.updateItem(doc)).map(mapper::toDomain);
    }

    public Mono<Product> saveFallback(Product product, Throwable t) {
        log.warn("DynamoDB unavailable on product save", kv("error", t.getMessage()));
        return Mono.error(new TechnicalException(t, TechnicalMessage.DATABASE_UNAVAILABLE));
    }

    public Mono<Product> findByIdFallback(String id, Throwable t) {
        log.warn("DynamoDB unavailable on product findById", kv("id", id), kv("error", t.getMessage()));
        return Mono.error(new TechnicalException(t, TechnicalMessage.DATABASE_UNAVAILABLE));
    }

    public Mono<Product> findByIdAndBranchIdFallback(String productId, String branchId, Throwable t) {
        log.warn("DynamoDB unavailable on product findByIdAndBranchId", kv("productId", productId), kv("error", t.getMessage()));
        return Mono.error(new TechnicalException(t, TechnicalMessage.DATABASE_UNAVAILABLE));
    }

    public Flux<Product> findByBranchIdFallback(String branchId, Throwable t) {
        log.warn("DynamoDB unavailable on product findByBranchId", kv("branchId", branchId), kv("error", t.getMessage()));
        return Flux.error(new TechnicalException(t, TechnicalMessage.DATABASE_UNAVAILABLE));
    }

    public Mono<Void> deleteByIdAndBranchIdFallback(String productId, String branchId, Throwable t) {
        log.warn("DynamoDB unavailable on product delete", kv("productId", productId), kv("error", t.getMessage()));
        return Mono.error(new TechnicalException(t, TechnicalMessage.DATABASE_UNAVAILABLE));
    }

    public Mono<Product> updateFallback(Product product, Throwable t) {
        log.warn("DynamoDB unavailable on product update", kv("id", product.getId()), kv("error", t.getMessage()));
        return Mono.error(new TechnicalException(t, TechnicalMessage.DATABASE_UNAVAILABLE));
    }
}
