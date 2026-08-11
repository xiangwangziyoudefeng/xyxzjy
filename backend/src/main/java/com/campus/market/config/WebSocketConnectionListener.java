package com.campus.market.config;

import com.campus.market.service.OnlineUserRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionConnectedEvent;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

import java.security.Principal;

/**
 * Updates connection state on authenticated STOMP connect/disconnect events.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class WebSocketConnectionListener {

    private final OnlineUserRegistry onlineUserRegistry;

    @EventListener
    public void handleConnected(SessionConnectedEvent event) {
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(event.getMessage());
        Principal user = accessor.getUser();
        if (user != null && accessor.getSessionId() != null) {
            onlineUserRegistry.connected(accessor.getSessionId(), user.getName());
            log.info("websocket_connected user={} sessionId={}", user.getName(), accessor.getSessionId());
        }
    }

    @EventListener
    public void handleDisconnected(SessionDisconnectEvent event) {
        onlineUserRegistry.disconnected(event.getSessionId());
        log.info("websocket_disconnected sessionId={} closeStatus={}",
                event.getSessionId(), event.getCloseStatus());
    }
}
