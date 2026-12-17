
package com.mathan.nimbusvault.mapper;

import java.util.UUID;

import org.springframework.stereotype.Component;

import com.mathan.nimbusvault.dto.response.FileResponse;
import com.mathan.nimbusvault.entity.FileEntity;

@Component
public class FileMapper {

    public FileResponse toResponse(FileEntity file) {

        UUID folderId = file.getFolder() == null
                ? null
                : file.getFolder().getId();

        return new FileResponse(
                file.getId(),
                file.getFileName(),
                file.getContentType(),
                file.getSize(),
                file.getCreatedAt(),
                folderId
        );
    }
}
