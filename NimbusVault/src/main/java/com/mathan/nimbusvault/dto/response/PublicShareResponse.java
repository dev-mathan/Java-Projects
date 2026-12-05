
package com.mathan.nimbusvault.dto.response;

import java.time.LocalDateTime;
import java.util.UUID;

public record PublicShareResponse(UUID id,UUID fileId,String fileName,
		String publicUrl,LocalDateTime expiresAt,LocalDateTime createdAt) {
}
