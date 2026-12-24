package com.lonestack.keylime.auth;

import com.lonestack.keylime.dto.AuthenticationRequest;
import com.lonestack.keylime.dto.AuthenticationResponse;
import com.lonestack.keylime.dto.RegisterRequest;
import com.lonestack.keylime.enums.UserEnum;
import com.lonestack.keylime.mapper.UserMapper;
import com.lonestack.keylime.model.User;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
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

    @Value("${gravatar.base.url}")
    private String gravatarBaseUrl;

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
            Authentication authentication = authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword()));
            User user = (User) authentication.getPrincipal();
            String jwtToken = jwtService.generateToken(user);
            jwtService.cacheUserToken(user.getUsername(), jwtToken);
            user.setPassword(null);
            user.initGravatarUrl(gravatarBaseUrl);
            return AuthenticationResponse.builder()
                    .token(jwtToken)
                    .user(user)
                    .build();
        } catch (AuthenticationException e) {
            log.error("用户验证失败!", e);
            throw new RuntimeException("用户名或密码错误!");
        }
    }

    public void logout(String username, String token) {
        User user = userMapper.selectByUsername(username);
        if (user != null && jwtService.isValidCachedToken(user.getUsername(), token)) {
            jwtService.deleteCachedUserToken(user.getUsername(), token);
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
