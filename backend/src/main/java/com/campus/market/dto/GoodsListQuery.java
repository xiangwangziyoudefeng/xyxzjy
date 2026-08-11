package com.campus.market.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

/**
 * Validated goods list filters bound from query parameters.
 */
@Data
public class GoodsListQuery {
    @Min(value = 1, message = "页码不能小于1")
    private long page = 1;
    @Min(value = 1, message = "每页数量不能小于1")
    @Max(value = 100, message = "每页数量不能超过100")
    private long size = 20;
    @Positive(message = "商品分类ID无效")
    private Long categoryId;
    @Size(max = 50, message = "搜索关键词不能超过50个字符")
    private String keyword;
    @Pattern(regexp = "newest|popular|price_asc|price_desc", message = "排序方式不正确")
    private String sort = "newest";
}
