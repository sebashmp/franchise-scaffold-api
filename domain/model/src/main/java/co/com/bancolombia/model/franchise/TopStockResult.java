package co.com.bancolombia.model.franchise;

import co.com.bancolombia.model.product.Product;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TopStockResult {

    private String branchId;
    private String branchName;
    private Product product;
}
