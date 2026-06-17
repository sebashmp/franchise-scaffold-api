package co.com.bancolombia.model.exception;

import co.com.bancolombia.model.enums.TechnicalMessage;

public class InvalidNameException extends BusinessException {

    public InvalidNameException(String message) {
        super(message, TechnicalMessage.INVALID_NAME);
    }
}
