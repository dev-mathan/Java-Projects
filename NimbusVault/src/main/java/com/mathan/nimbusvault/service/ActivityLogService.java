package com.mathan.nimbusvault.service;

import org.springframework.stereotype.Service;

import com.mathan.nimbusvault.entity.ActivityLog;
import com.mathan.nimbusvault.entity.ActivityType;
import com.mathan.nimbusvault.entity.User;
import com.mathan.nimbusvault.repository.ActivityLogRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ActivityLogService {

    private final ActivityLogRepository activityLogRepository;

    public void logActivity(User user, ActivityType activityType, String description) {

        ActivityLog activityLog = new ActivityLog();

        activityLog.setUser(user);
        activityLog.setActivityType(activityType);
        activityLog.setDescription(description);

        activityLogRepository.save(activityLog);
    }
}