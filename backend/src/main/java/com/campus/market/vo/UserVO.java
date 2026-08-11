package com.campus.market.vo;

import java.time.LocalDateTime;

/**
 * Safe user representation that never exposes the password hash.
 */
public record UserVO(
        String id,
        String username,
        String nickname,
        String school,
        String email,
        String avatarUrl,
        String bio,
        String role,
        LocalDateTime createTime,
        LocalDateTime updateTime
) {
}
