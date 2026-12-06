
package com.mathan.nimbusvault.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.mathan.nimbusvault.entity.ActivityLog;
import com.mathan.nimbusvault.entity.ActivityType;
import com.mathan.nimbusvault.entity.User;
import com.mathan.nimbusvault.repository.ActivityLogRepository;

@ExtendWith(MockitoExtension.class)
class ActivityLogServiceTest {

    @Mock
    private ActivityLogRepository activityLogRepository;

    @InjectMocks
    private ActivityLogService activityLogService;

    @Test
    void logActivity_shouldSaveActivityLogSuccessfully() {

        User user = mock(User.class);

        ActivityType activityType = ActivityType.UPLOAD;
        String description = "File uploaded successfully";

        activityLogService.logActivity(user, activityType, description);

        ArgumentCaptor<ActivityLog> captor =
                ArgumentCaptor.forClass(ActivityLog.class);

        verify(activityLogRepository).save(captor.capture());

        ActivityLog savedLog = captor.getValue();

        assertEquals(user, savedLog.getUser());
        assertEquals(activityType, savedLog.getActivityType());
        assertEquals(description, savedLog.getDescription());
    }

    @Test
    void logActivity_shouldSaveLoginActivity() {

        User user = mock(User.class);

        activityLogService.logActivity(
                user,
                ActivityType.LOGIN,
                "User logged in successfully"
        );

        verify(activityLogRepository).save(any(ActivityLog.class));
    }
}
