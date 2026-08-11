package com.campus.market.vo;

import java.time.LocalDateTime;

public record AdminNoticeVO(
        String id,
        String title,
        String content,
        String status,
        String publisherId,
        String publisherName,
        LocalDateTime publishTime,
        LocalDateTime createTime,
        LocalDateTime updateTime
) {
}
