package co.com.bancolombia.model.exception;

import co.com.bancolombia.model.enums.TechnicalMessage;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public class ScaffoldException extends Exception {

    private final TechnicalMessage technicalMessage;

    public ScaffoldException(String message, TechnicalMessage technicalMessage) {
        super(message);
        this.technicalMessage = technicalMessage;
    }

    public ScaffoldException(Throwable throwable, TechnicalMessage technicalMessage) {
        super(throwable);
        this.technicalMessage = technicalMessage;
    }
}
