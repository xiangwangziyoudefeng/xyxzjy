package com.campus.market.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * Buyer request to purchase one goods listing.
 */
public record OrderCreateRequest(
        @NotNull(message = "商品ID不能为空")
        @Positive(message = "商品ID无效")
        Long goodsId
) {
}

