package co.com.bancolombia.model.exception;

import co.com.bancolombia.model.enums.TechnicalMessage;

public class InvalidStockException extends BusinessException {

    public InvalidStockException(String message) {
        super(message, TechnicalMessage.INVALID_STOCK);
    }
}
