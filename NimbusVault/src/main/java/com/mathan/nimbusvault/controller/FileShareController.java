
package com.mathan.nimbusvault.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.core.io.InputStreamResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mathan.nimbusvault.dto.request.ShareFileRequest;
import com.mathan.nimbusvault.dto.response.FileShareResponse;
import com.mathan.nimbusvault.dto.response.SharedFileDownload;
import com.mathan.nimbusvault.entity.User;
import com.mathan.nimbusvault.repository.UserRepository;
import com.mathan.nimbusvault.service.FileShareService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/v1/shares")
@RequiredArgsConstructor
@Tag(
    name = "File Sharing",
    description = "APIs for sharing files with other users, managing permissions and downloading shared files"
)
public class FileShareController {

    private final FileShareService fileShareService;
    private final UserRepository userRepository;

    // Get authenticated user
    private User getAuthenticatedUser(Authentication authentication) {

        String email = authentication.getName();

        return userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Authenticated user not found"));
    }

    // Share a file with another user
    @Operation(
        summary = "Share a file with another user",
        description = "Shares a file with another registered NimbusVault user. The request specifies the recipient and permission (VIEW or DOWNLOAD)."
    )
    @PostMapping("/files/{fileId}")
    public ResponseEntity<FileShareResponse> shareFile(

            @Parameter(description = "UUID of the file to share", required = true)
            @PathVariable UUID fileId,

            @Valid @RequestBody ShareFileRequest request,

            Authentication authentication) {

        User user = getAuthenticatedUser(authentication);

        FileShareResponse response = fileShareService.shareFile(
                fileId,
                user.getId(),
                request);

        return ResponseEntity.status(201).body(response);
    }

    // Get files shared with me
    @Operation(
        summary = "Get files shared with me",
        description = "Retrieves all files that other users have shared with the authenticated user."
    )
    @GetMapping("/with-me")
    public ResponseEntity<List<FileShareResponse>> getSharedWithMe(
            Authentication authentication) {

        User user = getAuthenticatedUser(authentication);

        return ResponseEntity.ok(
                fileShareService.getSharedWithMe(user.getId()));
    }

    // Get files shared by me
    @Operation(
        summary = "Get files shared by me",
        description = "Retrieves all files that the authenticated user has shared with other users."
    )
    @GetMapping("/by-me")
    public ResponseEntity<List<FileShareResponse>> getSharedByMe(
            Authentication authentication) {

        User user = getAuthenticatedUser(authentication);

        return ResponseEntity.ok(
                fileShareService.getSharedByMe(user.getId()));
    }

    // Revoke a file share
    @Operation(
        summary = "Revoke file sharing",
        description = "Revokes an existing file share created by the authenticated user. The recipient will no longer have access through this share."
    )
    @DeleteMapping("/{shareId}")
    public ResponseEntity<Void> revokeShare(

            @Parameter(description = "UUID of the file share to revoke", required = true)
            @PathVariable UUID shareId,

            Authentication authentication) {

        User user = getAuthenticatedUser(authentication);

        fileShareService.revokeShare(shareId, user.getId());

        return ResponseEntity.noContent().build();
    }

    // Download a shared file
    @Operation(
        summary = "Download a shared file",
        description = "Downloads a file shared with the authenticated user. The user must have DOWNLOAD permission."
    )
    @GetMapping("/{shareId}/download")
    public ResponseEntity<InputStreamResource> downloadSharedFile(

            @Parameter(description = "UUID of the file share", required = true)
            @PathVariable UUID shareId,

            Authentication authentication) {

        User user = getAuthenticatedUser(authentication);

        SharedFileDownload download =
                fileShareService.downloadSharedFile(
                        shareId,
                        user.getId());

        MediaType mediaType;

        try {
            mediaType = MediaType.parseMediaType(
                    download.contentType());
        } catch (Exception e) {
            mediaType = MediaType.APPLICATION_OCTET_STREAM;
        }

        return ResponseEntity.ok()
                .contentType(mediaType)
                .contentLength(download.size())
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment()
                                .filename(download.fileName())
                                .build()
                                .toString())
                .body(new InputStreamResource(download.inputStream()));
    }
    // View a shared file
    @Operation(
        summary = "View a shared file",
        description = "Views a file shared with the authenticated user. The user must have VIEW permission."
    )
    @GetMapping("/{shareId}/view")
    public ResponseEntity<InputStreamResource> viewSharedFile(

            @Parameter(description = "UUID of the file share", required = true)
            @PathVariable UUID shareId,

            Authentication authentication) {

        User user = getAuthenticatedUser(authentication);

        SharedFileDownload view =
                fileShareService.viewSharedFile(
                        shareId,
                        user.getId());

        MediaType mediaType;

        try {
            mediaType = MediaType.parseMediaType(
                    view.contentType());
        } catch (Exception e) {
            mediaType = MediaType.APPLICATION_OCTET_STREAM;
        }

        return ResponseEntity.ok()
                .contentType(mediaType)
                .contentLength(view.size())
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.inline()
                                .filename(view.fileName())
                                .build()
                                .toString())
                .body(new InputStreamResource(view.inputStream()));
    }
}
