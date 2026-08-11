package com.campus.market.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

/**
 * Editable fields of a listing. Ownership and status are not client-controlled.
 */
public record GoodsUpdateRequest(
        @NotBlank(message = "商品标题不能为空")
        @Size(min = 2, max = 100, message = "商品标题长度须为2-100个字符")
        String title,
        @NotBlank(message = "商品描述不能为空")
        @Size(max = 2000, message = "商品描述不能超过2000个字符")
        String description,
        @NotNull(message = "商品价格不能为空")
        @DecimalMin(value = "0.01", message = "商品价格必须大于0")
        @Digits(integer = 8, fraction = 2, message = "商品价格最多8位整数和2位小数")
        BigDecimal price,
        @NotNull(message = "商品分类不能为空")
        @Positive(message = "商品分类无效")
        Long categoryId,
        @NotNull(message = "商品图片不能为空")
        @Size(min = 1, max = 9, message = "商品图片数量须为1-9张")
        List<@NotBlank(message = "图片地址不能为空") @Size(max = 500, message = "图片地址不能超过500个字符")
                @Pattern(regexp = "^(?:https?://|/(?:api/)?(?:uploads|storage)/|goods/).+", message = "图片地址仅支持HTTP、HTTPS、对象名称或本站上传地址") String> images
) {
}
