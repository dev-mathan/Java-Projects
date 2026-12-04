package com.mathan.nimbusvault.dto.response;

import java.time.LocalDateTime;
import java.util.UUID;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class FolderResponse {

    private UUID id;

    private String folderName;

    private UUID parentFolderId;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}