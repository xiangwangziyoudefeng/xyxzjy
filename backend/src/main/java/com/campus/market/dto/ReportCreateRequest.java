package com.campus.market.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record ReportCreateRequest(
        @NotNull(message = "商品不能为空") @Positive(message = "商品ID无效") Long goodsId,
        @NotBlank(message = "举报原因不能为空") @Size(min = 2, max = 100, message = "举报原因长度须为2-100个字符") String reason,
        @NotBlank(message = "举报说明不能为空") @Size(min = 5, max = 500, message = "举报说明长度须为5-500个字符") String description
) {
}
