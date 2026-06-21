package org.university.library.security;

import org.university.library.entity.Role;
import org.university.library.entity.User;
import org.university.library.mapper.RoleMapper;
import org.university.library.mapper.UserMapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserDetailsServiceImpl implements UserDetailsService {
    private final UserMapper userMapper;
    private final RoleMapper roleMapper;
    private final ObjectMapper objectMapper;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        User user = userMapper.selectByUsername(username);
        if (user == null) {
            throw new UsernameNotFoundException("用户不存在");
        }
        if ("锁定".equals(user.getAccountStatus())
                && user.getLockedUntil() != null
                && user.getLockedUntil().isAfter(LocalDateTime.now())) {
            throw new LockedException("账户已锁定，到期时间：" + user.getLockedUntil());
        }
        if ("锁定".equals(user.getAccountStatus())
                && user.getLockedUntil() != null
                && user.getLockedUntil().isBefore(LocalDateTime.now())) {
            user.setAccountStatus("正常");
            user.setLoginFailedCount(0);
            user.setLockedUntil(null);
            userMapper.updateById(user);
        }
        if ("禁用".equals(user.getAccountStatus())) {
            throw new DisabledException("账户已禁用");
        }
        Role role = roleMapper.selectById(user.getRoleId());
        String roleName = role == null ? "读者" : role.getRoleName();
        List<SimpleGrantedAuthority> authorities = authorities(roleName, role == null ? null : role.getPermissionList());
        return new LoginUser(
                user.getUserId(),
                user.getUsername(),
                user.getPasswordHash(),
                roleName,
                user.getLinkedReaderCardNo(),
                user.getAccountStatus(),
                Boolean.TRUE.equals(user.getMustChangePassword()),
                authorities
        );
    }

    private List<SimpleGrantedAuthority> authorities(String roleName, String permissionList) {
        Set<String> values = new LinkedHashSet<>();
        values.add(roleName);
        if (permissionList != null && !permissionList.isBlank()) {
            try {
                values.addAll(objectMapper.readValue(permissionList, new TypeReference<List<String>>() {
                }));
            } catch (Exception e) {
                log.warn("角色 {} 的权限列表解析失败：{}", roleName, permissionList, e);
            }
        }
        List<SimpleGrantedAuthority> authorities = new ArrayList<>();
        values.stream()
                .filter(item -> item != null && !item.isBlank())
                .map(SimpleGrantedAuthority::new)
                .forEach(authorities::add);
        return authorities;
    }
}
