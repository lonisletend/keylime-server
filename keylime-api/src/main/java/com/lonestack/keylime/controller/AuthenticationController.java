package com.lonestack.keylime.controller;

import com.lonestack.keylime.common.Result;
import com.lonestack.keylime.dto.AuthenticationRequest;
import com.lonestack.keylime.dto.AuthenticationResponse;
import com.lonestack.keylime.dto.RegisterRequest;
import com.lonestack.keylime.service.impl.AuthenticationService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthenticationController {

    private final AuthenticationService authenticationService;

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
}
