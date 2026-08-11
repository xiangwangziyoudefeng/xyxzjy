package com.campus.market.vo;

import java.time.LocalDateTime;

/**
 * Message delivered over REST history and the STOMP user queue.
 */
public record ChatMessageVO(
        String id,
        String senderId,
        String receiverId,
        String content,
        LocalDateTime createTime
) {
}

