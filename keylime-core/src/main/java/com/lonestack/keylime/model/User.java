package com.lonestack.keylime.model;

import cn.hutool.crypto.SecureUtil;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.Collections;

/**
 * @author 
 * 用户表
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class User implements UserDetails {
    /**
     * 主键Id
     */
    private Long id;

    /**
     * 用户名
     */
    private String username;

    /**
     * 密码(hash)
     */
    private String password;

    /**
     * 邮箱
     */
    private String email;

    private String gravatar;

    /**
     * 用户简介
     */
    private String about;

    /**
     * 用户角色 0=normal
     */
    private Integer role;

    /**
     * 上次登录时间 timestamp 毫秒
     */
    private Long last;

    /**
     *  用户标记
     */
    private String mark;

    /**
     * 创建时间 timestamp 毫秒
     */
    private Long ct;

    /**
     * 更新时间 timestamp 毫秒
     */
    private Long ut;

    /**
     * 删除标记 0=未删除， 1=已删除
     */
    private Integer isDeleted;

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return Collections.singletonList(new SimpleGrantedAuthority(role.toString()));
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

    @Override
    public boolean isEnabled() {
        return true;
    }

    public void initGravatarUrl(String baseUrl) {
        gravatar = baseUrl + SecureUtil.md5(email);
    }
}