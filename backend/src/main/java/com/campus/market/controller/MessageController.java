package com.campus.market.controller;

import com.campus.market.common.ApiResponse;
import com.campus.market.common.PageVO;
import com.campus.market.dto.ChatHistoryQuery;
import com.campus.market.security.SecurityUtils;
import com.campus.market.service.ChatMessageService;
import com.campus.market.vo.ChatMessageVO;
import com.campus.market.vo.ChatUserVO;
import com.campus.market.vo.ConversationVO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.validation.annotation.Validated;

import java.util.List;

/**
 * Authenticated REST companion APIs for chat history and contacts.
 */
@RestController
@RequestMapping("/messages")
@RequiredArgsConstructor
@Validated
public class MessageController {

    private final ChatMessageService chatMessageService;

    @GetMapping("/conversations")
    public ApiResponse<List<ConversationVO>> conversations() {
        return ApiResponse.success(chatMessageService.conversations(SecurityUtils.currentUserId()));
    }

    @GetMapping("/conversation/{userId}")
    public ApiResponse<PageVO<ChatMessageVO>> history(
            @PathVariable @Positive(message = "用户ID无效") Long userId,
            @Valid ChatHistoryQuery query
    ) {
        return ApiResponse.success(chatMessageService.history(SecurityUtils.currentUserId(), userId, query));
    }

    @GetMapping("/contacts/{userId}")
    public ApiResponse<ChatUserVO> contact(@PathVariable @Positive(message = "用户ID无效") Long userId) {
        return ApiResponse.success(chatMessageService.contact(SecurityUtils.currentUserId(), userId));
    }
}
