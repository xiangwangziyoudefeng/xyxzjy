package com.campus.market.vo;

import java.time.LocalDateTime;

public record ReportSubmissionVO(
        String id,
        String goodsId,
        String reason,
        String description,
        String status,
        LocalDateTime createTime
) {
}
