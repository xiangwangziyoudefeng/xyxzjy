package com.campus.market.vo;

import java.time.LocalDateTime;

/**
 * Account information exposed to administrators without password data.
 */
public record AdminUserVO(
        String id,
        String username,
        String nickname,
        String school,
        String email,
        String avatarUrl,
        String role,
        boolean enabled,
        LocalDateTime lastLoginTime,
        LocalDateTime createTime
) {
}
