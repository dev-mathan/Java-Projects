
package com.mathan.nimbusvault.controller;

import java.net.URI;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mathan.nimbusvault.service.PublicFileShareService;

@RestController
@RequestMapping("/api/v1/public/shares")
public class PublicFileAccessController {

    private final PublicFileShareService publicFileShareService;

    public PublicFileAccessController(
            PublicFileShareService publicFileShareService) {
        this.publicFileShareService = publicFileShareService;
    }

    @GetMapping("/{token}")
    public ResponseEntity<Void> accessPublicFile(
            @PathVariable String token) {

        String presignedUrl =
                publicFileShareService.accessPublicLink(token);

        return ResponseEntity
                .status(HttpStatus.FOUND)
                .location(URI.create(presignedUrl))
                .build();
    }
}
