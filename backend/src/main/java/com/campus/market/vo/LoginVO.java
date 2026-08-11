package com.campus.market.vo;

/**
 * Successful login response.
 */
public record LoginVO(String token, String refreshToken, String tokenType, long expiresIn, long refreshExpiresIn, UserVO user) {
}
