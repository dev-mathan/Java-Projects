
package com.mathan.nimbusvault.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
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
import com.mathan.nimbusvault.dto.response.FileResponse;
import com.mathan.nimbusvault.dto.response.FolderResponse;
import com.mathan.nimbusvault.entity.User;
import com.mathan.nimbusvault.repository.UserRepository;
import com.mathan.nimbusvault.service.FolderService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/v1/folders")
@RequiredArgsConstructor
@Tag(
    name = "Folder Management",
    description = "APIs for creating, organizing, renaming, deleting and viewing folders"
)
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
    @Operation(
        summary = "Create a new folder",
        description = "Creates a folder for the authenticated user. A parent folder can be specified to create a subfolder."
    )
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
    @Operation(
        summary = "Get root folders",
        description = "Retrieves all root-level folders belonging to the authenticated user."
    )
    @GetMapping
    public ResponseEntity<List<FolderResponse>> getRootFolders(
            Authentication authentication) {

        User user = getAuthenticatedUser(authentication);

        return ResponseEntity.ok(
                folderService.getRootFolders(user.getId()));
    }

    // Get subfolders
    @Operation(
        summary = "Get subfolders",
        description = "Retrieves the direct child folders inside the specified parent folder."
    )
    @GetMapping("/{folderId}/subfolders")
    public ResponseEntity<List<FolderResponse>> getSubFolders(
            @Parameter(description = "ID of the parent folder", required = true)
            @PathVariable UUID folderId,
            Authentication authentication) {

        User user = getAuthenticatedUser(authentication);

        return ResponseEntity.ok(
                folderService.getSubFolders(folderId, user.getId()));
    }

    // Rename folder
    @Operation(
        summary = "Rename a folder",
        description = "Updates the name of a folder owned by the authenticated user."
    )
    @PutMapping("/{folderId}/rename")
    public ResponseEntity<FolderResponse> renameFolder(
            @Parameter(description = "ID of the folder to rename", required = true)
            @PathVariable UUID folderId,

            @Parameter(description = "New name for the folder", example = "Documents", required = true)
            @RequestParam String newFolderName,

            Authentication authentication) {

        User user = getAuthenticatedUser(authentication);

        return ResponseEntity.ok(
                folderService.renameFolder(
                        folderId, newFolderName, user.getId()));
    }

    // Delete empty folder
    @Operation(
        summary = "Delete an empty folder",
        description = "Deletes a folder owned by the authenticated user. The folder must not contain files or subfolders."
    )
    @DeleteMapping("/{folderId}")
    public ResponseEntity<Void> deleteFolder(
            @Parameter(description = "ID of the folder to delete", required = true)
            @PathVariable UUID folderId,
            Authentication authentication) {

        User user = getAuthenticatedUser(authentication);

        folderService.deleteFolder(folderId, user.getId());

        return ResponseEntity.noContent().build();
    }

    // Get files inside a specific folder
    @Operation(
        summary = "Get files inside a folder",
        description = "Retrieves a paginated list of files stored inside the specified folder."
    )
    @GetMapping("/{folderId}/files")
    public ResponseEntity<Page<FileResponse>> getFilesInsideFolder(
            @Parameter(description = "ID of the folder", required = true)
            @PathVariable UUID folderId,

            Authentication authentication,

            @Parameter(description = "Page number (starts from 0)", example = "0")
            @RequestParam(defaultValue = "0") int page,

            @Parameter(description = "Number of files per page", example = "10")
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
