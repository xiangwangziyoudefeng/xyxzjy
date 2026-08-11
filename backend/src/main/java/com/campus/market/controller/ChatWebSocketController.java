package com.campus.market.controller;

import com.campus.market.common.ApiResponse;
import com.campus.market.dto.ChatMessageRequest;
import com.campus.market.exception.BusinessException;
import com.campus.market.security.UserPrincipal;
import com.campus.market.service.ChatMessageService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.handler.annotation.MessageExceptionHandler;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.annotation.SendToUser;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;

import java.security.Principal;

/**
 * STOMP message entry point at /app/chat.send.
 */
@Controller
@RequiredArgsConstructor
@Slf4j
public class ChatWebSocketController {

    private final ChatMessageService chatMessageService;

    @MessageMapping("/chat.send")
    public void send(@Valid ChatMessageRequest request, Principal principal) {
        log.debug("Received WebSocket chat message from principal {}", principal == null ? null : principal.getName());
        if (!(principal instanceof Authentication authentication)
                || !(authentication.getPrincipal() instanceof UserPrincipal userPrincipal)) {
            throw new BusinessException(org.springframework.http.HttpStatus.UNAUTHORIZED, "WebSocket用户未认证");
        }
        chatMessageService.send(userPrincipal.getId(), request);
    }

    @MessageExceptionHandler(BusinessException.class)
    @SendToUser("/queue/errors")
    public ApiResponse<Void> handleBusinessException(BusinessException exception) {
        log.warn("Rejected WebSocket chat message: {}", exception.getMessage());
        return ApiResponse.failure(exception.getStatus().value(), exception.getMessage());
    }

    @MessageExceptionHandler(Exception.class)
    @SendToUser("/queue/errors")
    public ApiResponse<Void> handleUnexpectedException(Exception exception) {
        log.error("Failed to process WebSocket chat message", exception);
        return ApiResponse.failure(400, "消息格式不正确或发送失败");
    }
}
