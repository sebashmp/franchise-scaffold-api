package co.com.bancolombia.dynamodb;

import co.com.bancolombia.dynamodb.entity.ProductDocument;
import co.com.bancolombia.model.enums.TechnicalMessage;
import co.com.bancolombia.model.exception.TechnicalException;
import co.com.bancolombia.model.product.Product;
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
class ProductDynamoDbAdapterTest {

    @Mock
    DynamoDbEnhancedAsyncClient client;
    @Mock
    DynamoDbAsyncTable<ProductDocument> table;
    @Mock
    DynamoDbAsyncIndex<ProductDocument> branchIdIndex;
    @Mock
    DynamoDbMapper mapper;

    ProductDynamoDbAdapter adapter;

    @BeforeEach
    void setUp() {
        doReturn(table).when(client).table(eq("products"), any(TableSchema.class));
        doReturn(branchIdIndex).when(table).index("branchId-index");
        adapter = new ProductDynamoDbAdapter(client, mapper, new DynamoDbProperties());
    }

    @Test
    void saveFallback_emitsDatabaseUnavailable() {
        assertDatabaseUnavailable(adapter.saveFallback(Product.builder().id("p-1").build(), new RuntimeException("down")));
    }

    @Test
    void findByIdFallback_emitsDatabaseUnavailable() {
        assertDatabaseUnavailable(adapter.findByIdFallback("p-1", new RuntimeException("down")));
    }

    @Test
    void findByIdAndBranchIdFallback_emitsDatabaseUnavailable() {
        assertDatabaseUnavailable(adapter.findByIdAndBranchIdFallback("p-1", "b-1", new RuntimeException("down")));
    }

    @Test
    void findByBranchIdFallback_emitsDatabaseUnavailable() {
        assertDatabaseUnavailable(adapter.findByBranchIdFallback("b-1", new RuntimeException("down")));
    }

    @Test
    void deleteByIdAndBranchIdFallback_emitsDatabaseUnavailable() {
        assertDatabaseUnavailable(adapter.deleteByIdAndBranchIdFallback("p-1", "b-1", new RuntimeException("down")));
    }

    @Test
    void updateFallback_emitsDatabaseUnavailable() {
        assertDatabaseUnavailable(adapter.updateFallback(Product.builder().id("p-1").build(), new RuntimeException("down")));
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
