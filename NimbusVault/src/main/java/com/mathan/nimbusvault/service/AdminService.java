
package com.mathan.nimbusvault.service;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mathan.nimbusvault.dto.response.AdminUserResponse;
import com.mathan.nimbusvault.entity.User;
import com.mathan.nimbusvault.enums.Role;
import com.mathan.nimbusvault.exception.ResourceNotFoundException;
import com.mathan.nimbusvault.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AdminService {

    private final UserRepository userRepository;

    public List<AdminUserResponse> getAllUsers() {

        return userRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    public AdminUserResponse getUserById(UUID userId) {

        User user = findUser(userId);

        return mapToResponse(user);
    }

    @Transactional
    public String disableUser(UUID userId) {

        User user = findUser(userId);

        user.setEnabled(false);
        userRepository.save(user);

        return "User account disabled successfully";
    }

    @Transactional
    public String enableUser(UUID userId) {

        User user = findUser(userId);

        user.setEnabled(true);
        userRepository.save(user);

        return "User account enabled successfully";
    }

    @Transactional
    public String changeStorageQuota(UUID userId, Long newStorageLimit) {

        User user = findUser(userId);

        if (newStorageLimit == null || newStorageLimit <= 0) {
            throw new IllegalArgumentException(
                    "Storage quota must be greater than zero");
        }

        if (newStorageLimit < user.getStorageUsed()) {
            throw new IllegalArgumentException(
                    "Storage quota cannot be less than current storage usage");
        }

        user.setStorageLimit(newStorageLimit);
        userRepository.save(user);

        return "User storage quota updated successfully";
    }

    // =========================================================
    // PROMOTE USER TO ADMIN
    // =========================================================

    @Transactional
    public String promoteUserToAdmin(UUID userId) {

        User user = findUser(userId);

        if (user.getRole() == Role.ADMIN) {
            throw new IllegalArgumentException(
                    "User is already an ADMIN");
        }

        if (!Boolean.TRUE.equals(user.getEnabled())) {
            throw new IllegalArgumentException(
                    "Cannot promote a disabled account");
        }

        if (!Boolean.TRUE.equals(user.getEmailVerified())) {
            throw new IllegalArgumentException(
                    "User must verify their email before promotion");
        }

        user.setRole(Role.ADMIN);
        userRepository.save(user);

        return "User promoted to ADMIN successfully";
    }

    // =========================================================
    // DEMOTE ADMIN TO USER
    // =========================================================

    @Transactional
    public String demoteAdminToUser(UUID userId) {

        User user = findUser(userId);

        if (user.getRole() != Role.ADMIN) {
            throw new IllegalArgumentException(
                    "User is not an ADMIN");
        }

        long adminCount = userRepository.findAll()
                .stream()
                .filter(existingUser -> existingUser.getRole() == Role.ADMIN)
                .count();

        if (adminCount <= 1) {
            throw new IllegalArgumentException(
                    "Cannot demote the last ADMIN account");
        }

        user.setRole(Role.USER);
        userRepository.save(user);

        return "ADMIN successfully demoted to USER";
    }

    // =========================================================
    // FIND USER
    // =========================================================

    private User findUser(UUID userId) {

        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "User not found with ID: " + userId));
    }

    // =========================================================
    // MAP RESPONSE
    // =========================================================

    private AdminUserResponse mapToResponse(User user) {

        AdminUserResponse response = new AdminUserResponse();

        response.setId(user.getId());
        response.setName(user.getName());
        response.setEmail(user.getEmail());
        response.setRole(user.getRole());
        response.setEnabled(user.getEnabled());
        response.setEmailVerified(user.getEmailVerified());
        response.setMobileVerified(user.getMobileVerified());
        response.setStorageUsed(user.getStorageUsed());
        response.setStorageLimit(user.getStorageLimit());

        return response;
    }
}
