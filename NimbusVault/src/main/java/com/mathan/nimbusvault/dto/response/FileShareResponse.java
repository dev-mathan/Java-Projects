
package com.mathan.nimbusvault.dto.response;

import java.time.LocalDateTime;
import java.util.UUID;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class FileShareResponse {

    private UUID id;

    private UUID fileId;
    private String fileName;

    private UUID ownerId;
    private String ownerName;

    private UUID sharedWithUserId;
    private String sharedWithUserName;

    private String permission;

    private LocalDateTime createdAt;
}
