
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

@RestController
@RequestMapping("/api/v1/shares")
@RequiredArgsConstructor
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
    @PostMapping("/files/{fileId}")
    public ResponseEntity<FileShareResponse> shareFile(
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
    @GetMapping("/with-me")
    public ResponseEntity<List<FileShareResponse>> getSharedWithMe(
            Authentication authentication) {

        User user = getAuthenticatedUser(authentication);

        return ResponseEntity.ok(
                fileShareService.getSharedWithMe(user.getId()));
    }

    // Get files shared by me
    @GetMapping("/by-me")
    public ResponseEntity<List<FileShareResponse>> getSharedByMe(
            Authentication authentication) {

        User user = getAuthenticatedUser(authentication);

        return ResponseEntity.ok(
                fileShareService.getSharedByMe(user.getId()));
    }

    // Revoke a file share
    @DeleteMapping("/{shareId}")
    public ResponseEntity<Void> revokeShare(
            @PathVariable UUID shareId,
            Authentication authentication) {

        User user = getAuthenticatedUser(authentication);

        fileShareService.revokeShare(shareId, user.getId());

        return ResponseEntity.noContent().build();
    }


@GetMapping("/{shareId}/download")
public ResponseEntity<InputStreamResource> downloadSharedFile(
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

}
