package co.com.bancolombia;

import co.com.bancolombia.api.dto.BranchResponse;
import co.com.bancolombia.api.dto.FranchiseResponse;
import co.com.bancolombia.api.dto.ProductResponse;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.testcontainers.containers.localstack.LocalStackContainer;
import org.testcontainers.utility.DockerImageName;
import software.amazon.awssdk.services.dynamodb.DynamoDbAsyncClient;
import software.amazon.awssdk.services.dynamodb.model.*;

import java.time.Duration;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;
import static software.amazon.awssdk.services.dynamodb.model.BillingMode.PAY_PER_REQUEST;
import static software.amazon.awssdk.services.dynamodb.model.KeyType.HASH;
import static software.amazon.awssdk.services.dynamodb.model.ProjectionType.ALL;
import static software.amazon.awssdk.services.dynamodb.model.ScalarAttributeType.S;

@SpringBootTest(webEnvironment = RANDOM_PORT)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class FranchiseApiIntegrationTest {

    // Container started in static block so it's running before @DynamicPropertySource
    // evaluates its lambdas during ConfigurationProperties binding.
    static final LocalStackContainer localStack;

    static {
        localStack = new LocalStackContainer(DockerImageName.parse("localstack/localstack:3.5.0"))
                .withServices(LocalStackContainer.Service.DYNAMODB);
        localStack.start();
        // DefaultCredentialsProvider reads system properties before Spring context starts
        System.setProperty("aws.accessKeyId", "test");
        System.setProperty("aws.secretAccessKey", "test");
    }

    @DynamicPropertySource
    static void localStackProperties(DynamicPropertyRegistry registry) {
        registry.add("aws.dynamodb.endpoint",
                () -> localStack.getEndpointOverride(LocalStackContainer.Service.DYNAMODB).toString());
        registry.add("aws.dynamodb.region", localStack::getRegion);
    }

    @LocalServerPort
    private int port;

    @Autowired
    DynamoDbAsyncClient dynamoDbAsyncClient;

    // Built in @BeforeAll once the port is known
    WebTestClient webTestClient;

    // Shared state across ordered tests (PER_CLASS lifecycle)
    private String franchiseId;
    private String branchId;
    private String productId;

    @BeforeAll
    void setUp() {
        webTestClient = WebTestClient.bindToServer()
                .baseUrl("http://localhost:" + port)
                .responseTimeout(Duration.ofSeconds(30))
                .build();

        dynamoDbAsyncClient.createTable(b -> b
                .tableName("franchises")
                .attributeDefinitions(attr("id", S))
                .keySchema(pk("id"))
                .billingMode(PAY_PER_REQUEST)).join();

        dynamoDbAsyncClient.createTable(b -> b
                .tableName("branches")
                .attributeDefinitions(attr("id", S), attr("franchiseId", S))
                .keySchema(pk("id"))
                .globalSecondaryIndexes(gsi("franchiseId-index", "franchiseId"))
                .billingMode(PAY_PER_REQUEST)).join();

        dynamoDbAsyncClient.createTable(b -> b
                .tableName("products")
                .attributeDefinitions(attr("id", S), attr("branchId", S))
                .keySchema(pk("id"))
                .globalSecondaryIndexes(gsi("branchId-index", "branchId"))
                .billingMode(PAY_PER_REQUEST)).join();
    }

    // ─── Franchise endpoints ──────────────────────────────────────────────────

    @Test
    @Order(1)
    void createFranchise_validName_returns201() {
        FranchiseResponse resp = webTestClient.post().uri("/api/v1/franchises")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("name", "Acme Corp"))
                .exchange()
                .expectStatus().isCreated()
                .expectBody(FranchiseResponse.class)
                .returnResult().getResponseBody();

        assertThat(resp).isNotNull();
        assertThat(resp.getId()).isNotBlank();
        assertThat(resp.getName()).isEqualTo("Acme Corp");
        franchiseId = resp.getId();
    }

    @Test
    @Order(2)
    void createFranchise_blankName_returns400() {
        webTestClient.post().uri("/api/v1/franchises")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("name", ""))
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.errorCode").isEqualTo("INVALID_NAME");
    }

    @Test
    @Order(3)
    void updateFranchiseName_validName_returns200() {
        webTestClient.patch().uri("/api/v1/franchises/{id}", franchiseId)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("name", "Acme Corp Updated"))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.id").isEqualTo(franchiseId)
                .jsonPath("$.name").isEqualTo("Acme Corp Updated");
    }

    @Test
    @Order(4)
    void updateFranchiseName_notFound_returns404() {
        webTestClient.patch().uri("/api/v1/franchises/{id}", "non-existent-id")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("name", "Whatever"))
                .exchange()
                .expectStatus().isNotFound()
                .expectBody()
                .jsonPath("$.errorCode").isEqualTo("FRANCHISE_NOT_FOUND");
    }

    @Test
    @Order(5)
    void getTopStockProducts_noBranches_returnsEmptyList() {
        webTestClient.get().uri("/api/v1/franchises/{id}/top-products", franchiseId)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .json("[]");
    }

    // ─── Branch endpoints ──────────────────────────────────────────────────────

    @Test
    @Order(6)
    void addBranch_validName_returns201() {
        BranchResponse resp = webTestClient.post().uri("/api/v1/franchises/{id}/branches", franchiseId)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("name", "Downtown Branch"))
                .exchange()
                .expectStatus().isCreated()
                .expectBody(BranchResponse.class)
                .returnResult().getResponseBody();

        assertThat(resp).isNotNull();
        assertThat(resp.getId()).isNotBlank();
        assertThat(resp.getFranchiseId()).isEqualTo(franchiseId);
        branchId = resp.getId();
    }

    @Test
    @Order(7)
    void updateBranchName_validName_returns200() {
        webTestClient.patch().uri("/api/v1/branches/{id}", branchId)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("name", "Uptown Branch"))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.id").isEqualTo(branchId)
                .jsonPath("$.name").isEqualTo("Uptown Branch");
    }

    // ─── Product endpoints ─────────────────────────────────────────────────────

    @Test
    @Order(8)
    void addProduct_validData_returns201() {
        ProductResponse resp = webTestClient.post().uri("/api/v1/branches/{id}/products", branchId)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("name", "Widget A", "stock", 100))
                .exchange()
                .expectStatus().isCreated()
                .expectBody(ProductResponse.class)
                .returnResult().getResponseBody();

        assertThat(resp).isNotNull();
        assertThat(resp.getId()).isNotBlank();
        assertThat(resp.getBranchId()).isEqualTo(branchId);
        assertThat(resp.getStock()).isEqualTo(100);
        productId = resp.getId();
    }

    @Test
    @Order(9)
    void updateProductStock_validStock_returns200() {
        webTestClient.patch().uri("/api/v1/products/{id}/stock", productId)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("stock", 250))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.id").isEqualTo(productId)
                .jsonPath("$.stock").isEqualTo(250);
    }

    @Test
    @Order(10)
    void updateProductName_validName_returns200() {
        webTestClient.patch().uri("/api/v1/products/{id}", productId)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("name", "Widget B"))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.id").isEqualTo(productId)
                .jsonPath("$.name").isEqualTo("Widget B");
    }

    // ─── Top-stock integration scenario ───────────────────────────────────────

    @Test
    @Order(11)
    void getTopStockProducts_withProduct_returnsTopPerBranch() {
        webTestClient.get().uri("/api/v1/franchises/{id}/top-products", franchiseId)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$").isArray()
                .jsonPath("$[0].branchId").isEqualTo(branchId)
                .jsonPath("$[0].product.id").isEqualTo(productId)
                .jsonPath("$[0].product.stock").isEqualTo(250);
    }

    @Test
    @Order(12)
    void removeProduct_exists_returns204() {
        webTestClient.delete()
                .uri("/api/v1/branches/{branchId}/products/{productId}", branchId, productId)
                .exchange()
                .expectStatus().isNoContent();
    }

    @Test
    @Order(13)
    void getTopStockProducts_afterDelete_returnsEmptyList() {
        webTestClient.get().uri("/api/v1/franchises/{id}/top-products", franchiseId)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .json("[]");
    }

    // ─── Table creation helpers ────────────────────────────────────────────────

    private static AttributeDefinition attr(String name, ScalarAttributeType type) {
        return AttributeDefinition.builder().attributeName(name).attributeType(type).build();
    }

    private static KeySchemaElement pk(String name) {
        return KeySchemaElement.builder().attributeName(name).keyType(HASH).build();
    }

    private static GlobalSecondaryIndex gsi(String indexName, String pkAttribute) {
        return GlobalSecondaryIndex.builder()
                .indexName(indexName)
                .keySchema(KeySchemaElement.builder().attributeName(pkAttribute).keyType(HASH).build())
                .projection(Projection.builder().projectionType(ALL).build())
                .build();
    }
}
