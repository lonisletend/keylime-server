package com.lonestack.keylime.auth;

import com.lonestack.keylime.mapper.UserMapper;
import com.lonestack.keylime.model.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthenticationServiceTest {

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private UserMapper userMapper;

    @Mock
    private JwtService jwtService;

    @Mock
    private AuthenticationManager authenticationManager;

    @InjectMocks
    private AuthenticationService authenticationService;

    @Test
    void logout_removesOnlyCurrentDeviceTokenWhenValid() {
        User user = User.builder().username("alice").build();
        when(userMapper.selectByUsername("alice")).thenReturn(user);
        when(jwtService.isValidCachedToken("alice", "device-token-1")).thenReturn(true);

        authenticationService.logout("alice", "device-token-1");

        verify(jwtService).deleteCachedUserToken("alice", "device-token-1");
        verify(jwtService, never()).deleteAllCachedUserTokens(anyString());
    }

    @Test
    void logout_doesNotDeleteWhenTokenInvalid() {
        User user = User.builder().username("alice").build();
        when(userMapper.selectByUsername("alice")).thenReturn(user);
        when(jwtService.isValidCachedToken("alice", "invalid-token")).thenReturn(false);

        authenticationService.logout("alice", "invalid-token");

        verify(jwtService, never()).deleteCachedUserToken(anyString(), anyString());
        verify(jwtService, never()).deleteAllCachedUserTokens(anyString());
    }

    @Test
    void logout_doesNothingWhenUserNotFound() {
        when(userMapper.selectByUsername("unknown")).thenReturn(null);

        authenticationService.logout("unknown", "some-token");

        verify(jwtService, never()).isValidCachedToken(anyString(), anyString());
        verify(jwtService, never()).deleteCachedUserToken(anyString(), anyString());
        verify(jwtService, never()).deleteAllCachedUserTokens(anyString());
    }
}
