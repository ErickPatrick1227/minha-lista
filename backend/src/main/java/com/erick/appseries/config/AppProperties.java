package com.erick.appseries.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public record AppProperties(Jwt jwt, Cors cors, Tmdb tmdb, Refresh refresh, Mail mail) {

    public AppProperties {
        if (jwt == null) {
            jwt = new Jwt(null, null);
        }
        if (cors == null) {
            cors = new Cors(null);
        }
        if (tmdb == null) {
            tmdb = new Tmdb(null, null);
        }
        if (refresh == null) {
            refresh = new Refresh(null);
        }
        if (mail == null) {
            mail = new Mail(null, null, null);
        }
    }

    public record Jwt(String secret, Long expirationDays) {
        public Jwt {
            if (secret == null || secret.isBlank()) {
                secret = "dev-only-secret-troque-em-producao-0123456789";
            }
            if (expirationDays == null || expirationDays <= 0) {
                expirationDays = 7L;
            }
        }
    }

    public record Cors(String allowedOrigins) {
        public Cors {
            if (allowedOrigins == null || allowedOrigins.isBlank()) {
                allowedOrigins = "http://localhost:3000";
            }
        }
    }

    public record Tmdb(String token, String apiKey) {
        public Tmdb {
            if (token == null) {
                token = "";
            }
            if (apiKey == null) {
                apiKey = "";
            }
        }
    }

    public record Mail(String brevoApiKey, String fromEmail, String fromName) {
        public Mail {
            if (brevoApiKey == null) brevoApiKey = "";
            if (fromEmail == null) fromEmail = "";
            if (fromName == null || fromName.isBlank()) fromName = "Minha Lista";
        }
    }

    public record Refresh(String cron) {
        public Refresh {
            if (cron == null || cron.isBlank()) {
                cron = "0 0 4 * * *";
            }
        }
    }
}
