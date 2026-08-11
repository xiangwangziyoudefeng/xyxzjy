package com.campus.market.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record AdminNoticeRequest(
        @NotBlank(message = "公告标题不能为空")
        @Size(max = 120, message = "公告标题不能超过120个字符") String title,
        @NotBlank(message = "公告内容不能为空")
        @Size(max = 10000, message = "公告内容不能超过10000个字符") String content,
        @Pattern(regexp = "DRAFT|PUBLISHED|OFFLINE", message = "公告状态不正确") String status
) {
}
