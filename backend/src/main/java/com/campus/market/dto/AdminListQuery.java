package com.campus.market.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/**
 * Shared pagination and filtering parameters for administrator lists.
 */
@Data
public class AdminListQuery {
    @Min(value = 1, message = "页码不能小于1")
    private long page = 1;
    @Min(value = 1, message = "每页数量不能小于1")
    @Max(value = 100, message = "每页数量不能超过100")
    private long size = 20;
    @Size(max = 50, message = "搜索关键词不能超过50个字符")
    private String keyword;
    @Size(max = 20, message = "状态参数不能超过20个字符")
    private String status;
    @Size(max = 20, message = "角色参数不能超过20个字符")
    private String role;
    private Long categoryId;
    @Size(max = 50, message = "卖家关键词不能超过50个字符")
    private String sellerKeyword;
    @Size(max = 50, message = "买家关键词不能超过50个字符")
    private String buyerKeyword;
    @Size(max = 40, message = "模块参数不能超过40个字符")
    private String module;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate startDate;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate endDate;
}
