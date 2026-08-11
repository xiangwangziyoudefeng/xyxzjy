package com.campus.market.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * STOMP payload. Sender identity always comes from the authenticated connection.
 */
public record ChatMessageRequest(
        @NotNull(message = "接收者ID不能为空")
        @Positive(message = "接收者ID无效")
        Long receiverId,
        @NotBlank(message = "消息内容不能为空")
        @Size(max = 1000, message = "消息内容不能超过1000个字符")
        String content
) {
}

