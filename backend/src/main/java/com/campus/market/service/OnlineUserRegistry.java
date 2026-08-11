package com.campus.market.service;

import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Tracks authenticated WebSocket sessions per username.
 */
@Component
public class OnlineUserRegistry {

    private final ConcurrentMap<String, String> sessionUsers = new ConcurrentHashMap<>();
    private final ConcurrentMap<String, AtomicInteger> userConnections = new ConcurrentHashMap<>();

    public void connected(String sessionId, String username) {
        if (sessionUsers.putIfAbsent(sessionId, username) == null) {
            userConnections.computeIfAbsent(username, ignored -> new AtomicInteger()).incrementAndGet();
        }
    }

    public void disconnected(String sessionId) {
        String username = sessionUsers.remove(sessionId);
        if (username == null) {
            return;
        }
        userConnections.computeIfPresent(username, (ignored, counter) ->
                counter.decrementAndGet() <= 0 ? null : counter);
    }

    public boolean isOnline(String username) {
        AtomicInteger count = userConnections.get(username);
        return count != null && count.get() > 0;
    }
}

