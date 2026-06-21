package org.university.library.security;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;

@Getter
@AllArgsConstructor
public class LoginUser implements UserDetails {
    private Long userId;
    private String username;
    private String password;
    private String roleName;
    private String linkedReaderCardNo;
    private String accountStatus;
    private Boolean mustChangePassword;
    private Collection<? extends GrantedAuthority> authorities;

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return !"锁定".equals(accountStatus);
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return "正常".equals(accountStatus);
    }
}
