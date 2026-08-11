package com.campus.market.security;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import java.time.Duration;

@Service
@RequiredArgsConstructor
public class RefreshTokenService {
    private final StringRedisTemplate redisTemplate;
    @Value("${app.security.refresh-store-enabled:true}") private boolean enabled;
    private String key(String id){return "auth:refresh:"+id;}
    public void store(String id,String username,long ttl){if(enabled)redisTemplate.opsForValue().set(key(id),username, Duration.ofSeconds(ttl));}
    public boolean consume(String id,String username){if(!enabled)return true;String value=redisTemplate.opsForValue().get(key(id));if(!username.equals(value))return false;redisTemplate.delete(key(id));return true;}
}
