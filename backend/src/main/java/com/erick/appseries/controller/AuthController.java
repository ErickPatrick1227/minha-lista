package com.erick.appseries.controller;

import com.erick.appseries.dto.Dtos;
import com.erick.appseries.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ResponseEntity<Dtos.MessageDto> register(@Valid @RequestBody Dtos.RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
    }

    @PostMapping("/verify-email")
    public Dtos.AuthResponseDto verifyEmail(@Valid @RequestBody Dtos.VerifyEmailRequest request) {
        return authService.verifyEmail(request);
    }

    @PostMapping("/resend-code")
    public Dtos.MessageDto resendCode(@Valid @RequestBody Dtos.EmailRequest request) {
        return authService.resendCode(request);
    }

    @PostMapping("/forgot-password")
    public Dtos.MessageDto forgotPassword(@Valid @RequestBody Dtos.EmailRequest request) {
        return authService.forgotPassword(request);
    }

    @PostMapping("/reset-password")
    public Dtos.AuthResponseDto resetPassword(@Valid @RequestBody Dtos.ResetPasswordRequest request) {
        return authService.resetPassword(request);
    }

    @PostMapping("/login")
    public Dtos.AuthResponseDto login(@Valid @RequestBody Dtos.LoginRequest request) {
        return authService.login(request);
    }

    @GetMapping("/me")
    public Dtos.UserDto me(@AuthenticationPrincipal Long userId) {
        return authService.me(userId);
    }
}
