package com.lonestack.keylime.auth;

import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JwtServiceTest {

    private static final long THREE_DAYS_MILLIS = 259_200_000L;

    @Mock
    private StringRedisTemplate stringRedisTemplate;

    @Mock
    private ZSetOperations<String, String> zSetOperations;

    private JwtService jwtService;
    private UserDetails userDetails;

    @BeforeEach
    void setUp() {
        lenient().when(stringRedisTemplate.opsForZSet()).thenReturn(zSetOperations);
        jwtService = new JwtService(stringRedisTemplate);
        userDetails = User.withUsername("alice").password("secret").authorities(Collections.emptyList()).build();
    }

    @Test
    void generateToken_usesThreeDayExpirationAndUniqueJti() {
        String token1 = jwtService.generateToken(userDetails);
        String token2 = jwtService.generateToken(userDetails);

        assertNotEquals(token1, token2);

        String subject = jwtService.extractUsername(token1);
        String jti1 = jwtService.extractClaim(token1, Claims::getId);
        String jti2 = jwtService.extractClaim(token2, Claims::getId);
        long issuedAt = jwtService.extractClaim(token1, Claims::getIssuedAt).getTime();
        long expiration = jwtService.extractClaim(token1, Claims::getExpiration).getTime();

        assertEquals("alice", subject);
        assertNotNull(jti1);
        assertFalse(jti1.isBlank());
        assertNotEquals(jti1, jti2);
        assertTrue(Math.abs((expiration - issuedAt) - THREE_DAYS_MILLIS) <= 5_000L);
    }

    @Test
    void generateToken_respectsCustomExpireDays() {
        JwtService customJwtService = new JwtService(stringRedisTemplate, 7L, 2);
        String token = customJwtService.generateToken(userDetails);

        long issuedAt = customJwtService.extractClaim(token, Claims::getIssuedAt).getTime();
        long expiration = customJwtService.extractClaim(token, Claims::getExpiration).getTime();
        long sevenDaysMillis = TimeUnit.DAYS.toMillis(7L);

        assertTrue(Math.abs((expiration - issuedAt) - sevenDaysMillis) <= 5_000L);
    }

    @Test
    void cacheUserToken_executesAtomicLuaScriptWithExpectedArguments() {
        String token = "jwt-token-1";

        jwtService.cacheUserToken("alice", token);

        ArgumentCaptor<Object[]> argsCaptor = ArgumentCaptor.forClass(Object[].class);
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<String>> keysCaptor = ArgumentCaptor.forClass(List.class);

        verify(stringRedisTemplate).execute(any(RedisScript.class), keysCaptor.capture(), argsCaptor.capture());

        assertEquals(Collections.singletonList("user_tokens_alice"), keysCaptor.getValue());
        Object[] args = argsCaptor.getValue();
        assertEquals(5, args.length);
        long now = Long.parseLong((String) args[0]);
        long expireAt = Long.parseLong((String) args[1]);
        assertEquals(THREE_DAYS_MILLIS, expireAt - now);
        assertEquals(token, args[2]);
        assertEquals("3", args[3]);
        assertEquals(String.valueOf(THREE_DAYS_MILLIS), args[4]);
    }

    @Test
    void isValidCachedToken_returnsTrueWhenScoreIsInFuture() {
        double futureScore = System.currentTimeMillis() + 60_000L;
        when(zSetOperations.score("user_tokens_alice", "token-1")).thenReturn(futureScore);

        assertTrue(jwtService.isValidCachedToken("alice", "token-1"));
        verify(zSetOperations, never()).remove(any(), any());
    }

    @Test
    void isValidCachedToken_returnsFalseWhenTokenMissing() {
        when(zSetOperations.score("user_tokens_alice", "missing")).thenReturn(null);

        assertFalse(jwtService.isValidCachedToken("alice", "missing"));
        verify(zSetOperations, never()).remove(any(), any());
    }

    @Test
    void isValidCachedToken_removesExpiredTokenAndReturnsFalse() {
        double pastScore = System.currentTimeMillis() - 1_000L;
        when(zSetOperations.score("user_tokens_alice", "expired-token")).thenReturn(pastScore);

        assertFalse(jwtService.isValidCachedToken("alice", "expired-token"));
        verify(zSetOperations).remove("user_tokens_alice", "expired-token");
    }

    @Test
    void deleteCachedUserToken_removesOnlyTargetToken() {
        jwtService.deleteCachedUserToken("alice", "token-2");

        verify(zSetOperations).remove("user_tokens_alice", "token-2");
        verify(stringRedisTemplate, never()).delete(any(String.class));
    }

    @Test
    void deleteAllCachedUserTokens_deletesEntireKey() {
        jwtService.deleteAllCachedUserTokens("alice");

        verify(stringRedisTemplate).delete("user_tokens_alice");
    }

    @Test
    void getCachedUserTokens_queriesActiveScoreRangeAndHandlesNull() {
        when(zSetOperations.rangeByScore(eq("user_tokens_alice"), anyDouble(), eq(Double.POSITIVE_INFINITY)))
                .thenReturn(Set.of("token-1", "token-2"))
                .thenReturn(null);

        long beforeCall = System.currentTimeMillis();
        Set<String> tokens = jwtService.getCachedUserTokens("alice");
        assertEquals(Set.of("token-1", "token-2"), tokens);

        Set<String> emptyTokens = jwtService.getCachedUserTokens("alice");
        assertEquals(Collections.emptySet(), emptyTokens);

        ArgumentCaptor<Double> minCaptor = ArgumentCaptor.forClass(Double.class);
        verify(zSetOperations, org.mockito.Mockito.times(2))
                .rangeByScore(eq("user_tokens_alice"), minCaptor.capture(), eq(Double.POSITIVE_INFINITY));
        assertTrue(minCaptor.getAllValues().get(0) > beforeCall);
    }
}
