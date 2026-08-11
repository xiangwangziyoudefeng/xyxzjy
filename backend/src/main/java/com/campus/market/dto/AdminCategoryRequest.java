package com.campus.market.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Administrator category create/update payload. */
public record AdminCategoryRequest(
        @NotBlank(message = "分类名称不能为空") @Size(max = 50, message = "分类名称不能超过50个字符") String name,
        @NotNull(message = "排序值不能为空") @Min(value = 0, message = "排序值不能小于0")
        @Max(value = 9999, message = "排序值不能超过9999") Integer sortOrder,
        @NotNull(message = "启用状态不能为空") Boolean enabled
) {
}
