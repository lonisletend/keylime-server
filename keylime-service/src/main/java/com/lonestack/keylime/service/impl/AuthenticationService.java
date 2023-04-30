package com.lonestack.keylime.service.impl;

import com.lonestack.keylime.dto.AuthenticationRequest;
import com.lonestack.keylime.dto.AuthenticationResponse;
import com.lonestack.keylime.dto.RegisterRequest;
import com.lonestack.keylime.enums.UserEnum;
import com.lonestack.keylime.mapper.UserMapper;
import com.lonestack.keylime.model.User;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.Assert;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthenticationService {

    private final PasswordEncoder passwordEncoder;

    private final UserMapper userMapper;

    private final JwtService jwtService;

    private final AuthenticationManager authenticationManager;

    public AuthenticationResponse register(RegisterRequest request) {
        User existUser = userMapper.selectByUsername(request.getUsername());
        Assert.isNull(existUser, "用户名已被占用, 请更换!");
        User user = User.builder()
                .username(request.getUsername())
                .password(passwordEncoder.encode(request.getPassword()))
                .email(request.getEmail())
                .about("")
                .role(UserEnum.Role.NORMAL.getKey())
                .last(0L)
                .mark("")
                .build();
        userMapper.insert(user);
        String jwtToken = jwtService.generateToken(user);
        jwtService.cacheUserToken(user.getUsername(), jwtToken);
        return AuthenticationResponse.builder()
                .token(jwtToken)
                .build();
    }

    public AuthenticationResponse authenticate(AuthenticationRequest request) {
        try {
            authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword()));
        } catch (AuthenticationException e) {
            log.error("用户验证失败!", e);
            throw new RuntimeException("用户名或密码错误!");
        }
        User user = userMapper.selectByUsername(request.getUsername());
        if (user == null) {
            throw new RuntimeException("用户不存在!");
        }
        String jwtToken = jwtService.generateToken(user);
        jwtService.cacheUserToken(user.getUsername(), jwtToken);
        return AuthenticationResponse.builder()
                .token(jwtToken)
                .build();
    }

    public void logout(String username, String token) {
        User user = userMapper.selectByUsername(username);
        if (user != null && jwtService.isValidCachedToken(user.getUsername(), token)) {
            jwtService.deleteCachedUserToken(user.getUsername());
        }
    }

    public User getAuthedUserInfo() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication instanceof AnonymousAuthenticationToken) {
            throw new RuntimeException("Auth failed!");
        }
        return (User) authentication.getPrincipal();
    }

}
