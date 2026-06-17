package co.com.bancolombia.model.exception;

import co.com.bancolombia.model.enums.TechnicalMessage;

public class ProductNotFoundException extends BusinessException {

    public ProductNotFoundException(String productId) {
        super("Product with id '" + productId + "' was not found.", TechnicalMessage.PRODUCT_NOT_FOUND);
    }
}
