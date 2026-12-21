
package com.mathan.nimbusvault.service;

import java.io.InputStream;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mathan.nimbusvault.dto.request.ShareFileRequest;
import com.mathan.nimbusvault.dto.response.FileShareResponse;
import com.mathan.nimbusvault.dto.response.SharedFileDownload;
import com.mathan.nimbusvault.entity.ActivityType;
import com.mathan.nimbusvault.entity.FileEntity;
import com.mathan.nimbusvault.entity.FileShare;
import com.mathan.nimbusvault.entity.User;
import com.mathan.nimbusvault.repository.FileRepository;
import com.mathan.nimbusvault.repository.FileShareRepository;
import com.mathan.nimbusvault.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class FileShareService {

    private final FileShareRepository fileShareRepository;
    private final FileRepository fileRepository;
    private final UserRepository userRepository;
    private final StorageService storageService;
    private final MailService mailService;
    private final ActivityLogService activityLogService;

    // Share a file with another user
    @Transactional
    public FileShareResponse shareFile(
            UUID fileId,
            UUID ownerId,
            ShareFileRequest request) {

        if (ownerId.equals(request.getSharedWithUserId())) {
            throw new IllegalArgumentException(
                    "You cannot share a file with yourself");
        }

        if (!"VIEW".equals(request.getPermission())
                && !"DOWNLOAD".equals(request.getPermission())) {
            throw new IllegalArgumentException(
                    "Permission must be VIEW or DOWNLOAD");
        }

        FileEntity file = fileRepository
                .findByIdAndUser_IdAndIsDeletedFalse(fileId, ownerId)
                .orElseThrow(() ->
                        new IllegalArgumentException("File not found"));

        User receiver = userRepository
                .findById(request.getSharedWithUserId())
                .orElseThrow(() ->
                        new IllegalArgumentException("Receiver not found"));

        if (fileShareRepository.existsByFile_IdAndSharedWith_Id(
                fileId, receiver.getId())) {
            throw new IllegalArgumentException(
                    "File is already shared with this user");
        }

        FileShare fileShare = new FileShare();
        fileShare.setFile(file);
        fileShare.setOwner(file.getUser());
        fileShare.setSharedWith(receiver);
        fileShare.setPermission(request.getPermission());

        FileShare savedShare = fileShareRepository.save(fileShare);

        // Record share activity
        activityLogService.logActivity(
                file.getUser(),
                ActivityType.SHARE,
                "Shared file: " + file.getFileName()
                        + " with " + receiver.getEmail()
                        + " (Permission: " + request.getPermission() + ")");

        // Send email notification to receiver
        mailService.sendFileShareNotification(
                receiver.getEmail(),
                file.getUser().getName(),
                file.getFileName(),
                request.getPermission(),
                savedShare.getId()
        );

        return mapToResponse(savedShare);
    }

    // List files shared with the logged-in user (NEWEST FIRST)
    @Transactional(readOnly = true)
    public List<FileShareResponse> getSharedWithMe(UUID userId) {

        return fileShareRepository.findBySharedWith_Id(userId)
                .stream()
                .sorted(Comparator.comparing(
                        FileShare::getCreatedAt
                ).reversed())
                .map(this::mapToResponse)
                .toList();
    }

    // List files shared by the logged-in user
    @Transactional(readOnly = true)
    public List<FileShareResponse> getSharedByMe(UUID userId) {

        return fileShareRepository.findByOwner_Id(userId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // Revoke a share (only the owner can revoke)
    @Transactional
    public void revokeShare(UUID shareId, UUID ownerId) {

        FileShare share = fileShareRepository
                .findByIdAndOwner_Id(shareId, ownerId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Share not found"));

        activityLogService.logActivity(
                share.getOwner(),
                ActivityType.SHARE,
                "Revoked sharing of file: "
                        + share.getFile().getFileName()
                        + " from " + share.getSharedWith().getEmail());

        fileShareRepository.delete(share);
    }

    // Download a shared file
    // Only DOWNLOAD permission is allowed
    @Transactional
    public SharedFileDownload downloadSharedFile(
            UUID shareId,
            UUID userId) {

        FileShare share = fileShareRepository
                .findByIdAndSharedWith_Id(shareId, userId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Shared file not found"));

        if (!"DOWNLOAD".equals(share.getPermission())) {
            throw new IllegalArgumentException(
                    "You do not have download permission");
        }

        FileEntity file = share.getFile();

        if (file.isDeleted()) {
            throw new IllegalArgumentException(
                    "This file is no longer available");
        }

        InputStream inputStream =
                storageService.downloadFile(file.getObjectName());

        // Record download activity for the recipient
        activityLogService.logActivity(
                share.getSharedWith(),
                ActivityType.DOWNLOAD,
                "Downloaded shared file: " + file.getFileName());

        return new SharedFileDownload(
                inputStream,
                file.getFileName(),
                file.getContentType(),
                file.getSize());
    }

    // View a shared file
    // Both VIEW and DOWNLOAD permissions are allowed
    @Transactional
    public SharedFileDownload viewSharedFile(
            UUID shareId,
            UUID userId) {

        FileShare share = fileShareRepository
                .findByIdAndSharedWith_Id(shareId, userId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Shared file not found"));

        if (!"VIEW".equals(share.getPermission())
                && !"DOWNLOAD".equals(share.getPermission())) {
            throw new IllegalArgumentException(
                    "You do not have view permission");
        }

        FileEntity file = share.getFile();

        if (file.isDeleted()) {
            throw new IllegalArgumentException(
                    "This file is no longer available");
        }

        InputStream inputStream =
                storageService.downloadFile(file.getObjectName());

        // Record view activity for the recipient
        activityLogService.logActivity(
                share.getSharedWith(),
                ActivityType.VIEW,
                "Viewed shared file: " + file.getFileName());

        return new SharedFileDownload(
                inputStream,
                file.getFileName(),
                file.getContentType(),
                file.getSize());
    }

    // Convert entity into response DTO
    private FileShareResponse mapToResponse(FileShare share) {

        return FileShareResponse.builder()
                .id(share.getId())
                .fileId(share.getFile().getId())
                .fileName(share.getFile().getFileName())
                .ownerId(share.getOwner().getId())
                .ownerName(share.getOwner().getName())
                .sharedWithUserId(share.getSharedWith().getId())
                .sharedWithUserName(share.getSharedWith().getName())
                .permission(share.getPermission())
                .createdAt(share.getCreatedAt())
                .build();
    }
}
