package com.campus.market.controller;

import com.campus.market.common.ApiResponse;
import com.campus.market.dto.UserLoginRequest;
import com.campus.market.dto.UserRegisterRequest;
import com.campus.market.dto.RefreshTokenRequest;
import com.campus.market.service.UserService;
import com.campus.market.vo.LoginVO;
import com.campus.market.vo.UserVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Preferred authentication endpoints. The legacy /user endpoints remain
 * available for backward compatibility with existing clients.
 */
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final UserService userService;

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<UserVO>> register(@Valid @RequestBody UserRegisterRequest request) {
        UserVO user = userService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created("注册成功", user));
    }

    @PostMapping("/login")
    public ApiResponse<LoginVO> login(@Valid @RequestBody UserLoginRequest request) {
        return ApiResponse.success("登录成功", userService.login(request));
    }

    @PostMapping("/refresh")
    public ApiResponse<LoginVO> refresh(@Valid @RequestBody RefreshTokenRequest request) {
        return ApiResponse.success("令牌刷新成功",userService.refresh(request.refreshToken()));
    }
}
