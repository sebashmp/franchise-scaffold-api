package co.com.bancolombia.dynamodb;

import co.com.bancolombia.dynamodb.entity.FranchiseDocument;
import co.com.bancolombia.model.enums.TechnicalMessage;
import co.com.bancolombia.model.exception.TechnicalException;
import co.com.bancolombia.model.franchise.Franchise;
import co.com.bancolombia.model.franchise.gateways.FranchiseRepository;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbAsyncTable;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedAsyncClient;
import software.amazon.awssdk.enhanced.dynamodb.Key;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;

import java.util.Objects;

import static net.logstash.logback.argument.StructuredArguments.kv;

@Slf4j
@Component
public class FranchiseDynamoDbAdapter implements FranchiseRepository {

    private final DynamoDbAsyncTable<FranchiseDocument> table;
    private final DynamoDbMapper mapper;

    public FranchiseDynamoDbAdapter(DynamoDbEnhancedAsyncClient client, DynamoDbMapper mapper,
                                    DynamoDbProperties properties) {
        this.table = client.table(properties.getTables().getFranchises(),
                TableSchema.fromBean(FranchiseDocument.class));
        this.mapper = mapper;
    }

    @Override
    @CircuitBreaker(name = "dynamodb", fallbackMethod = "saveFallback")
    public Mono<Franchise> save(Franchise franchise) {
        log.info("Saving franchise", kv("id", franchise.getId()));
        FranchiseDocument doc = mapper.toDocument(franchise);
        return Mono.fromFuture(table.putItem(doc)).thenReturn(franchise);
    }

    @Override
    @CircuitBreaker(name = "dynamodb", fallbackMethod = "findByIdFallback")
    public Mono<Franchise> findById(String id) {
        log.info("Finding franchise", kv("id", id));
        Key key = Key.builder().partitionValue(id).build();
        return Mono.fromFuture(table.getItem(key))
                .filter(Objects::nonNull)
                .map(mapper::toDomain);
    }

    @Override
    @CircuitBreaker(name = "dynamodb", fallbackMethod = "updateFallback")
    public Mono<Franchise> update(Franchise franchise) {
        log.info("Updating franchise", kv("id", franchise.getId()));
        FranchiseDocument doc = mapper.toDocument(franchise);
        return Mono.fromFuture(table.updateItem(doc)).map(mapper::toDomain);
    }

    public Mono<Franchise> saveFallback(Franchise franchise, Throwable t) {
        log.warn("DynamoDB unavailable on franchise save", kv("error", t.getMessage()));
        return Mono.error(new TechnicalException(t, TechnicalMessage.DATABASE_UNAVAILABLE));
    }

    public Mono<Franchise> findByIdFallback(String id, Throwable t) {
        log.warn("DynamoDB unavailable on franchise findById", kv("id", id), kv("error", t.getMessage()));
        return Mono.error(new TechnicalException(t, TechnicalMessage.DATABASE_UNAVAILABLE));
    }

    public Mono<Franchise> updateFallback(Franchise franchise, Throwable t) {
        log.warn("DynamoDB unavailable on franchise update", kv("id", franchise.getId()), kv("error", t.getMessage()));
        return Mono.error(new TechnicalException(t, TechnicalMessage.DATABASE_UNAVAILABLE));
    }
}
