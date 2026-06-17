package co.com.bancolombia.model.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum TechnicalMessage {
    
    // Business error messages
    FRANCHISE_NOT_FOUND("FRANCHISE_NOT_FOUND", "Franchise not found"),
    BRANCH_NOT_FOUND("BRANCH_NOT_FOUND", "Branch not found"),
    PRODUCT_NOT_FOUND("PRODUCT_NOT_FOUND", "Product not found"),
    INVALID_NAME("INVALID_NAME", "Name cannot be blank"),
    INVALID_STOCK("INVALID_STOCK", "Stock value must be non-negative"),

    // Technical error messages
    DATABASE_UNAVAILABLE("DATABASE_UNAVAILABLE", "Database is currently unavailable"),
    INTERNAL_ERROR("INTERNAL_ERROR", "An unexpected error occurred.");
    
    private final String code;
    private final String message;
    
    public static TechnicalMessage findByCode(String code) {
        for (TechnicalMessage message : values()) {
            if (message.getCode().equals(code)) {
                return message;
            }
        }
        return INTERNAL_ERROR;
    }
}
