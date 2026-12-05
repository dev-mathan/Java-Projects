
package com.mathan.nimbusvault.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public class PublicShareRequest {

    @NotNull(message = "Expiry minutes are required")
    @Min(value = 1, message = "Expiry must be at least 1 minute")
    @Max(value = 10080, message = "Expiry cannot exceed 7 days")
    private Integer expiryMinutes;

    public Integer getExpiryMinutes() {
        return expiryMinutes;
    }

    public void setExpiryMinutes(Integer expiryMinutes) {
        this.expiryMinutes = expiryMinutes;
    }
}
