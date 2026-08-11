package com.campus.market.vo;

import java.time.LocalDateTime;

public record PublicNoticeVO(String id, String title, String content, LocalDateTime publishTime) {
}
