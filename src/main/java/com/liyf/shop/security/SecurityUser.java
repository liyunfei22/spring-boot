package com.liyf.shop.security;

import com.liyf.shop.user.entity.User;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 认证主体：把数据库里的 User 包装成 Spring Security 认识的 UserDetails。
 * 额外的 user id / role 供 token 生成和业务层使用。
 */
public class SecurityUser implements UserDetails {

    private final Long userId;
    private final String username;
    private final String password;
    private final String role;
    private final int status;
    private final Set<String> authorities;

    public SecurityUser(User user) {
        this.userId = user.getId();
        this.username = user.getUsername();
        this.password = user.getPassword();
        this.role = user.getRole();
        this.status = user.getStatus() == null ? 1 : user.getStatus();
        this.authorities = RoleType.from(user.getRole()).toAuthorities();
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities.stream()
                .map(SimpleGrantedAuthority::new)
                .collect(Collectors.toUnmodifiableSet());
    }

    @Override
    public String getPassword() {
        return password;
    }

    @Override
    public String getUsername() {
        return username;
    }

    /** 状态列直接决定账号是否可用：status=0 时登录/请求都会被拒。 */
    @Override
    public boolean isEnabled() {
        return status == 1;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    public Long getUserId() {
        return userId;
    }

    public String getRole() {
        return role;
    }
}