package com.mathan.nimbusvault.controller;

import java.util.List;
import com.mathan.nimbusvault.dto.response.FileResponse;
import org.springframework.data.domain.Page;
import java.util.UUID;

import org.springframework.http.HttpStatus;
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
import org.springframework.web.bind.annotation.RestController;

import com.mathan.nimbusvault.dto.request.FolderRequest;
import com.mathan.nimbusvault.dto.response.FolderResponse;
import com.mathan.nimbusvault.entity.User;
import com.mathan.nimbusvault.repository.UserRepository;
import com.mathan.nimbusvault.service.FolderService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/folders")
@RequiredArgsConstructor
public class FolderController {

    private final FolderService folderService;
    private final UserRepository userRepository;

    // Get authenticated user
    private User getAuthenticatedUser(Authentication authentication) {

        if (authentication == null || !authentication.isAuthenticated()) {
            throw new org.springframework.security.authentication
                    .AuthenticationCredentialsNotFoundException(
                            "Authentication required");
        }

        String email = authentication.getName();

        return userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new IllegalArgumentException("User not found"));
    }

    // Create folder
    @PostMapping
    public ResponseEntity<FolderResponse> createFolder(
            @Valid @RequestBody FolderRequest request,
            Authentication authentication) {

        User user = getAuthenticatedUser(authentication);

        FolderResponse response =
                folderService.createFolder(request, user.getId());

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // Get root folders
    @GetMapping
    public ResponseEntity<List<FolderResponse>> getRootFolders(
            Authentication authentication) {

        User user = getAuthenticatedUser(authentication);

        return ResponseEntity.ok(
                folderService.getRootFolders(user.getId()));
    }

    // Get subfolders
    @GetMapping("/{folderId}/subfolders")
    public ResponseEntity<List<FolderResponse>> getSubFolders(
            @PathVariable UUID folderId,
            Authentication authentication) {

        User user = getAuthenticatedUser(authentication);

        return ResponseEntity.ok(
                folderService.getSubFolders(folderId, user.getId()));
    }

    // Rename folder
    @PutMapping("/{folderId}/rename")
    public ResponseEntity<FolderResponse> renameFolder(
            @PathVariable UUID folderId,
            @RequestParam String newFolderName,
            Authentication authentication) {

        User user = getAuthenticatedUser(authentication);

        return ResponseEntity.ok(
                folderService.renameFolder(
                        folderId, newFolderName, user.getId()));
    }

    // Delete empty folder
    @DeleteMapping("/{folderId}")
    public ResponseEntity<Void> deleteFolder(
            @PathVariable UUID folderId,
            Authentication authentication) {

        User user = getAuthenticatedUser(authentication);

        folderService.deleteFolder(folderId, user.getId());

        return ResponseEntity.noContent().build();
    }
 // Get files inside a specific folder
    @GetMapping("/{folderId}/files")
    public ResponseEntity<Page<FileResponse>> getFilesInsideFolder(
            @PathVariable UUID folderId,
            Authentication authentication,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        User user = getAuthenticatedUser(authentication);

        return ResponseEntity.ok(
                folderService.getFilesInsideFolder(
                        folderId,
                        user.getId(),
                        page,
                        size));
    }
}