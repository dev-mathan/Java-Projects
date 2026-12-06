
package com.mathan.nimbusvault.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.mathan.nimbusvault.dto.response.AdminUserResponse;
import com.mathan.nimbusvault.entity.User;
import com.mathan.nimbusvault.exception.ResourceNotFoundException;
import com.mathan.nimbusvault.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class AdminServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private AdminService adminService;

    @Test
    void getAllUsers_shouldReturnAllUsers() {

        User user = mock(User.class);

        when(userRepository.findAll()).thenReturn(List.of(user));

        List<AdminUserResponse> response = adminService.getAllUsers();

        assertEquals(1, response.size());

        verify(userRepository).findAll();
    }

    @Test
    void getUserById_shouldReturnUser_whenUserExists() {

        UUID userId = UUID.randomUUID();
        User user = mock(User.class);

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(user.getId()).thenReturn(userId);

        AdminUserResponse response = adminService.getUserById(userId);

        assertEquals(userId, response.getId());

        verify(userRepository).findById(userId);
    }

    @Test
    void getUserById_shouldThrowException_whenUserNotFound() {

        UUID userId = UUID.randomUUID();

        when(userRepository.findById(userId))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> adminService.getUserById(userId)
        );
    }

    @Test
    void disableUser_shouldDisableAccount() {

        UUID userId = UUID.randomUUID();
        User user = mock(User.class);

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        String result = adminService.disableUser(userId);

        assertFalse(user.getEnabled());

        assertEquals(
                "User account disabled successfully",
                result
        );

        verify(userRepository).save(user);
    }

    @Test
    void enableUser_shouldEnableAccount() {

        UUID userId = UUID.randomUUID();

        User user = new User();
        user.setEnabled(false);

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        String result = adminService.enableUser(userId);

        assertTrue(user.getEnabled());

        assertEquals(
                "User account enabled successfully",
                result
        );

        verify(userRepository).save(user);
    }

    @Test
    void changeStorageQuota_shouldUpdateQuota() {

        UUID userId = UUID.randomUUID();
        User user = mock(User.class);

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(user.getStorageUsed()).thenReturn(1000L);

        String result = adminService.changeStorageQuota(
                userId, 2000L);

        verify(user).setStorageLimit(2000L);
        verify(userRepository).save(user);

        assertEquals(
                "User storage quota updated successfully",
                result
        );
    }

    @Test
    void changeStorageQuota_shouldThrowException_whenQuotaIsInvalid() {

        UUID userId = UUID.randomUUID();
        User user = mock(User.class);

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        assertThrows(
                IllegalArgumentException.class,
                () -> adminService.changeStorageQuota(userId, 0L)
        );

        verify(userRepository, never()).save(user);
    }

    @Test
    void changeStorageQuota_shouldThrowException_whenQuotaIsBelowUsage() {

        UUID userId = UUID.randomUUID();
        User user = mock(User.class);

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(user.getStorageUsed()).thenReturn(5000L);

        assertThrows(
                IllegalArgumentException.class,
                () -> adminService.changeStorageQuota(userId, 4000L)
        );

        verify(userRepository, never()).save(user);
    }
}
