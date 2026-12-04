
package com.mathan.nimbusvault.controller;

import java.io.InputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;

import org.springframework.core.io.InputStreamResource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.mathan.nimbusvault.dto.request.MoveFileRequest;
import com.mathan.nimbusvault.dto.response.FileResponse;
import com.mathan.nimbusvault.dto.response.StorageUsageResponse;
import com.mathan.nimbusvault.entity.User;
import com.mathan.nimbusvault.repository.UserRepository;
import com.mathan.nimbusvault.service.FileService;

@RestController
@RequestMapping("/api/v1/files")
public class FileController {

    private final FileService fileService;
    private final UserRepository userRepository;

    public FileController(
            FileService fileService,
            UserRepository userRepository) {

        this.fileService = fileService;
        this.userRepository = userRepository;
    }

    // Get authenticated user
    private User getAuthenticatedUser(Authentication authentication) {

        String email = authentication.getName();

        return userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Authenticated user not found"));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public FileResponse uploadFile(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "folderId", required = false) UUID folderId,
            Authentication authentication) {

        User user = getAuthenticatedUser(authentication);

        return fileService.uploadFile(
                file,
                user.getId(),
                folderId);
    }

    // Get all active files with pagination and sorting
    @GetMapping
    public Page<FileResponse> getUserFiles(
            Authentication authentication,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String direction) {

        User user = getAuthenticatedUser(authentication);

        if (!sortBy.equals("fileName")
                && !sortBy.equals("createdAt")
                && !sortBy.equals("size")) {

            throw new IllegalArgumentException(
                    "Invalid sorting field. Allowed: fileName, createdAt, size");
        }

        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException(
                    "Invalid pagination values");
        }

        Sort sort = direction.equalsIgnoreCase("asc")
                ? Sort.by(sortBy).ascending()
                : direction.equalsIgnoreCase("desc")
                        ? Sort.by(sortBy).descending()
                        : null;

        if (sort == null) {
            throw new IllegalArgumentException(
                    "Invalid sort direction. Use asc or desc");
        }

        Pageable pageable = PageRequest.of(page, size, sort);

        return fileService.getUserFiles(user.getId(), pageable);
    }

    // Get deleted files (Trash) with pagination
    @GetMapping("/trash")
    public Page<FileResponse> getTrashFiles(
            Authentication authentication,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        User user = getAuthenticatedUser(authentication);

        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException(
                    "Invalid pagination values");
        }

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by("deletedAt").descending());

        return fileService.getTrashFiles(user.getId(), pageable);
    }

    // Get file details
    @GetMapping("/{fileId}")
    public FileResponse getFileDetails(
            @PathVariable UUID fileId,
            Authentication authentication) {

        User user = getAuthenticatedUser(authentication);

        return fileService.getFileDetails(fileId, user.getId());
    }

    // Download file
    @GetMapping("/{fileId}/download")
    public ResponseEntity<InputStreamResource> downloadFile(
            @PathVariable UUID fileId,
            Authentication authentication) {

        User user = getAuthenticatedUser(authentication);

        FileResponse file =
                fileService.getFileDetails(fileId, user.getId());

        InputStream inputStream =
                fileService.downloadFile(fileId, user.getId());

        MediaType mediaType;

        try {
            mediaType = MediaType.parseMediaType(file.contentType());
        } catch (Exception e) {
            mediaType = MediaType.APPLICATION_OCTET_STREAM;
        }

        return ResponseEntity.ok()
                .contentType(mediaType)
                .contentLength(file.size())
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment()
                                .filename(file.fileName())
                                .build()
                                .toString())
                .body(new InputStreamResource(inputStream));
    }

    // Soft delete - Move file to Trash
    @DeleteMapping("/{fileId}")
    public ResponseEntity<Void> deleteFile(
            @PathVariable UUID fileId,
            Authentication authentication) {

        User user = getAuthenticatedUser(authentication);

        fileService.deleteFile(fileId, user.getId());

        return ResponseEntity.noContent().build();
    }

    // Rename file
    @PutMapping("/{fileId}/rename")
    public ResponseEntity<String> renameFile(
            @PathVariable UUID fileId,
            @RequestParam String newFileName,
            Authentication authentication) {

        User user = getAuthenticatedUser(authentication);

        fileService.renameFile(
                fileId,
                user.getId(),
                newFileName);

        return ResponseEntity.ok("File renamed successfully");
    }

    // Search active files by filename
    @GetMapping("/search")
    public ResponseEntity<Page<FileResponse>> searchFiles(
            @RequestParam String fileName,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            Authentication authentication) {

        User user = getAuthenticatedUser(authentication);

        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException(
                    "Invalid pagination values");
        }

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by("createdAt").descending());

        Page<FileResponse> files = fileService.searchUserFiles(
                user.getId(),
                fileName,
                pageable);

        return ResponseEntity.ok(files);
    }

    // Get storage usage
    @GetMapping("/storage")
    public ResponseEntity<StorageUsageResponse> getStorageUsage(
            Authentication authentication) {

        User user = getAuthenticatedUser(authentication);

        long storageUsed = user.getStorageUsed();
        long storageLimit = user.getStorageLimit();

        long remainingStorage =
                Math.max(0, storageLimit - storageUsed);

        BigDecimal usagePercentage = BigDecimal.ZERO;

        if (storageLimit > 0) {
            usagePercentage = BigDecimal.valueOf(storageUsed)
                    .multiply(BigDecimal.valueOf(100))
                    .divide(
                            BigDecimal.valueOf(storageLimit),
                            2,
                            RoundingMode.HALF_UP);
        }

        StorageUsageResponse response = new StorageUsageResponse(
                storageUsed,
                storageLimit,
                remainingStorage,
                usagePercentage);

        return ResponseEntity.ok(response);
    }

    // Restore deleted file from Trash
    @PutMapping("/{fileId}/restore")
    public ResponseEntity<String> restoreFile(
            @PathVariable UUID fileId,
            Authentication authentication) {

        User user = getAuthenticatedUser(authentication);

        fileService.restoreFile(fileId, user.getId());

        return ResponseEntity.ok("File restored successfully");
    }

    // Permanently delete file from Trash
    @DeleteMapping("/{fileId}/permanent")
    public ResponseEntity<String> permanentlyDeleteFile(
            @PathVariable UUID fileId,
            Authentication authentication) {

        User user = getAuthenticatedUser(authentication);

        fileService.permanentlyDeleteFile(fileId, user.getId());

        return ResponseEntity.ok("File permanently deleted successfully");
    }

    // Move file into a folder or back to root
    @PutMapping("/{fileId}/move")
    public ResponseEntity<String> moveFile(
            @PathVariable UUID fileId,
            @RequestBody MoveFileRequest request,
            Authentication authentication) {

        User user = getAuthenticatedUser(authentication);

        fileService.moveFile(
                fileId,
                user.getId(),
                request.getFolderId());

        return ResponseEntity.ok("File moved successfully");
    }
}
