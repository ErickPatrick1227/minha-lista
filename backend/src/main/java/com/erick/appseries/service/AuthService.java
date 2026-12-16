package com.erick.appseries.service;

import com.erick.appseries.domain.User;
import com.erick.appseries.dto.Dtos;
import com.erick.appseries.exception.ApiException;
import com.erick.appseries.repository.UserRepository;
import com.erick.appseries.security.JwtService;
import java.util.Locale;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder,
                       JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public Dtos.AuthResponseDto register(Dtos.RegisterRequest request) {
        String email = normalizeEmail(request.email());
        if (userRepository.existsByEmail(email)) {
            throw ApiException.conflict("Já existe uma conta com esse e-mail.");
        }
        User user = new User(request.name().trim(), email, passwordEncoder.encode(request.password()));
        userRepository.save(user);
        return new Dtos.AuthResponseDto(jwtService.generateToken(user), toDto(user));
    }

    @Transactional(readOnly = true)
    public Dtos.AuthResponseDto login(Dtos.LoginRequest request) {
        User user = userRepository.findByEmail(normalizeEmail(request.email()))
                .filter(found -> passwordEncoder.matches(request.password(), found.getPasswordHash()))
                .orElseThrow(() -> ApiException.unauthorized("E-mail ou senha inválidos."));
        return new Dtos.AuthResponseDto(jwtService.generateToken(user), toDto(user));
    }

    @Transactional(readOnly = true)
    public Dtos.UserDto me(Long userId) {
        return userRepository.findById(userId)
                .map(this::toDto)
                .orElseThrow(() -> ApiException.unauthorized("Você precisa estar logado para acessar isso."));
    }

    private Dtos.UserDto toDto(User user) {
        return new Dtos.UserDto(user.getId(), user.getName(), user.getEmail());
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
