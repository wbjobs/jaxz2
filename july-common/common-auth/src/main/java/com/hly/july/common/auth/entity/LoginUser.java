package com.hly.july.common.auth.entity;

import lombok.Data;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * @author Linyuan Hou
 * @date 2021/3/15 12:40
 */
@Data
public class LoginUser implements UserDetails {
    private String userId;
    private String email;
    private String phoneNumber;
    private String password;
    private Integer status;
    private Boolean isAccountNonExpired = true;
    private Boolean isAccountNonLocked = true;
    private Boolean isCredentialsNonExpired = true;
    private Boolean isEnabled = true;
    private List<SimpleGrantedAuthority> authorities = new ArrayList<>();
    /** 角色集合，如 ROLE_USER、ROLE_ADMIN */
    private Set<String> roles = new HashSet<>();
    /** 权限列表，如 RESOURCE_USER.VIEW、RESOURCE_VIDEO.CREATE */
    private Set<String> permissions = new HashSet<>();
    private String jti;

    @Override
    public List<SimpleGrantedAuthority> getAuthorities() {
        return this.authorities;
    }

    @Override
    public String getPassword() {
        return this.password;
    }

    @Override
    public String getUsername() {
        return this.userId.toString();
    }

    public void setUsername(String userName) {
        this.email = userName;
    }

    public String getAccount() {
        return this.email;
    }

    @Override
    public boolean isAccountNonExpired() {
        return this.isAccountNonExpired;
    }

    @Override
    public boolean isAccountNonLocked() {
        return this.isAccountNonLocked;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return this.isCredentialsNonExpired;
    }

    @Override
    public boolean isEnabled() {
        return this.isEnabled;
    }
}
