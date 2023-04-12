package com.lonestack.keylime.controller;

import com.lonestack.keylime.common.Result;
import com.lonestack.keylime.dto.AuthenticationRequest;
import com.lonestack.keylime.dto.AuthenticationResponse;
import com.lonestack.keylime.dto.RegisterRequest;
import com.lonestack.keylime.service.impl.AuthenticationService;
import com.lonestack.keylime.service.impl.JwtService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthenticationController {

    private final AuthenticationService authenticationService;

    private final JwtService jwtService;

    @GetMapping("/test")
    public Result<String> test() {
        return new Result<>("TEST SUCCESS!");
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
        } catch (Exception e) {
            return new Result<>(-1, e.getMessage());
        }
    }

}
