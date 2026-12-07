
package com.mathan.nimbusvault.controller;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mathan.nimbusvault.dto.request.PublicShareRequest;
import com.mathan.nimbusvault.dto.response.PublicShareResponse;
import com.mathan.nimbusvault.entity.User;
import com.mathan.nimbusvault.exception.ResourceNotFoundException;
import com.mathan.nimbusvault.repository.UserRepository;
import com.mathan.nimbusvault.service.PublicFileShareService;

import jakarta.validation.Valid;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/v1/shares")
@Tag(
    name = "Public File Sharing",
    description = "APIs for creating and revoking public file-sharing links"
)
public class PublicFileShareController {

    private final PublicFileShareService publicFileShareService;
    private final UserRepository userRepository;

    public PublicFileShareController(
            PublicFileShareService publicFileShareService,
            UserRepository userRepository) {
        this.publicFileShareService = publicFileShareService;
        this.userRepository = userRepository;
    }

    // Create public sharing link
    @Operation(
        summary = "Create a public sharing link",
        description = "Generates a public link for a file owned by the authenticated user. The request specifies the link expiry duration."
    )
    @PostMapping("/files/{fileId}/public-link")
    public ResponseEntity<PublicShareResponse> createPublicLink(

            @Parameter(description = "UUID of the file to share publicly", required = true)
            @PathVariable UUID fileId,

            @Valid @RequestBody PublicShareRequest request,

            Authentication authentication) {

        String email = authentication.getName();

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        PublicShareResponse response =
                publicFileShareService.createPublicLink(
                        fileId, user.getId(), request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // Revoke public sharing link
    @Operation(
        summary = "Revoke a public sharing link",
        description = "Revokes an existing public sharing link owned by the authenticated user. The link will no longer provide access to the file."
    )
    @DeleteMapping("/public-link/{shareId}")
    public ResponseEntity<Void> revokePublicLink(

            @Parameter(description = "UUID of the public share to revoke", required = true)
            @PathVariable UUID shareId,

            Authentication authentication) {

        String email = authentication.getName();

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "User not found"));

        publicFileShareService.revokePublicLink(
                shareId, user.getId());

        return ResponseEntity.noContent().build();
    }
}
