package com.mathan.nimbusvault.dto.response;

import java.math.BigDecimal;

public record StorageUsageResponse(
        Long storageUsed,
        Long storageLimit,
        Long remainingStorage,
        BigDecimal usagePercentage
) {
}