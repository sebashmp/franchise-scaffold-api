package co.com.bancolombia.dynamodb;

import co.com.bancolombia.dynamodb.entity.BranchDocument;
import co.com.bancolombia.model.branch.Branch;
import co.com.bancolombia.model.branch.gateways.BranchRepository;
import co.com.bancolombia.model.enums.TechnicalMessage;
import co.com.bancolombia.model.exception.TechnicalException;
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
public class BranchDynamoDbAdapter implements BranchRepository {

    private final DynamoDbAsyncTable<BranchDocument> table;
    private final DynamoDbAsyncIndex<BranchDocument> franchiseIdIndex;
    private final DynamoDbMapper mapper;

    public BranchDynamoDbAdapter(DynamoDbEnhancedAsyncClient client, DynamoDbMapper mapper,
                                 DynamoDbProperties properties) {
        this.table = client.table(properties.getTables().getBranches(),
                TableSchema.fromBean(BranchDocument.class));
        this.franchiseIdIndex = this.table.index("franchiseId-index");
        this.mapper = mapper;
    }

    @Override
    @CircuitBreaker(name = "dynamodb", fallbackMethod = "saveFallback")
    public Mono<Branch> save(Branch branch) {
        log.info("Saving branch", kv("id", branch.getId()), kv("franchiseId", branch.getFranchiseId()));
        BranchDocument doc = mapper.toDocument(branch);
        return Mono.fromFuture(table.putItem(doc)).thenReturn(branch);
    }

    @Override
    @CircuitBreaker(name = "dynamodb", fallbackMethod = "findByIdFallback")
    public Mono<Branch> findById(String id) {
        log.info("Finding branch", kv("id", id));
        Key key = Key.builder().partitionValue(id).build();
        return Mono.fromFuture(table.getItem(key))
                .filter(Objects::nonNull)
                .map(mapper::toDomain);
    }

    @Override
    @CircuitBreaker(name = "dynamodb", fallbackMethod = "findByFranchiseIdFallback")
    public Flux<Branch> findByFranchiseId(String franchiseId) {
        log.info("Listing branches by franchise", kv("franchiseId", franchiseId));
        QueryEnhancedRequest request = QueryEnhancedRequest.builder()
                .queryConditional(QueryConditional.keyEqualTo(
                        Key.builder().partitionValue(franchiseId).build()))
                .build();
        return Flux.from(franchiseIdIndex.query(request))
                .flatMap(page -> Flux.fromIterable(page.items()))
                .map(mapper::toDomain);
    }

    @Override
    @CircuitBreaker(name = "dynamodb", fallbackMethod = "updateFallback")
    public Mono<Branch> update(Branch branch) {
        log.info("Updating branch", kv("id", branch.getId()));
        BranchDocument doc = mapper.toDocument(branch);
        return Mono.fromFuture(table.updateItem(doc)).map(mapper::toDomain);
    }

    public Mono<Branch> saveFallback(Branch branch, Throwable t) {
        log.warn("DynamoDB unavailable on branch save", kv("error", t.getMessage()));
        return Mono.error(new TechnicalException(t, TechnicalMessage.DATABASE_UNAVAILABLE));
    }

    public Mono<Branch> findByIdFallback(String id, Throwable t) {
        log.warn("DynamoDB unavailable on branch findById", kv("id", id), kv("error", t.getMessage()));
        return Mono.error(new TechnicalException(t, TechnicalMessage.DATABASE_UNAVAILABLE));
    }

    public Flux<Branch> findByFranchiseIdFallback(String franchiseId, Throwable t) {
        log.warn("DynamoDB unavailable on branch findByFranchiseId", kv("franchiseId", franchiseId), kv("error", t.getMessage()));
        return Flux.error(new TechnicalException(t, TechnicalMessage.DATABASE_UNAVAILABLE));
    }

    public Mono<Branch> updateFallback(Branch branch, Throwable t) {
        log.warn("DynamoDB unavailable on branch update", kv("id", branch.getId()), kv("error", t.getMessage()));
        return Mono.error(new TechnicalException(t, TechnicalMessage.DATABASE_UNAVAILABLE));
    }
}
