package com.campus.market.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Username/password login payload.
 */
public record UserLoginRequest(
        @NotBlank(message = "用户名不能为空")
        @Pattern(regexp = "^[A-Za-z0-9_]{4,32}$", message = "用户名格式不正确") String username,
        @NotBlank(message = "密码不能为空")
        @Size(max = 64, message = "密码长度不能超过64位") String password
) {
}
