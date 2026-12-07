
package com.mathan.nimbusvault.controller;

import java.net.URI;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mathan.nimbusvault.service.PublicFileShareService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/v1/public/shares")
@Tag(
    name = "Public File Access",
    description = "APIs for accessing files through public sharing links"
)
public class PublicFileAccessController {

    private final PublicFileShareService publicFileShareService;

    public PublicFileAccessController(
            PublicFileShareService publicFileShareService) {
        this.publicFileShareService = publicFileShareService;
    }

    @Operation(
        summary = "Access a publicly shared file",
        description = "Validates the public sharing token and redirects to the file's presigned download URL. Expired or revoked links cannot be accessed."
    )
    @GetMapping("/{token}")
    public ResponseEntity<Void> accessPublicFile(

            @Parameter(
                description = "Unique token from the public sharing URL",
                required = true,
                example = "your-public-share-token"
            )
            @PathVariable String token) {

        String presignedUrl =
                publicFileShareService.accessPublicLink(token);

        return ResponseEntity
                .status(HttpStatus.FOUND)
                .location(URI.create(presignedUrl))
                .build();
    }
}
