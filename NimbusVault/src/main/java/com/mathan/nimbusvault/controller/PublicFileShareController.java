
package com.mathan.nimbusvault.controller;

import java.util.UUID;
import com.mathan.nimbusvault.exception.ResourceNotFoundException;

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
import com.mathan.nimbusvault.repository.UserRepository;
import com.mathan.nimbusvault.service.PublicFileShareService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/shares")
public class PublicFileShareController {

    private final PublicFileShareService publicFileShareService;
    private final UserRepository userRepository;

    public PublicFileShareController(
            PublicFileShareService publicFileShareService,
            UserRepository userRepository) {
        this.publicFileShareService = publicFileShareService;
        this.userRepository = userRepository;
    }

    @PostMapping("/files/{fileId}/public-link")
    public ResponseEntity<PublicShareResponse> createPublicLink(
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

@DeleteMapping("/public-link/{shareId}")
public ResponseEntity<Void> revokePublicLink(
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
