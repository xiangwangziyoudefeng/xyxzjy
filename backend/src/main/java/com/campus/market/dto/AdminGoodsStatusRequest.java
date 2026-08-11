package com.campus.market.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record AdminGoodsStatusRequest(
        @NotBlank(message = "商品状态不能为空")
        @Pattern(regexp = "ON_SALE|OFF_SHELF", message = "管理员仅可上架或下架商品") String status
) {
}
