package com.campus.market.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Editable profile fields. Username, role and account state are immutable here.
 */
public record UserUpdateRequest(
        @NotBlank(message = "昵称不能为空")
        @Size(max = 50, message = "昵称不能超过50个字符")
        String nickname,

        @NotBlank(message = "学校不能为空")
        @Size(max = 100, message = "学校名称不能超过100个字符")
        String school,

        @NotBlank(message = "邮箱不能为空")
        @Email(message = "邮箱格式不正确")
        @Size(max = 100, message = "邮箱不能超过100个字符")
        String email,

        @Size(max = 500, message = "头像地址不能超过500个字符")
        @Pattern(regexp = "^$|^https?://.+", message = "头像地址仅支持HTTP或HTTPS")
        String avatarUrl,

        @Size(max = 255, message = "个人简介不能超过255个字符")
        String bio
) {
}
