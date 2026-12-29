
package com.mathan.nimbusvault.controller;

import java.nio.charset.StandardCharsets;

import org.springframework.core.io.InputStreamResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mathan.nimbusvault.dto.response.SharedFileDownload;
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
        description = "Validates the public sharing token and returns the file. Expired or revoked links cannot be accessed."
    )
    @GetMapping("/{token}")
    public ResponseEntity<InputStreamResource> accessPublicFile(

            @Parameter(
                description = "Unique token from the public sharing URL",
                required = true,
                example = "your-public-share-token"
            )
            @PathVariable String token) {

        SharedFileDownload file =
                publicFileShareService.accessPublicLink(token);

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
                                .filename(file.fileName(), StandardCharsets.UTF_8)
                                .build()
                                .toString())
                .body(new InputStreamResource(file.inputStream()));
    }
}
