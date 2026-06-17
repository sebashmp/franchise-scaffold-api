package co.com.bancolombia.model.exception;

import co.com.bancolombia.model.enums.TechnicalMessage;

public class FranchiseNotFoundException extends BusinessException {

    public FranchiseNotFoundException(String franchiseId) {
        super("Franchise with id '" + franchiseId + "' was not found.", TechnicalMessage.FRANCHISE_NOT_FOUND);
    }
}
