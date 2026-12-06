
package com.mathan.nimbusvault.dto.response;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class DashboardStatsResponse {

    private Long totalFiles;

    private Long storageUsed;

    private Long sharedCount;
}
