package com.campus.market.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * Administrator goods audit decision.
 */
public record GoodsAuditRequest(
        @NotBlank(message = "审核结果不能为空")
        @Pattern(regexp = "APPROVED|REJECTED", message = "审核结果仅支持APPROVED或REJECTED")
        String decision
) {
}
