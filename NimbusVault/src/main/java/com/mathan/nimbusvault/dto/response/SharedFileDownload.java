
package com.mathan.nimbusvault.dto.response;

import java.io.InputStream;

public record SharedFileDownload(
        InputStream inputStream,
        String fileName,
        String contentType,
        Long size) {
}
