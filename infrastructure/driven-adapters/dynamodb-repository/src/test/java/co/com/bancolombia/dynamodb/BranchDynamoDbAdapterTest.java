package co.com.bancolombia.dynamodb;

import co.com.bancolombia.dynamodb.entity.BranchDocument;
import co.com.bancolombia.model.branch.Branch;
import co.com.bancolombia.model.enums.TechnicalMessage;
import co.com.bancolombia.model.exception.TechnicalException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.reactivestreams.Publisher;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbAsyncIndex;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbAsyncTable;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedAsyncClient;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;
import reactor.test.StepVerifier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;

@ExtendWith(MockitoExtension.class)
class BranchDynamoDbAdapterTest {

    @Mock
    DynamoDbEnhancedAsyncClient client;
    @Mock
    DynamoDbAsyncTable<BranchDocument> table;
    @Mock
    DynamoDbAsyncIndex<BranchDocument> franchiseIdIndex;
    @Mock
    DynamoDbMapper mapper;

    BranchDynamoDbAdapter adapter;

    @BeforeEach
    void setUp() {
        doReturn(table).when(client).table(eq("branches"), any(TableSchema.class));
        doReturn(franchiseIdIndex).when(table).index("franchiseId-index");
        adapter = new BranchDynamoDbAdapter(client, mapper, new DynamoDbProperties());
    }

    @Test
    void saveFallback_emitsDatabaseUnavailable() {
        assertDatabaseUnavailable(adapter.saveFallback(Branch.builder().id("b-1").build(), new RuntimeException("down")));
    }

    @Test
    void findByIdFallback_emitsDatabaseUnavailable() {
        assertDatabaseUnavailable(adapter.findByIdFallback("b-1", new RuntimeException("down")));
    }

    @Test
    void findByFranchiseIdFallback_emitsDatabaseUnavailable() {
        assertDatabaseUnavailable(adapter.findByFranchiseIdFallback("f-1", new RuntimeException("down")));
    }

    @Test
    void updateFallback_emitsDatabaseUnavailable() {
        assertDatabaseUnavailable(adapter.updateFallback(Branch.builder().id("b-1").build(), new RuntimeException("down")));
    }

    private void assertDatabaseUnavailable(Publisher<?> publisher) {
        StepVerifier.create(publisher)
                .expectErrorSatisfies(error -> {
                    assertThat(error).isInstanceOf(TechnicalException.class);
                    assertThat(((TechnicalException) error).getTechnicalMessage())
                            .isEqualTo(TechnicalMessage.DATABASE_UNAVAILABLE);
                })
                .verify();
    }
}
