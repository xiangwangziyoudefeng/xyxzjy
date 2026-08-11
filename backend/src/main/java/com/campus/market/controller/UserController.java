package com.campus.market.controller;

import com.campus.market.common.ApiResponse;
import com.campus.market.dto.UserLoginRequest;
import com.campus.market.dto.UserRegisterRequest;
import com.campus.market.dto.UserUpdateRequest;
import com.campus.market.security.SecurityUtils;
import com.campus.market.service.UserService;
import com.campus.market.vo.LoginVO;
import com.campus.market.vo.UserVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.MediaType;
import org.springframework.web.multipart.MultipartFile;

/**
 * REST API for user registration, login and the current profile.
 */
@RestController
@RequestMapping("/user")
@RequiredArgsConstructor
public class UserController {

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

    @GetMapping("/info")
    public ApiResponse<UserVO> info() {
        return ApiResponse.success(userService.getCurrentUser(SecurityUtils.currentUserId()));
    }

    @PutMapping("/info")
    public ApiResponse<UserVO> updateInfo(@Valid @RequestBody UserUpdateRequest request) {
        return ApiResponse.success("资料修改成功",
                userService.updateCurrentUser(SecurityUtils.currentUserId(), request));
    }

    @PostMapping(value = "/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<UserVO> updateAvatar(@RequestPart("file") MultipartFile file) {
        return ApiResponse.success("头像修改成功",
                userService.updateCurrentUserAvatar(SecurityUtils.currentUserId(), file));
    }
}
