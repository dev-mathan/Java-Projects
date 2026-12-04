
package com.mathan.nimbusvault.dto.request;

import java.util.UUID;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ShareFileRequest {

    @NotNull(message = "User ID is required")
    private UUID sharedWithUserId;

    @NotNull(message = "Permission is required")
    @Pattern(
        regexp = "VIEW|DOWNLOAD",
        message = "Permission must be VIEW or DOWNLOAD"
    )
    private String permission;
}
