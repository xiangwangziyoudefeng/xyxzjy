package com.campus.market.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record ReviewCreateRequest(
        @NotNull(message = "订单ID不能为空") @Positive(message = "订单ID无效") Long orderId,
        @NotNull(message = "评分不能为空") @Min(value = 1, message = "评分最低为1星")
        @Max(value = 5, message = "评分最高为5星") Integer rating,
        @NotBlank(message = "评价内容不能为空") @Size(min = 2, max = 500, message = "评价内容长度应为2-500个字符") String content
) {
}
