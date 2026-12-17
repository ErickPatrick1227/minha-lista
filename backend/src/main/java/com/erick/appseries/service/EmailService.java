package com.erick.appseries.service;

import com.erick.appseries.config.AppProperties;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);
    private final AppProperties properties;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    public EmailService(AppProperties properties) {
        this.properties = properties;
    }

    public void sendCode(String toEmail, String toName, String code, boolean passwordReset) {
        AppProperties.Mail mail = properties.mail();
        if (mail.brevoApiKey().isBlank() || mail.fromEmail().isBlank()) {
            log.warn("E-mail não configurado (BREVO_API_KEY/EMAIL_FROM); código não enviado para {}", toEmail);
            return;
        }
        String subject = passwordReset ? "Código para redefinir sua senha" : "Confirme seu e-mail no Minha Lista";
        String action = passwordReset ? "redefinir sua senha" : "confirmar seu e-mail";
        String html = "<p>Olá, " + escape(toName) + "!</p>"
                + "<p>Seu código para " + action + " é:</p>"
                + "<p style=\"font-size:32px;font-weight:bold;letter-spacing:6px\">" + code + "</p>"
                + "<p>Ele vale por 15 minutos. Se não foi você, ignore este e-mail.</p>";
        String body = "{\"sender\":{\"name\":\"" + escapeJson(mail.fromName()) + "\",\"email\":\""
                + escapeJson(mail.fromEmail()) + "\"},\"to\":[{\"email\":\"" + escapeJson(toEmail)
                + "\",\"name\":\"" + escapeJson(toName) + "\"}],\"subject\":\"" + escapeJson(subject)
                + "\",\"htmlContent\":\"" + escapeJson(html) + "\"}";
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create("https://api.brevo.com/v3/smtp/email"))
                    .timeout(Duration.ofSeconds(10))
                    .header("api-key", mail.brevoApiKey())
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 300) {
                log.error("Brevo recusou o envio: HTTP {}", response.statusCode());
            }
        } catch (Exception e) {
            log.error("Falha ao enviar e-mail de código", e);
        }
    }

    private String escape(String value) {
        return value == null ? "" : value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private String escapeJson(String value) {
        return value == null ? "" : value.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\n", "\\n").replace("\r", "\\r");
    }
}
