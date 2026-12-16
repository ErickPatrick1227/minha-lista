package com.erick.appseries.exception;

import org.springframework.http.HttpStatus;

public class TmdbException extends ApiException {

    public TmdbException(String message) {
        super(HttpStatus.BAD_GATEWAY, message);
    }

    public static TmdbException unavailable() {
        return new TmdbException("O TMDB está indisponível no momento. Tente de novo em alguns minutos.");
    }
}
