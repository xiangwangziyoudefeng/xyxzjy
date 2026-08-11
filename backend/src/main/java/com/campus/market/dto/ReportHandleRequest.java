package com.campus.market.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Administrator resolution for a pending report.
 */
public record ReportHandleRequest(
        @NotBlank(message = "处理状态不能为空")
        @Pattern(regexp = "RESOLVED|REJECTED", message = "处理状态仅支持RESOLVED或REJECTED")
        String status,
        @NotBlank(message = "处理说明不能为空")
        @Size(max = 500, message = "处理说明不能超过500个字符")
        String handleResult
) {
}
