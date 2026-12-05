
package com.mathan.nimbusvault.service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mathan.nimbusvault.dto.request.PublicShareRequest;
import com.mathan.nimbusvault.dto.response.PublicShareResponse;
import com.mathan.nimbusvault.entity.FileEntity;
import com.mathan.nimbusvault.entity.PublicFileShare;
import com.mathan.nimbusvault.exception.PublicLinkExpiredException;
import com.mathan.nimbusvault.exception.ResourceNotFoundException;
import com.mathan.nimbusvault.repository.FileRepository;
import com.mathan.nimbusvault.repository.PublicFileShareRepository;

@Service
public class PublicFileShareService {

    private final FileRepository fileRepository;
    private final PublicFileShareRepository publicFileShareRepository;
    private final StorageService storageService;

    @Value("${app.base-url:http://localhost:8080}")
    private String baseUrl;

    public PublicFileShareService(
            FileRepository fileRepository,
            PublicFileShareRepository publicFileShareRepository,
            StorageService storageService) {

        this.fileRepository = fileRepository;
        this.publicFileShareRepository = publicFileShareRepository;
        this.storageService = storageService;
    }

    // Create public sharing link
    @Transactional
    public PublicShareResponse createPublicLink(
            UUID fileId,
            UUID ownerId,
            PublicShareRequest request) {

        FileEntity file = fileRepository
                .findByIdAndUser_IdAndIsDeletedFalse(fileId, ownerId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "File not found or you do not have permission"));

        PublicFileShare publicShare = new PublicFileShare();

        publicShare.setFile(file);
        publicShare.setOwner(file.getUser());
        publicShare.setShareToken(UUID.randomUUID().toString());

        LocalDateTime expiresAt = LocalDateTime.now()
                .plusMinutes(request.getExpiryMinutes());

        publicShare.setExpiresAt(expiresAt);

        PublicFileShare savedShare =
                publicFileShareRepository.save(publicShare);

        String publicUrl = baseUrl
                + "/api/v1/public/shares/"
                + savedShare.getShareToken();

        return new PublicShareResponse(
                savedShare.getId(),
                file.getId(),
                file.getFileName(),
                publicUrl,
                savedShare.getExpiresAt(),
                savedShare.getCreatedAt()
        );
    }

    // Access public sharing link
    @Transactional(readOnly = true)
    public String accessPublicLink(String token) {

        PublicFileShare publicShare = publicFileShareRepository
                .findByShareToken(token)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Public link not found"));

        LocalDateTime now = LocalDateTime.now();

        if (!publicShare.getExpiresAt().isAfter(now)) {
            throw new PublicLinkExpiredException(
                    "Public link has expired");
        }

        FileEntity file = publicShare.getFile();

        if (file.isDeleted()) {
            throw new ResourceNotFoundException(
                    "This file is no longer available");
        }

        long remainingSeconds = Duration.between(
                now,
                publicShare.getExpiresAt()
        ).getSeconds();

        int expirySeconds = (int) Math.max(
                1,
                Math.min(remainingSeconds, 604800)
        );

        return storageService.generatePresignedUrl(
                file.getObjectName(),
                expirySeconds
        );
    }

@Transactional
public void revokePublicLink(UUID shareId, UUID ownerId) {

    PublicFileShare publicShare = publicFileShareRepository
            .findByIdAndOwner_Id(shareId, ownerId)
            .orElseThrow(() -> new ResourceNotFoundException(
                    "Public share link not found"));

    publicFileShareRepository.delete(publicShare);
}

}
