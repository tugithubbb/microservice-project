package com.devteria.identity.service;

import com.nimbusds.jwt.SignedJWT;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.text.ParseException;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;

@Service
public class TokenBlacklistService {
    private final RedisTemplate<String, Object> redisTemplate;

    public TokenBlacklistService(RedisTemplate<String, Object> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }
    public void blackListToken(String jti,long ttlInSeconds){
        String key = "blacklist:token:" + jti;
        redisTemplate.opsForValue().set(key,Boolean.TRUE,Duration.ofSeconds(ttlInSeconds));
    }
    public boolean isBlacklisted(String jti) {
        String key = "blacklist:token:" + jti;
        return Boolean.TRUE.equals(redisTemplate.hasKey(key));
    }
    public boolean isTokenBlackList(String token){
        String key = buildKey(token);
        return Boolean.TRUE.equals(redisTemplate.hasKey(key));
    }
    public boolean isActive(String jti) {
        return Boolean.TRUE.equals(redisTemplate.hasKey("auth:token:" + jti));
    }
    public void storeActiveToken(String token, String username, long ttlInSeconds) throws ParseException {
        SignedJWT jwt = SignedJWT.parse(token);
        String jti = jwt.getJWTClaimsSet().getJWTID();
        String key = "auth:token:" + jti;
        redisTemplate.opsForValue().set(key, username, Duration.ofSeconds(ttlInSeconds));
    }
    public void removeTokenFromBlackList(String token){
        String key = buildKey(token);
        redisTemplate.delete(key);
    }
    public void removeActiveToken(String jti) {
        String key = "auth:token:" + jti;
        redisTemplate.delete(key);
    }
    public String buildKey(String token){
        return "blacklist:" + token;
    }
    public long getRemainingTTL(String token) {
        try {
            SignedJWT jwt = SignedJWT.parse(token);
            Date exp = jwt.getJWTClaimsSet().getExpirationTime();
            long now = Instant.now().getEpochSecond();
            long then = exp.toInstant().getEpochSecond();
            return Math.max(then - now, 0);
        } catch (Exception e) {
            return 0;
        }
    }
}
