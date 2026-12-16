package com.erick.appseries.service;

import com.erick.appseries.exception.ApiException;

public final class ConfirmationValidator {

    public static final String REQUIRED_CONFIRMATION = "APAGAR";

    private ConfirmationValidator() {
    }

    public static void validate(String confirmation) {
        if (confirmation == null || !REQUIRED_CONFIRMATION.equals(confirmation.trim())) {
            throw ApiException.badRequest(
                    "Confirmação inválida. Digite APAGAR para confirmar a exclusão dos seus dados.");
        }
    }
}
