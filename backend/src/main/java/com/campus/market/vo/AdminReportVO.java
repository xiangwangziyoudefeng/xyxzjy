package com.campus.market.vo;

import java.time.LocalDateTime;

/**
 * Report details shown in the administration console.
 */
public record AdminReportVO(
        String id,
        String reporterId,
        String reporterName,
        String reportedUserId,
        String reportedUserName,
        String goodsId,
        String goodsTitle,
        String reason,
        String description,
        String status,
        String handlerId,
        String handlerName,
        String handleResult,
        LocalDateTime handleTime,
        LocalDateTime createTime
) {
}
