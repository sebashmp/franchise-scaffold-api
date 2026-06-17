package co.com.bancolombia.model.exception;

import co.com.bancolombia.model.enums.TechnicalMessage;
import lombok.Getter;

@Getter
public class TechnicalException extends ScaffoldException {

    public TechnicalException(TechnicalMessage technicalMessage) {
        super(technicalMessage);
    }

    public TechnicalException(Throwable throwable, TechnicalMessage technicalMessage) {
        super(throwable, technicalMessage);
    }
}
