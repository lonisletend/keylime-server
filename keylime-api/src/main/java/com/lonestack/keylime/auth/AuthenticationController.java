package com.lonestack.keylime.auth;

import com.lonestack.keylime.common.Result;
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
        return new Result<>(authenticationService.register(request));
    }

    @PostMapping("/authenticate")
    public Result<AuthenticationResponse> authenticate(@RequestBody AuthenticationRequest request) {
        return new Result<>(authenticationService.authenticate(request));
    }


}
