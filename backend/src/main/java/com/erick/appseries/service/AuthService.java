package com.erick.appseries.service;

import com.erick.appseries.domain.AuthCode;
import com.erick.appseries.domain.User;
import com.erick.appseries.dto.Dtos;
import com.erick.appseries.exception.ApiException;
import com.erick.appseries.repository.AuthCodeRepository;
import com.erick.appseries.repository.UserRepository;
import com.erick.appseries.security.JwtService;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private static final int MAX_LOGIN_FAILURES = 5;
    private static final Duration LOGIN_WINDOW = Duration.ofMinutes(15);
    private static final int MAX_CODE_ATTEMPTS = 5;
    private static final Duration CODE_VALIDITY = Duration.ofMinutes(15);
    private static final Duration RESEND_COOLDOWN = Duration.ofMinutes(1);

    private final UserRepository userRepository;
    private final AuthCodeRepository authCodeRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final EmailService emailService;
    private final SecureRandom random = new SecureRandom();
    private final Map<String, Deque<Instant>> loginFailures = new ConcurrentHashMap<>();

    public AuthService(UserRepository userRepository, AuthCodeRepository authCodeRepository,
                       PasswordEncoder passwordEncoder, JwtService jwtService, EmailService emailService) {
        this.userRepository = userRepository;
        this.authCodeRepository = authCodeRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.emailService = emailService;
    }

    @Transactional
    public Dtos.MessageDto register(Dtos.RegisterRequest request) {
        String email = normalizeEmail(request.email());
        var existing = userRepository.findByEmail(email);
        if (existing.isPresent()) {
            User user = existing.get();
            if (user.isEmailVerified()) {
                throw ApiException.conflict("Já existe uma conta com esse e-mail.");
            }
            user.changePassword(passwordEncoder.encode(request.password()));
            sendCode(user, AuthCode.Purpose.VERIFY_EMAIL, false);
            return new Dtos.MessageDto(email, "Enviamos um código de 6 dígitos para o seu e-mail.");
        }
        User user = new User(request.name().trim(), email, passwordEncoder.encode(request.password()));
        userRepository.save(user);
        sendCode(user, AuthCode.Purpose.VERIFY_EMAIL, false);
        return new Dtos.MessageDto(email, "Enviamos um código de 6 dígitos para o seu e-mail.");
    }

    @Transactional
    public Dtos.AuthResponseDto verifyEmail(Dtos.VerifyEmailRequest request) {
        User user = findUser(request.email());
        checkCode(user, AuthCode.Purpose.VERIFY_EMAIL, request.code());
        user.markEmailVerified();
        authCodeRepository.deleteByUserIdAndPurpose(user.getId(), AuthCode.Purpose.VERIFY_EMAIL.name());
        return new Dtos.AuthResponseDto(jwtService.generateToken(user), toDto(user));
    }

    @Transactional
    public Dtos.MessageDto resendCode(Dtos.EmailRequest request) {
        String email = normalizeEmail(request.email());
        userRepository.findByEmail(email)
                .filter(user -> !user.isEmailVerified())
                .ifPresent(user -> sendCode(user, AuthCode.Purpose.VERIFY_EMAIL, true));
        return new Dtos.MessageDto(email, "Se a conta existir e ainda não estiver confirmada, enviamos um novo código.");
    }

    @Transactional
    public Dtos.MessageDto forgotPassword(Dtos.EmailRequest request) {
        String email = normalizeEmail(request.email());
        userRepository.findByEmail(email)
                .ifPresent(user -> sendCode(user, AuthCode.Purpose.RESET_PASSWORD, true));
        return new Dtos.MessageDto(email, "Se a conta existir, enviamos um código para redefinir a senha.");
    }

    @Transactional
    public Dtos.AuthResponseDto resetPassword(Dtos.ResetPasswordRequest request) {
        User user = findUser(request.email());
        checkCode(user, AuthCode.Purpose.RESET_PASSWORD, request.code());
        user.changePassword(passwordEncoder.encode(request.newPassword()));
        user.markEmailVerified();
        authCodeRepository.deleteByUserIdAndPurpose(user.getId(), AuthCode.Purpose.RESET_PASSWORD.name());
        loginFailures.remove(user.getEmail());
        return new Dtos.AuthResponseDto(jwtService.generateToken(user), toDto(user));
    }

    @Transactional(readOnly = true)
    public Dtos.AuthResponseDto login(Dtos.LoginRequest request) {
        String email = normalizeEmail(request.email());
        checkLoginRate(email);
        User user = userRepository.findByEmail(email)
                .filter(found -> passwordEncoder.matches(request.password(), found.getPasswordHash()))
                .orElseGet(() -> {
                    registerLoginFailure(email);
                    throw ApiException.unauthorized("E-mail ou senha inválidos.");
                });
        if (!user.isEmailVerified()) {
            throw ApiException.forbidden("Confirme seu e-mail com o código que enviamos para entrar.");
        }
        loginFailures.remove(email);
        return new Dtos.AuthResponseDto(jwtService.generateToken(user), toDto(user));
    }

    @Transactional(readOnly = true)
    public Dtos.UserDto me(Long userId) {
        return userRepository.findById(userId)
                .map(this::toDto)
                .orElseThrow(() -> ApiException.unauthorized("Você precisa estar logado para acessar isso."));
    }

    private void sendCode(User user, AuthCode.Purpose purpose, boolean respectCooldown) {
        if (respectCooldown) {
            var last = authCodeRepository.findFirstByUserIdAndPurposeOrderByCreatedAtDesc(user.getId(), purpose.name());
            if (last.isPresent() && last.get().getCreatedAt().plus(RESEND_COOLDOWN).isAfter(Instant.now())) {
                return;
            }
        }
        authCodeRepository.deleteByUserIdAndPurpose(user.getId(), purpose.name());
        String code = String.format("%06d", random.nextInt(1_000_000));
        authCodeRepository.save(new AuthCode(user, purpose, passwordEncoder.encode(code),
                Instant.now().plus(CODE_VALIDITY)));
        emailService.sendCode(user.getEmail(), user.getName(), code, purpose == AuthCode.Purpose.RESET_PASSWORD);
    }

    private void checkCode(User user, AuthCode.Purpose purpose, String code) {
        AuthCode authCode = authCodeRepository
                .findFirstByUserIdAndPurposeOrderByCreatedAtDesc(user.getId(), purpose.name())
                .orElseThrow(() -> ApiException.badRequest("Código inválido ou expirado. Peça um novo código."));
        if (authCode.getExpiresAt().isBefore(Instant.now()) || authCode.getAttempts() >= MAX_CODE_ATTEMPTS) {
            throw ApiException.badRequest("Código inválido ou expirado. Peça um novo código.");
        }
        if (!passwordEncoder.matches(code.trim(), authCode.getCodeHash())) {
            authCode.registerAttempt();
            throw ApiException.badRequest("Código incorreto. Confira o e-mail e tente de novo.");
        }
    }

    private User findUser(String email) {
        return userRepository.findByEmail(normalizeEmail(email))
                .orElseThrow(() -> ApiException.badRequest("Código inválido ou expirado. Peça um novo código."));
    }

    private void checkLoginRate(String email) {
        Deque<Instant> failures = loginFailures.get(email);
        if (failures == null) return;
        Instant cutoff = Instant.now().minus(LOGIN_WINDOW);
        synchronized (failures) {
            failures.removeIf(at -> at.isBefore(cutoff));
            if (failures.size() >= MAX_LOGIN_FAILURES) {
                throw ApiException.forbidden("Muitas tentativas. Espere alguns minutos e tente de novo.");
            }
        }
    }

    private void registerLoginFailure(String email) {
        Deque<Instant> failures = loginFailures.computeIfAbsent(email, key -> new ArrayDeque<>());
        synchronized (failures) {
            failures.addLast(Instant.now());
        }
    }

    private Dtos.UserDto toDto(User user) {
        return new Dtos.UserDto(user.getId(), user.getName(), user.getEmail());
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
