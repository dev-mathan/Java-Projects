
package com.mathan.nimbusvault.service;

import java.io.InputStream;

import java.time.LocalDateTime;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.mathan.nimbusvault.dto.response.FileResponse;
import com.mathan.nimbusvault.dto.response.SharedFileDownload;
import com.mathan.nimbusvault.entity.ActivityType;
import com.mathan.nimbusvault.entity.FileEntity;
import com.mathan.nimbusvault.entity.FileShare;
import com.mathan.nimbusvault.entity.FolderEntity;
import com.mathan.nimbusvault.entity.User;
import com.mathan.nimbusvault.exception.StorageException;
import com.mathan.nimbusvault.mapper.FileMapper;
import com.mathan.nimbusvault.repository.FileRepository;
import com.mathan.nimbusvault.repository.FileShareRepository;
import com.mathan.nimbusvault.repository.FolderRepository;
import com.mathan.nimbusvault.repository.PublicFileShareRepository;
import com.mathan.nimbusvault.repository.UserRepository;

@Service
public class FileService {

    private final StorageService storageService;
    private final FileRepository fileRepository;
    private final UserRepository userRepository;
    private final FolderRepository folderRepository;
    private final FileMapper fileMapper;
    private final FileShareRepository fileShareRepository;
    private final PublicFileShareRepository publicFileShareRepository;
    private final ActivityLogService activityLogService;

    public FileService(
            StorageService storageService,
            FileRepository fileRepository,
            UserRepository userRepository,
            FolderRepository folderRepository,
            FileMapper fileMapper,
            FileShareRepository fileShareRepository,
            PublicFileShareRepository publicFileShareRepository,
            ActivityLogService activityLogService) {

        this.storageService = storageService;
        this.fileRepository = fileRepository;
        this.userRepository = userRepository;
        this.folderRepository = folderRepository;
        this.fileMapper = fileMapper;
        this.fileShareRepository = fileShareRepository;
        this.publicFileShareRepository = publicFileShareRepository;
        this.activityLogService = activityLogService;
    }

    // Upload file into root or a selected folder
    @Transactional
    public FileResponse uploadFile(
            MultipartFile file,
            UUID userId,
            UUID folderId) {

        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("File cannot be empty");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new IllegalArgumentException("User not found"));

        FolderEntity folder = null;

        if (folderId != null) {
            folder = folderRepository
                    .findByIdAndUser_Id(folderId, userId)
                    .orElseThrow(() ->
                            new IllegalArgumentException("Folder not found"));
        }

        long fileSize = file.getSize();

        if (fileSize > user.getStorageLimit() - user.getStorageUsed()) {
            throw new IllegalArgumentException("Storage quota exceeded");
        }

        String originalFileName = file.getOriginalFilename();

        if (originalFileName == null || originalFileName.isBlank()) {
            throw new IllegalArgumentException("Invalid file name");
        }

        String objectName = UUID.randomUUID().toString();

        String contentType = file.getContentType();

        if (contentType == null
                || contentType.isBlank()
                || contentType.equalsIgnoreCase("application/octet-stream")) {

            contentType = detectContentType(originalFileName);
        }

        try (InputStream inputStream = file.getInputStream()) {

            storageService.uploadFile(
                    inputStream,
                    fileSize,
                    contentType,
                    objectName);

        } catch (Exception e) {
            throw new StorageException("File upload failed", e);
        }

        FileEntity fileEntity = new FileEntity();

        fileEntity.setFileName(originalFileName);
        fileEntity.setObjectName(objectName);
        fileEntity.setContentType(contentType);
        fileEntity.setSize(fileSize);
        fileEntity.setUser(user);
        fileEntity.setFolder(folder);

        FileEntity savedFile = fileRepository.save(fileEntity);

        user.setStorageUsed(user.getStorageUsed() + fileSize);
        userRepository.save(user);

        // Record upload activity
        activityLogService.logActivity(
                user,
                ActivityType.UPLOAD,
                "Uploaded file: " + originalFileName);

