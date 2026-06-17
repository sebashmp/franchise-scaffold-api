package co.com.bancolombia.api;

import co.com.bancolombia.api.dto.BranchResponse;
import co.com.bancolombia.api.dto.FranchiseResponse;
import co.com.bancolombia.api.dto.ProductResponse;
import co.com.bancolombia.api.dto.TopStockResponse;
import co.com.bancolombia.model.branch.Branch;
import co.com.bancolombia.model.franchise.Franchise;
import co.com.bancolombia.model.franchise.TopStockResult;
import co.com.bancolombia.model.product.Product;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface RestMapper {
    FranchiseResponse toResponse(Franchise franchise);
    BranchResponse toResponse(Branch branch);
    ProductResponse toResponse(Product product);
    TopStockResponse toResponse(TopStockResult result);
}
