
package com.mathan.nimbusvault.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.mathan.nimbusvault.dto.response.DashboardStatsResponse;
import com.mathan.nimbusvault.entity.User;
import com.mathan.nimbusvault.exception.ResourceNotFoundException;
import com.mathan.nimbusvault.repository.FileRepository;
import com.mathan.nimbusvault.repository.FileShareRepository;
import com.mathan.nimbusvault.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private FileRepository fileRepository;

    @Mock
    private FileShareRepository fileShareRepository;

    @InjectMocks
    private DashboardService dashboardService;

    @Test
    void getDashboardStats_shouldReturnStats_whenUserExists() {

        String email = "testuser@gmail.com";
        UUID userId = UUID.randomUUID();

        User user = mock(User.class);

        when(user.getId()).thenReturn(userId);
        when(user.getStorageUsed()).thenReturn(5000L);

        when(userRepository.findByEmail(email))
                .thenReturn(Optional.of(user));

        when(fileRepository.countByUser_IdAndIsDeletedFalse(userId))
                .thenReturn(5L);

        when(fileShareRepository.countByOwner_Id(userId))
                .thenReturn(2L);

        DashboardStatsResponse response =
                dashboardService.getDashboardStats(email);

        assertEquals(5L, response.getTotalFiles());
        assertEquals(5000L, response.getStorageUsed());
        assertEquals(2L, response.getSharedCount());

        verify(userRepository).findByEmail(email);
        verify(fileRepository).countByUser_IdAndIsDeletedFalse(userId);
        verify(fileShareRepository).countByOwner_Id(userId);
    }

    @Test
    void getDashboardStats_shouldThrowException_whenUserNotFound() {

        String email = "unknown@gmail.com";

        when(userRepository.findByEmail(email))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> dashboardService.getDashboardStats(email)
        );

        verify(userRepository).findByEmail(email);

        verifyNoInteractions(fileRepository, fileShareRepository);
    }
}