        return fileMapper.toResponse(savedFile);
    }

    // Detect MIME type using file extension
    private String detectContentType(String fileName) {

        int lastDot = fileName.lastIndexOf('.');

        if (lastDot == -1 || lastDot == fileName.length() - 1) {
            return "application/octet-stream";
        }

        String extension = fileName.substring(lastDot + 1).toLowerCase();

        return switch (extension) {
            case "mp4" -> "video/mp4";
            case "avi" -> "video/x-msvideo";
            case "mov" -> "video/quicktime";
            case "mkv" -> "video/x-matroska";
            case "jpg", "jpeg" -> "image/jpeg";
            case "png" -> "image/png";
            case "gif" -> "image/gif";
            case "webp" -> "image/webp";
            case "pdf" -> "application/pdf";
            case "txt" -> "text/plain";
            case "doc" -> "application/msword";
            case "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
            case "xls" -> "application/vnd.ms-excel";
            case "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
            case "zip" -> "application/zip";
            case "json" -> "application/json";
            case "csv" -> "text/csv";
            default -> "application/octet-stream";
        };
    }

    // Get user's active files with pagination
    @Transactional(readOnly = true)
    public Page<FileResponse> getUserFiles(UUID userId, Pageable pageable) {

        Page<FileEntity> files =
                fileRepository.findByUser_IdAndIsDeletedFalse(userId, pageable);

        return files.map(fileMapper::toResponse);
    }

    // Get deleted files (Trash) with pagination
    @Transactional(readOnly = true)
    public Page<FileResponse> getTrashFiles(UUID userId, Pageable pageable) {

        Page<FileEntity> deletedFiles =
                fileRepository.findByUser_IdAndIsDeletedTrue(userId, pageable);

        return deletedFiles.map(fileMapper::toResponse);
    }

    // Get active file details
    @Transactional(readOnly = true)
    public FileResponse getFileDetails(UUID fileId, UUID userId) {

        FileEntity file = fileRepository
                .findByIdAndUser_IdAndIsDeletedFalse(fileId, userId)
                .orElseThrow(() ->
                        new IllegalArgumentException("File not found"));

        return fileMapper.toResponse(file);
    }

    // Download active file
    @Transactional
    public InputStream downloadFile(UUID fileId, UUID userId) {

        FileEntity file = fileRepository
                .findByIdAndUser_IdAndIsDeletedFalse(fileId, userId)
                .orElseThrow(() ->
                        new IllegalArgumentException("File not found"));

        InputStream inputStream = storageService.downloadFile(file.getObjectName());

        User user = file.getUser();

        activityLogService.logActivity(
                user,
                ActivityType.DOWNLOAD,
                "Downloaded file: " + file.getFileName());

        return inputStream;
    }

    // Soft delete - Move file to Trash
    @Transactional
    public void deleteFile(UUID fileId, UUID userId) {

        FileEntity file = fileRepository
                .findByIdAndUser_IdAndIsDeletedFalse(fileId, userId)
                .orElseThrow(() ->
                        new IllegalArgumentException("File not found"));

        file.setDeleted(true);
        file.setDeletedAt(LocalDateTime.now());

        fileRepository.save(file);

        activityLogService.logActivity(
                file.getUser(),
                ActivityType.DELETE,
                "Moved file to Trash: " + file.getFileName());
    }

    // Rename active file
    @Transactional
    public void renameFile(
            UUID fileId,
            UUID userId,
            String newFileName) {

        if (newFileName == null || newFileName.isBlank()) {
            throw new IllegalArgumentException("File name cannot be empty");
        }

        FileEntity file = fileRepository
                .findByIdAndUser_IdAndIsDeletedFalse(fileId, userId)
                .orElseThrow(() ->
                        new IllegalArgumentException("File not found"));

        file.setFileName(newFileName.trim());

        fileRepository.save(file);
    }

    // Search user's active files
    @Transactional(readOnly = true)
    public Page<FileResponse> searchUserFiles(
            UUID userId,
            String fileName,
            Pageable pageable) {

        if (fileName == null || fileName.isBlank()) {
            throw new IllegalArgumentException(
                    "Search file name cannot be empty");
        }

        Page<FileEntity> files =
                fileRepository
                        .findByUser_IdAndIsDeletedFalseAndFileNameContainingIgnoreCase(
                                userId,
                                fileName.trim(),
                                pageable);

        return files.map(fileMapper::toResponse);
    }

    // Restore deleted file from Trash
    @Transactional
    public void restoreFile(UUID fileId, UUID userId) {

        FileEntity file = fileRepository
                .findByIdAndUser_IdAndIsDeletedTrue(fileId, userId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Deleted file not found in Trash"));

        file.setDeleted(false);
        file.setDeletedAt(null);

        fileRepository.save(file);
    }

    // Permanently delete file from Trash
    @Transactional
    public void permanentlyDeleteFile(UUID fileId, UUID userId) {

        FileEntity file = fileRepository
                .findByIdAndUser_IdAndIsDeletedTrue(fileId, userId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Deleted file not found in Trash"));

        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new IllegalArgumentException("User not found"));

        // Delete private shares associated with this file
        fileShareRepository.deleteByFile_Id(fileId);

        // Delete public links associated with this file
        publicFileShareRepository.deleteByFile_Id(fileId);

        // Delete the actual file from MinIO
        try {
            storageService.deleteFile(file.getObjectName());
        } catch (Exception e) {
            throw new StorageException(
                    "Failed to permanently delete file from storage", e);
        }

        // Delete file record from PostgreSQL
        fileRepository.delete(file);

        // Update user's storage usage
        long updatedStorage = Math.max(
                0L,
                user.getStorageUsed() - file.getSize());

        user.setStorageUsed(updatedStorage);

        userRepository.save(user);

        activityLogService.logActivity(
                user,
                ActivityType.DELETE,
                "Permanently deleted file: " + file.getFileName());
    }

    // Move active file into a folder or back to root
    @Transactional
    public void moveFile(UUID fileId, UUID userId, UUID folderId) {

        FileEntity file = fileRepository
                .findByIdAndUser_IdAndIsDeletedFalse(fileId, userId)
                .orElseThrow(() ->
                        new IllegalArgumentException("File not found"));

        if (folderId == null) {
            file.setFolder(null);
        } else {
            FolderEntity folder = folderRepository
                    .findByIdAndUser_Id(folderId, userId)
                    .orElseThrow(() ->
                            new IllegalArgumentException(
                                    "Destination folder not found"));

            file.setFolder(folder);
        }

        fileRepository.save(file);
    }

 // View a shared file
 @Transactional
 public SharedFileDownload viewSharedFile(
         UUID shareId,
         UUID userId) {

     FileShare share = fileShareRepository
             .findByIdAndSharedWith_Id(shareId, userId)
             .orElseThrow(() ->
                     new IllegalArgumentException(
                             "Shared file not found"));

     if (!"VIEW".equals(share.getPermission())) {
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

}
