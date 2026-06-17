package co.com.bancolombia.model.exception;

import co.com.bancolombia.model.enums.TechnicalMessage;
import lombok.Getter;

@Getter
public class BusinessException extends ScaffoldException {

    public BusinessException(TechnicalMessage technicalMessage) {
        super(technicalMessage);
    }

    public BusinessException(String message, TechnicalMessage technicalMessage) {
        super(message, technicalMessage);
    }
}
