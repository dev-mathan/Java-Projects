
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

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/v1/files")
@Tag(
    name = "File Management",
    description = "APIs for uploading, downloading, managing, searching and organizing files."
)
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

    @Operation(
        summary = "Upload a file",
        description = "Uploads a file to NimbusVault. Optionally provide a folder ID to upload the file into a specific folder. Maximum upload size is 100 MB."
    )
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public FileResponse uploadFile(
            @Parameter(description = "File to upload", required = true)
            @RequestParam("file") MultipartFile file,

            @Parameter(description = "Optional folder ID where the file should be stored")
            @RequestParam(value = "folderId", required = false) UUID folderId,

            Authentication authentication) {

        User user = getAuthenticatedUser(authentication);

        return fileService.uploadFile(
                file,
                user.getId(),
                folderId);
    }

    @Operation(
        summary = "Get all active files",
        description = "Returns the authenticated user's active files with pagination and sorting. Allowed sorting fields: fileName, createdAt and size."
    )
    @GetMapping
    public Page<FileResponse> getUserFiles(
            Authentication authentication,

            @Parameter(description = "Page number, starting from 0", example = "0")
            @RequestParam(defaultValue = "0") int page,

            @Parameter(description = "Number of files per page (maximum 100)", example = "10")
            @RequestParam(defaultValue = "10") int size,

            @Parameter(description = "Sorting field: fileName, createdAt or size", example = "createdAt")
            @RequestParam(defaultValue = "createdAt") String sortBy,

            @Parameter(description = "Sorting direction: asc or desc", example = "desc")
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

    @Operation(
        summary = "Get trash files",
        description = "Returns the authenticated user's deleted files with pagination. These files can be restored or permanently deleted."
    )
    @GetMapping("/trash")
    public Page<FileResponse> getTrashFiles(
            Authentication authentication,

            @Parameter(description = "Page number, starting from 0", example = "0")
            @RequestParam(defaultValue = "0") int page,

            @Parameter(description = "Number of files per page (maximum 100)", example = "10")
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

    @Operation(
        summary = "Get file details",
        description = "Returns the details of a specific file belonging to the authenticated user."
    )
    @GetMapping("/{fileId}")
    public FileResponse getFileDetails(
            @Parameter(description = "Unique ID of the file", required = true)
            @PathVariable UUID fileId,
            Authentication authentication) {

        User user = getAuthenticatedUser(authentication);

        return fileService.getFileDetails(fileId, user.getId());
    }

    @Operation(
        summary = "Download a file",
        description = "Downloads a file owned by the authenticated user. The response contains the file content with its appropriate content type."
    )
    @GetMapping("/{fileId}/download")
    public ResponseEntity<InputStreamResource> downloadFile(
            @Parameter(description = "Unique ID of the file", required = true)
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

    @Operation(
        summary = "Move file to trash",
        description = "Soft-deletes a file. The file is moved to the trash and can be restored later."
    )
    @DeleteMapping("/{fileId}")
    public ResponseEntity<Void> deleteFile(
            @Parameter(description = "Unique ID of the file", required = true)
            @PathVariable UUID fileId,
            Authentication authentication) {

        User user = getAuthenticatedUser(authentication);

        fileService.deleteFile(fileId, user.getId());

        return ResponseEntity.noContent().build();
    }

    @Operation(
        summary = "Rename a file",
        description = "Changes the name of an existing file belonging to the authenticated user."
    )
    @PutMapping("/{fileId}/rename")
    public ResponseEntity<String> renameFile(
            @Parameter(description = "Unique ID of the file", required = true)
            @PathVariable UUID fileId,

            @Parameter(description = "New file name", example = "profile-photo.jpg", required = true)
            @RequestParam String newFileName,

            Authentication authentication) {

        User user = getAuthenticatedUser(authentication);

        fileService.renameFile(
                fileId,
                user.getId(),
                newFileName);

        return ResponseEntity.ok("File renamed successfully");
    }

    @Operation(
        summary = "Search files by name",
        description = "Searches the authenticated user's active files using a filename and returns paginated results."
    )
    @GetMapping("/search")
    public ResponseEntity<Page<FileResponse>> searchFiles(
            @Parameter(description = "Filename or part of a filename to search for", example = "report")
            @RequestParam String fileName,

            @Parameter(description = "Page number, starting from 0", example = "0")
            @RequestParam(defaultValue = "0") int page,

            @Parameter(description = "Number of files per page (maximum 100)", example = "10")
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

    @Operation(
        summary = "Get storage usage",
        description = "Returns the authenticated user's storage usage, storage limit, remaining storage and usage percentage."
    )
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

    @Operation(
        summary = "Restore a file",
        description = "Restores a deleted file from the trash to the active files list."
    )
    @PutMapping("/{fileId}/restore")
    public ResponseEntity<String> restoreFile(
            @Parameter(description = "Unique ID of the file to restore", required = true)
            @PathVariable UUID fileId,
            Authentication authentication) {

        User user = getAuthenticatedUser(authentication);

        fileService.restoreFile(fileId, user.getId());

        return ResponseEntity.ok("File restored successfully");
    }

    @Operation(
        summary = "Permanently delete a file",
        description = "Permanently deletes a file from the trash. This operation cannot be undone."
    )
    @DeleteMapping("/{fileId}/permanent")
    public ResponseEntity<String> permanentlyDeleteFile(
            @Parameter(description = "Unique ID of the file to permanently delete", required = true)
            @PathVariable UUID fileId,
            Authentication authentication) {

        User user = getAuthenticatedUser(authentication);

        fileService.permanentlyDeleteFile(fileId, user.getId());

        return ResponseEntity.ok("File permanently deleted successfully");
    }

    @Operation(
        summary = "Move file into a folder",
        description = "Moves a file into the specified folder or back to the root directory if folderId is null."
    )
    @PutMapping("/{fileId}/move")
    public ResponseEntity<String> moveFile(
            @Parameter(description = "Unique ID of the file to move", required = true)
            @PathVariable UUID fileId,

            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                description = "Destination folder information. Use a null folderId to move the file to the root directory.",
                required = true
            )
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
