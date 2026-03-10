package com.lifesync.service.impl;

import com.lifesync.dto.*;
import com.lifesync.exception.*;
import com.lifesync.model.User;
import com.lifesync.repository.UserRepository;
import com.lifesync.security.JwtTokenProvider;
import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {

    private final UserRepository   userRepository;
    private final PasswordEncoder  passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;

    @Transactional
    public TokenResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new EmailAlreadyExistsException(request.getEmail());
        }

        User user = User.builder()
                .email(request.getEmail())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .enabled(true)
                .build();

        User saved = userRepository.save(user);
        return buildTokenResponse(saved);
    }

    public TokenResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(request.getEmail())
                .filter(u -> passwordEncoder.matches(request.getPassword(), u.getPasswordHash()))
                .orElseThrow(InvalidCredentialsException::new);

        return buildTokenResponse(user);
    }

    public TokenResponse refresh(String authHeader) {
        String token = extractToken(authHeader);
        try {
            if (jwtTokenProvider.isBlacklisted(token)) {
                throw new TokenExpiredException();
            }
            UUID   userId = jwtTokenProvider.extractUserId(token);
            String email  = jwtTokenProvider.extractEmail(token);

            // Rotate: blacklist old refresh token
            jwtTokenProvider.blacklist(token);

            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new UserNotFoundException(userId));

            return buildTokenResponse(user);
        } catch (JwtException e) {
            throw new TokenExpiredException();
        }
    }

    public void logout(String authHeader, UUID userId) {
        String token = extractToken(authHeader);
        jwtTokenProvider.blacklist(token);
        log.debug("User {} logged out", userId);
    }

    // ─────────────────────────────────────────────────────────────────────────

    private TokenResponse buildTokenResponse(User user) {
        String access  = jwtTokenProvider.generateAccessToken(user.getId(), user.getEmail());
        String refresh = jwtTokenProvider.generateRefreshToken(user.getId(), user.getEmail());
        return TokenResponse.builder()
                .accessToken(access)
                .refreshToken(refresh)
                .tokenType("Bearer")
                .expiresIn(900)
                .user(UserSummaryDto.builder()
                        .id(user.getId())
                        .email(user.getEmail())
                        .firstName(user.getFirstName())
                        .lastName(user.getLastName())
                        .build())
                .build();
    }

    private String extractToken(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            throw new TokenExpiredException();
        }
        return authHeader.substring(7);
    }
}
