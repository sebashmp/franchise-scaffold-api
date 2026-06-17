package co.com.bancolombia.dynamodb;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "aws.dynamodb")
public class DynamoDbProperties {

    private String region;
    private String endpoint;
    private Tables tables = new Tables();

    @Getter
    @Setter
    public static class Tables {
        private String franchises = "franchises";
        private String branches = "branches";
        private String products = "products";
    }
}
