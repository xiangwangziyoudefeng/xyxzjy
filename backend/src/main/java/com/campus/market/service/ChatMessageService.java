package com.campus.market.service;

import com.campus.market.common.PageVO;
import com.campus.market.dto.ChatHistoryQuery;
import com.campus.market.dto.ChatMessageRequest;
import com.campus.market.vo.ChatMessageVO;
import com.campus.market.vo.ChatUserVO;
import com.campus.market.vo.ConversationVO;

import java.util.List;

/**
 * Instant message persistence, delivery and history service.
 */
public interface ChatMessageService {
    ChatMessageVO send(Long senderId, ChatMessageRequest request);
    PageVO<ChatMessageVO> history(Long currentUserId, Long otherUserId, ChatHistoryQuery query);
    List<ConversationVO> conversations(Long currentUserId);
    ChatUserVO contact(Long currentUserId, Long contactUserId);
}
