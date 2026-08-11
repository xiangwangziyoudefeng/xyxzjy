package com.campus.market.utils;

import com.campus.market.entity.User;
import com.campus.market.vo.UserVO;

/**
 * Converts persistence entities into API-safe view objects.
 */
public final class UserConverter {

    private UserConverter() {
    }

    public static UserVO toVO(User user) {
        return new UserVO(
                String.valueOf(user.getId()),
                user.getUsername(),
                user.getNickname(),
                user.getSchool(),
                user.getEmail(),
                user.getAvatarUrl(),
                user.getBio(),
                user.getRole(),
                user.getCreateTime(),
                user.getUpdateTime()
        );
    }
}
