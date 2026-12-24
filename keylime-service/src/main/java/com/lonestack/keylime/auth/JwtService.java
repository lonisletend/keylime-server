package com.lonestack.keylime.auth;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import org.springframework.util.Assert;

import java.security.Key;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

@Slf4j
@Service
public class JwtService {

    private static final String USER_TOKENS_KEY_PREFIX = "user_tokens_";
    private static final long DEFAULT_TOKEN_EXPIRE_DAYS = 3L;
    private static final int DEFAULT_MAX_DEVICES = 3;
    private static final String SECRET_KEY = "404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970";

    private static final DefaultRedisScript<Long> CACHE_TOKEN_SCRIPT;

    static {
        CACHE_TOKEN_SCRIPT = new DefaultRedisScript<>();
        CACHE_TOKEN_SCRIPT.setResultType(Long.class);
        CACHE_TOKEN_SCRIPT.setScriptText("""
                local key = KEYS[1]
                local now = tonumber(ARGV[1])
                local expireAt = tonumber(ARGV[2])
                local token = ARGV[3]
                local maxDevices = tonumber(ARGV[4])
                local ttlMillis = tonumber(ARGV[5])
                redis.call('ZREMRANGEBYSCORE', key, '-inf', now)
                local latest = redis.call('ZREVRANGE', key, 0, 0, 'WITHSCORES')
                if #latest == 2 then
                    local maxScore = tonumber(latest[2])
                    if expireAt <= maxScore then
                        expireAt = maxScore + 1
                    end
                end
                redis.call('ZADD', key, expireAt, token)
                redis.call('ZREMRANGEBYRANK', key, 0, -(maxDevices + 1))
                redis.call('PEXPIRE', key, ttlMillis)
                return redis.call('ZCARD', key)
                """);
    }

    private final StringRedisTemplate stringRedisTemplate;

    @Value("${keylime.auth.token-expire-days:3}")
    private long tokenExpireDays = DEFAULT_TOKEN_EXPIRE_DAYS;

    @Value("${keylime.auth.max-devices:3}")
    private int maxDevices = DEFAULT_MAX_DEVICES;

    @Autowired
    public JwtService(StringRedisTemplate stringRedisTemplate) {
        this.stringRedisTemplate = stringRedisTemplate;
    }

    JwtService(StringRedisTemplate stringRedisTemplate, long tokenExpireDays, int maxDevices) {
        this.stringRedisTemplate = stringRedisTemplate;
        this.tokenExpireDays = tokenExpireDays;
        this.maxDevices = maxDevices;
    }

    public long getTokenExpireMillis() {
        return TimeUnit.DAYS.toMillis(Math.max(1L, tokenExpireDays));
    }

    public int getMaxDevices() {
        return Math.max(1, maxDevices);
    }

    private String buildUserTokensKey(String username) {
        return USER_TOKENS_KEY_PREFIX + username;
    }

    public String extractUsername(String token) {
        return extractClaim(token, Claims::getSubject);
    }

    public <T> T extractClaim(String token, Function<Claims, T> claimsResolver) {
        final Claims claims = extractAllClaims(token);
        return claimsResolver.apply(claims);
    }

    private Claims extractAllClaims(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(getSignInKey())
                .build()
                .parseClaimsJws(token)
                .getBody();
    }

    private Key getSignInKey() {
        byte[] keyBytes = Decoders.BASE64.decode(SECRET_KEY);
        return Keys.hmacShaKeyFor(keyBytes);
    }

    public String generateToken(UserDetails userDetails) {
        return generateToken(new HashMap<>(), userDetails);
    }

    public String generateToken(Map<String, Object> extraClaims, UserDetails userDetails) {
        long now = System.currentTimeMillis();
        return Jwts
                .builder()
                .setClaims(extraClaims)
                .setId(UUID.randomUUID().toString())
                .setSubject(userDetails.getUsername())
                .setIssuedAt(new Date(now))
                .setExpiration(new Date(now + getTokenExpireMillis()))
                .signWith(getSignInKey(), SignatureAlgorithm.HS256)
                .compact();
    }

    public boolean isTokenValid(String token, UserDetails userDetails) {
        final String username = extractUsername(token);
        return (username.equals(userDetails.getUsername())) && !isTokenExpired(token);
    }

    private boolean isTokenExpired(String token) {
        return extractExpiration(token).before(new Date());
    }

    private Date extractExpiration(String token) {
        return extractClaim(token, Claims::getExpiration);
    }

    public void cacheUserToken(String username, String token) {
        Assert.notNull(username, "username is empty!");
        Assert.notNull(token, "token is empty!");
        long nowMillis = System.currentTimeMillis();
        long ttlMillis = getTokenExpireMillis();
        long expireAtMillis = nowMillis + ttlMillis;
        stringRedisTemplate.execute(
                CACHE_TOKEN_SCRIPT,
                Collections.singletonList(buildUserTokensKey(username)),
                String.valueOf(nowMillis),
                String.valueOf(expireAtMillis),
                token,
                String.valueOf(getMaxDevices()),
                String.valueOf(ttlMillis)
        );
    }

    public Set<String> getCachedUserTokens(String username) {
        Assert.notNull(username, "username is empty!");
        Set<String> tokens = stringRedisTemplate.opsForZSet().rangeByScore(
                buildUserTokensKey(username),
                System.currentTimeMillis() + 1L,
                Double.POSITIVE_INFINITY
        );
        return tokens != null ? tokens : Collections.emptySet();
    }

    public boolean isValidCachedToken(String username, String token) {
        Assert.notNull(username, "username is empty!");
        Assert.notNull(token, "token is empty!");
        String key = buildUserTokensKey(username);
        Double expireAt = stringRedisTemplate.opsForZSet().score(key, token);
        if (expireAt == null) {
            return false;
        }
        if (expireAt <= System.currentTimeMillis()) {
            stringRedisTemplate.opsForZSet().remove(key, token);
            return false;
        }
        return true;
    }

    public void deleteCachedUserToken(String username, String token) {
        try {
            log.info("logout device for username ==> {}", username);
            Assert.notNull(username, "username is empty!");
            Assert.notNull(token, "token is empty!");
            stringRedisTemplate.opsForZSet().remove(buildUserTokensKey(username), token);
        } catch (Exception e) {
            log.error("delete token exception: ", e);
        }
    }

    public void deleteAllCachedUserTokens(String username) {
        try {
            log.info("username ==> {}", username);
            Assert.notNull(username, "username is empty!");
            stringRedisTemplate.delete(buildUserTokensKey(username));
        } catch (Exception e) {
            log.error("delete exception: ", e);
        }
    }
}
