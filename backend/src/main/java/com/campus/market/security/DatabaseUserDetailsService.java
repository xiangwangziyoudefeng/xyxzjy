package com.campus.market.security;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campus.market.entity.User;
import com.campus.market.mapper.UserMapper;
import com.campus.market.mapper.RbacMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/**
 * Loads current account state for password and JWT authentication.
 */
@Service
@RequiredArgsConstructor
public class DatabaseUserDetailsService implements UserDetailsService {

    private final UserMapper userMapper;
    private final RbacMapper rbacMapper;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        User user = userMapper.selectOne(Wrappers.<User>lambdaQuery()
                .eq(User::getUsername, username));
        if (user == null) {
            throw new UsernameNotFoundException("用户不存在");
        }
        java.util.Set<String> authorities = new java.util.LinkedHashSet<>();
        authorities.add("ROLE_" + user.getRole());
        rbacMapper.findRoleCodes(user.getId()).forEach(role -> authorities.add("ROLE_" + role));
        authorities.addAll(rbacMapper.findPermissionCodes(user.getId()));
        return UserPrincipal.from(user, authorities);
    }
}
