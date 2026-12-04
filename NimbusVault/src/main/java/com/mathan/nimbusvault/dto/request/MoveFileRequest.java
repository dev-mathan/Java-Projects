
package com.mathan.nimbusvault.dto.request;

import java.util.UUID;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class MoveFileRequest {

    // Null means move the file to the root directory
    private UUID folderId;
}
