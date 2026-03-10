package com.lifesync.service.impl;

import com.lifesync.dto.*;
import com.lifesync.exception.*;
import com.lifesync.model.*;
import com.lifesync.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserService {

    private final UserRepository  userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserProfileResponse getProfile(UUID userId) {
        User u = findUser(userId);
        return toProfileResponse(u);
    }

    @Transactional
    public UserProfileResponse updateProfile(UUID userId, UpdateProfileRequest req) {
        User u = findUser(userId);
        if (req.getFirstName() != null) u.setFirstName(req.getFirstName());
        if (req.getLastName()  != null) u.setLastName(req.getLastName());
        if (req.getAge()       != null) u.setAge(req.getAge());
        if (req.getGender()    != null) u.setGender(req.getGender());
        if (req.getWeightKg()  != null) u.setWeightKg(req.getWeightKg());
        if (req.getHeightCm()  != null) u.setHeightCm(req.getHeightCm());
        return toProfileResponse(userRepository.save(u));
    }

    @Transactional
    public void deleteAccount(UUID userId, DeleteAccountRequest req) {
        User u = findUser(userId);
        if (!passwordEncoder.matches(req.getConfirmPassword(), u.getPasswordHash())) {
            throw new InvalidCredentialsException();
        }
        userRepository.delete(u);
    }

    private User findUser(UUID id) {
        return userRepository.findById(id).orElseThrow(() -> new UserNotFoundException(id));
    }

    private UserProfileResponse toProfileResponse(User u) {
        return UserProfileResponse.builder()
                .id(u.getId()).email(u.getEmail())
                .firstName(u.getFirstName()).lastName(u.getLastName())
                .age(u.getAge()).gender(u.getGender())
                .weightKg(u.getWeightKg())
                .heightCm(u.getHeightCm())
                .createdAt(u.getCreatedAt()).updatedAt(u.getUpdatedAt())
                .build();
    }
}
