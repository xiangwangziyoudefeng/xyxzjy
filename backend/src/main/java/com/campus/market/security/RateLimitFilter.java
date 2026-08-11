package com.campus.market.security;

import com.campus.market.common.Result;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
import java.time.Duration;
import java.time.Instant;

@Slf4j @Component @RequiredArgsConstructor
public class RateLimitFilter extends OncePerRequestFilter {
    private final StringRedisTemplate redisTemplate; private final ObjectMapper objectMapper;
    @Value("${app.rate-limit.enabled:true}") private boolean enabled;
    @Value("${app.rate-limit.auth-per-minute:30}") private int authLimit;
    @Value("${app.rate-limit.write-per-minute:120}") private int writeLimit;
    @Value("${app.rate-limit.read-per-minute:600}") private int readLimit;
    @Override protected boolean shouldNotFilter(HttpServletRequest request){String p=request.getRequestURI();return !enabled||p.contains("/actuator/")||p.contains("/uploads/")||p.contains("/ws");}
    @Override protected void doFilterInternal(HttpServletRequest request,HttpServletResponse response,FilterChain chain)throws ServletException,IOException{
        try{String group=request.getRequestURI().contains("/auth/")?"auth":("GET".equals(request.getMethod())?"read":"write");int limit="auth".equals(group)?authLimit:("read".equals(group)?readLimit:writeLimit);String ip=request.getHeader("X-Forwarded-For");if(ip==null||ip.isBlank())ip=request.getRemoteAddr();else ip=ip.split(",")[0].trim();String key="rate:"+group+":"+ip+":"+(Instant.now().getEpochSecond()/60);Long count=redisTemplate.opsForValue().increment(key);if(count!=null&&count==1)redisTemplate.expire(key, Duration.ofMinutes(2));if(count!=null&&count>limit){response.setStatus(429);response.setCharacterEncoding("UTF-8");response.setContentType(MediaType.APPLICATION_JSON_VALUE);objectMapper.writeValue(response.getWriter(), Result.failure(429,"请求过于频繁，请稍后再试"));return;}}
        catch(Exception e){log.warn("Redis rate limiter unavailable; request allowed: {}",e.getMessage());}
        chain.doFilter(request,response);
    }
}
