package com.campus.market.vo;

import java.util.List;

public record AdminSystemSettingsVO(
        String platformName,
        boolean registrationEnabled,
        boolean goodsAuditRequired,
        int maxUploadSizeMb,
        List<String> allowedOrigins,
        boolean redisRateLimitEnabled
) {
}
