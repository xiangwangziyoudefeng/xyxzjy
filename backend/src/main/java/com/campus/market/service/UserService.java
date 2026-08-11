package com.campus.market.service;

import com.campus.market.dto.UserLoginRequest;
import com.campus.market.dto.UserRegisterRequest;
import com.campus.market.dto.UserUpdateRequest;
import com.campus.market.vo.LoginVO;
import com.campus.market.vo.UserVO;
import org.springframework.web.multipart.MultipartFile;

/**
 * User account application service.
 */
public interface UserService {

    UserVO register(UserRegisterRequest request);

    LoginVO login(UserLoginRequest request);
    LoginVO refresh(String refreshToken);

    UserVO getCurrentUser(Long userId);

    UserVO updateCurrentUser(Long userId, UserUpdateRequest request);

    UserVO updateCurrentUserAvatar(Long userId, MultipartFile file);
}
