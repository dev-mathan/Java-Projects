
package com.mathan.nimbusvault.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mathan.nimbusvault.dto.response.AdminActivityLogResponse;
import com.mathan.nimbusvault.entity.ActivityLog;
import com.mathan.nimbusvault.repository.ActivityLogRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AdminActivityLogService {

    private final ActivityLogRepository activityLogRepository;

    @Transactional(readOnly = true)
    public List<AdminActivityLogResponse> getAllActivityLogs() {

        return activityLogRepository
                .findAllByOrderByCreatedAtDesc()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    private AdminActivityLogResponse mapToResponse(ActivityLog activityLog) {

        return new AdminActivityLogResponse(
                activityLog.getId(),
                activityLog.getUser().getId(),
                activityLog.getUser().getEmail(),
                activityLog.getActivityType(),
                activityLog.getDescription(),
                activityLog.getCreatedAt()
        );
    }
}
