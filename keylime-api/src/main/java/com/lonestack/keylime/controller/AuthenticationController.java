package com.lonestack.keylime.controller;

import com.lonestack.keylime.common.Result;
import com.lonestack.keylime.dto.AuthenticationRequest;
import com.lonestack.keylime.dto.AuthenticationResponse;
import com.lonestack.keylime.dto.RegisterRequest;
import com.lonestack.keylime.model.User;
import com.lonestack.keylime.auth.AuthenticationService;
import com.lonestack.keylime.auth.JwtService;
import io.jsonwebtoken.ExpiredJwtException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthenticationController {

    @Value("${gravatar.base.url}")
    private String gravatarBaseUrl;

    private final AuthenticationService authenticationService;

    private final JwtService jwtService;

    @GetMapping("/test")
    public Result<String> test() {
        return new Result<>("TEST SUCCESS!");
    }

    @GetMapping("/init")
    public Result<User> init() {
        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication instanceof AnonymousAuthenticationToken) {
                return new Result<>(1104, "Init auth failed!");
            }
            User user = (User) authentication.getPrincipal();
            user.setPassword(null);
            user.initGravatarUrl(gravatarBaseUrl);
            return new Result<>(user);
        } catch (Exception e) {
            return new Result<>(-1, e.getMessage());
        }
    }

    @PostMapping("/register")
    public Result<AuthenticationResponse> register(@RequestBody RegisterRequest request) {
        try {
            return new Result<>(authenticationService.register(request));
        } catch (Exception e) {
            return new Result<>(-1, e.getMessage());
        }
    }

    @PostMapping("/authenticate")
    public Result<AuthenticationResponse> authenticate(@RequestBody AuthenticationRequest request) {
        try {
            return new Result<>(authenticationService.authenticate(request));
        } catch (Exception e) {
            return new Result<>(-1, e.getMessage());
        }
    }

    @GetMapping("/logout")
    public Result<Boolean> logout(HttpServletRequest request) {
        try {
            final String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
            final String jwt;

            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                return new Result<>(false);
            }
            jwt = authHeader.substring(7);
            String username = jwtService.extractUsername(jwt);
            authenticationService.logout(username, jwt);
            return new Result<>(true);
        } catch (ExpiredJwtException e) {
            log.info("Token expired logout!");
            return new Result<>(false);
        } catch (Exception e) {
            return new Result<>(-1, e.getMessage());
        }
    }

}
