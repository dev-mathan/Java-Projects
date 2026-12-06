
package com.mathan.nimbusvault.dto.response;

import java.time.LocalDateTime;
import java.util.UUID;

import com.mathan.nimbusvault.entity.ActivityType;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class AdminActivityLogResponse {

    private UUID id;

    private UUID userId;

    private String userEmail;

    private ActivityType activityType;

    private String description;

    private LocalDateTime createdAt;
}
