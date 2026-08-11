package com.campus.market.vo;

import java.time.LocalDateTime;

public record AdminOperationLogVO(
        String id,
        String adminId,
        String adminName,
        String module,
        String action,
        String targetType,
        String targetId,
        String detail,
        String ipAddress,
        String result,
        LocalDateTime createTime
) {
}
