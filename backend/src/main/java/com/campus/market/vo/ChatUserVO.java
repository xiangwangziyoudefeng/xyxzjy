package com.campus.market.vo;

/**
 * Public chat contact with current connection status.
 */
public record ChatUserVO(String id, String nickname, String school, boolean online) {
}

