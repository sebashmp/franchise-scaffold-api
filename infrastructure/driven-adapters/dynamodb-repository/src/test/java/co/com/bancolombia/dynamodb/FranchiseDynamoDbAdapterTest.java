package co.com.bancolombia.dynamodb;

import co.com.bancolombia.dynamodb.entity.FranchiseDocument;
import co.com.bancolombia.model.enums.TechnicalMessage;
import co.com.bancolombia.model.exception.TechnicalException;
import co.com.bancolombia.model.franchise.Franchise;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.reactivestreams.Publisher;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbAsyncTable;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedAsyncClient;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;
import reactor.test.StepVerifier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;

@ExtendWith(MockitoExtension.class)
class FranchiseDynamoDbAdapterTest {

    @Mock
    DynamoDbEnhancedAsyncClient client;
    @Mock
    DynamoDbAsyncTable<FranchiseDocument> table;
    @Mock
    DynamoDbMapper mapper;

    FranchiseDynamoDbAdapter adapter;

    @BeforeEach
    void setUp() {
        doReturn(table).when(client).table(eq("franchises"), any(TableSchema.class));
        adapter = new FranchiseDynamoDbAdapter(client, mapper, new DynamoDbProperties());
    }

    @Test
    void saveFallback_emitsDatabaseUnavailable() {
        assertDatabaseUnavailable(adapter.saveFallback(Franchise.builder().id("f-1").build(), new RuntimeException("down")));
    }

    @Test
    void findByIdFallback_emitsDatabaseUnavailable() {
        assertDatabaseUnavailable(adapter.findByIdFallback("f-1", new RuntimeException("down")));
    }

    @Test
    void updateFallback_emitsDatabaseUnavailable() {
        assertDatabaseUnavailable(adapter.updateFallback(Franchise.builder().id("f-1").build(), new RuntimeException("down")));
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
