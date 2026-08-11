package com.campus.market.vo;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Full public goods detail.
 */
public record GoodsDetailVO(
        String id,
        String title,
        String description,
        BigDecimal price,
        String status,
        CategoryVO category,
        List<String> images,
        SellerVO seller,
        long viewCount,
        LocalDateTime createTime,
        LocalDateTime updateTime
) {
    @JsonProperty(value = "coverImage", access = JsonProperty.Access.READ_ONLY)
    public String coverImage() {
        if (images == null || images.isEmpty() || images.get(0) == null || images.get(0).isBlank()) {
            return "/uploads/default-goods.svg";
        }
        return images.get(0);
    }
}
