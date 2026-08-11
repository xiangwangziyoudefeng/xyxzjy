package com.campus.market.vo;

/**
 * Latest message and counterpart for a conversation list item.
 */
public record ConversationVO(ChatUserVO counterpart, ChatMessageVO lastMessage) {
}

