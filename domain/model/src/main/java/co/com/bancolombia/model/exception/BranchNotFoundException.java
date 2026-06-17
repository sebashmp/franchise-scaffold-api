package co.com.bancolombia.model.exception;

import co.com.bancolombia.model.enums.TechnicalMessage;

public class BranchNotFoundException extends BusinessException {

    public BranchNotFoundException(String branchId) {
        super("Branch with id '" + branchId + "' was not found.", TechnicalMessage.BRANCH_NOT_FOUND);
    }
}
