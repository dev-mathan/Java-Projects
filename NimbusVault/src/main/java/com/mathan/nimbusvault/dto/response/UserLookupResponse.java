package com.mathan.nimbusvault.dto.response;

import java.util.UUID;

public record UserLookupResponse(
        UUID id,
        String name,
        String email
) {
}