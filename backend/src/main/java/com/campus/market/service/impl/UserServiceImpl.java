package com.campus.market.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campus.market.dto.UserLoginRequest;
import com.campus.market.dto.UserRegisterRequest;
import com.campus.market.dto.UserUpdateRequest;
import com.campus.market.entity.User;
import com.campus.market.exception.BusinessException;
import com.campus.market.mapper.UserMapper;
import com.campus.market.mapper.RbacMapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.campus.market.security.JwtTokenProvider;
import com.campus.market.security.UserPrincipal;
import com.campus.market.security.RefreshTokenService;
import com.campus.market.security.DatabaseUserDetailsService;
import com.campus.market.service.UserService;
import com.campus.market.service.ImageStorageService;
import com.campus.market.service.StoredImage;
import com.campus.market.service.AdminOperationLogService;
import com.campus.market.utils.UserConverter;
import com.campus.market.vo.LoginVO;
import com.campus.market.vo.UserVO;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.Locale;

/**
 * Implements user registration, authentication and profile management.
 */
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private static final String DEFAULT_ROLE = "USER";
    private static final int STATUS_ENABLED = 1;

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider jwtTokenProvider;
    private final RbacMapper rbacMapper;
    private final RefreshTokenService refreshTokenService;
    private final DatabaseUserDetailsService userDetailsService;
    private final AdminOperationLogService adminOperationLogService;
    private final ImageStorageService imageStorageService;

    @Override
    @Transactional
    public UserVO register(UserRegisterRequest request) {
        String username = request.username().trim();
        String email = normalizeEmail(request.email());
        ensureUsernameAvailable(username);
        ensureEmailAvailable(email, null);

        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setNickname(request.nickname().trim());
        user.setSchool(request.school().trim());
        user.setEmail(email);
        user.setRole(DEFAULT_ROLE);
        user.setStatus(STATUS_ENABLED);
        user.setDeleted(0);
        userMapper.insert(user);
        rbacMapper.assignRole(IdWorker.getId(), user.getId(), DEFAULT_ROLE);
        return UserConverter.toVO(user);
    }

    @Override
    @Transactional
    public LoginVO login(UserLoginRequest request) {
        try {
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.username().trim(), request.password()));
            UserPrincipal principal = (UserPrincipal) authentication.getPrincipal();
            LocalDateTime loginTime = LocalDateTime.now();
            userMapper.update(null, Wrappers.<User>lambdaUpdate()
                    .eq(User::getId, principal.getId())
                    .set(User::getLastLoginTime, loginTime)
                    .set(User::getUpdateTime, loginTime));

            User user = requireUser(principal.getId());
            if ("ADMIN".equals(user.getRole())) {
                adminOperationLogService.record(user.getId(), "AUTH", "LOGIN", "USER",
                        String.valueOf(user.getId()), "管理员登录成功");
            }
            return issueTokens(principal, user);
        } catch (AuthenticationException exception) {
            throw new BusinessException(HttpStatus.UNAUTHORIZED, "用户名或密码错误");
        }
    }

    @Override
    public LoginVO refresh(String refreshToken) {
        if (!jwtTokenProvider.isRefreshToken(refreshToken)) throw new BusinessException(HttpStatus.UNAUTHORIZED,"刷新令牌无效或已过期");
        String username=jwtTokenProvider.getUsername(refreshToken);String id=jwtTokenProvider.getTokenId(refreshToken);
        if (id==null||!refreshTokenService.consume(id,username)) throw new BusinessException(HttpStatus.UNAUTHORIZED,"刷新令牌已失效");
        UserPrincipal principal=(UserPrincipal)userDetailsService.loadUserByUsername(username);
        return issueTokens(principal,requireUser(principal.getId()));
    }

    private LoginVO issueTokens(UserPrincipal principal,User user){
        String access=jwtTokenProvider.createToken(principal);String refresh=jwtTokenProvider.createRefreshToken(principal);
        refreshTokenService.store(jwtTokenProvider.getTokenId(refresh),principal.getUsername(),jwtTokenProvider.getRefreshExpirationSeconds());
        return new LoginVO(access,refresh,"Bearer",jwtTokenProvider.getExpirationSeconds(),jwtTokenProvider.getRefreshExpirationSeconds(),UserConverter.toVO(user));
    }

    @Override
    public UserVO getCurrentUser(Long userId) {
        return UserConverter.toVO(requireUser(userId));
    }

    @Override
    @Transactional
    public UserVO updateCurrentUser(Long userId, UserUpdateRequest request) {
        requireUser(userId);
        String email = normalizeEmail(request.email());
        ensureEmailAvailable(email, userId);

        userMapper.update(null, Wrappers.<User>lambdaUpdate()
                .eq(User::getId, userId)
                .set(User::getNickname, request.nickname().trim())
                .set(User::getSchool, request.school().trim())
                .set(User::getEmail, email)
                .set(request.avatarUrl() != null, User::getAvatarUrl, normalizeOptional(request.avatarUrl()))
                .set(User::getBio, normalizeOptional(request.bio()))
                .set(User::getUpdateTime, LocalDateTime.now()));
        return UserConverter.toVO(requireUser(userId));
    }

    @Override
    @Transactional
    public UserVO updateCurrentUserAvatar(Long userId, MultipartFile file) {
        User user = requireUser(userId);
        String previousAvatar = user.getAvatarUrl();
        StoredImage stored = imageStorageService.storeAvatar(file, userId);
        try {
            userMapper.update(null, Wrappers.<User>lambdaUpdate()
                    .eq(User::getId, userId)
                    .set(User::getAvatarUrl, stored.objectName())
                    .set(User::getUpdateTime, LocalDateTime.now()));
        } catch (RuntimeException exception) {
            imageStorageService.deleteManagedObjects(java.util.List.of(stored.objectName()));
            throw exception;
        }
        if (previousAvatar != null && !previousAvatar.isBlank()) {
            imageStorageService.deleteManagedObjects(java.util.List.of(previousAvatar));
        }
        return UserConverter.toVO(requireUser(userId));
    }

    private void ensureUsernameAvailable(String username) {
        Long count = userMapper.selectCount(Wrappers.<User>lambdaQuery()
                .eq(User::getUsername, username));
        if (count > 0) {
            throw new BusinessException(HttpStatus.CONFLICT, "用户名已存在");
        }
    }

    private void ensureEmailAvailable(String email, Long excludedUserId) {
        var query = Wrappers.<User>lambdaQuery().eq(User::getEmail, email);
        if (excludedUserId != null) {
            query.ne(User::getId, excludedUserId);
        }
        if (userMapper.selectCount(query) > 0) {
            throw new BusinessException(HttpStatus.CONFLICT, "邮箱已被使用");
        }
    }

    private User requireUser(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "用户不存在");
        }
        return user;
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private String normalizeOptional(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
