package com.erick.appseries.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.erick.appseries.exception.ApiException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class ConfirmationValidatorTest {

    @Test
    void aceitaApagar() {
        assertDoesNotThrow(() -> ConfirmationValidator.validate("APAGAR"));
    }

    @Test
    void rejeitaConfirmacaoErradaCom400() {
        ApiException ex = assertThrows(ApiException.class,
                () -> ConfirmationValidator.validate("apagar"));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    }

    @Test
    void rejeitaConfirmacaoAusenteCom400() {
        ApiException ex = assertThrows(ApiException.class,
                () -> ConfirmationValidator.validate(null));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    }
}
