package co.com.bancolombia.dynamodb;

import co.com.bancolombia.dynamodb.entity.BranchDocument;
import co.com.bancolombia.dynamodb.entity.FranchiseDocument;
import co.com.bancolombia.dynamodb.entity.ProductDocument;
import co.com.bancolombia.model.branch.Branch;
import co.com.bancolombia.model.franchise.Franchise;
import co.com.bancolombia.model.product.Product;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface DynamoDbMapper {

    FranchiseDocument toDocument(Franchise franchise);
    Franchise toDomain(FranchiseDocument document);

    BranchDocument toDocument(Branch branch);
    Branch toDomain(BranchDocument document);

    ProductDocument toDocument(Product product);
    Product toDomain(ProductDocument document);
}
